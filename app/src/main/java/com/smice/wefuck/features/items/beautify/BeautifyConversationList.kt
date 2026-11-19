package com.smice.wefuck.features.items.beautify

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.compose.material3.ListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import dev.ujhhgtg.reflekt.reflekt
import com.smice.wefuck.dexkit.abc.IResolveDex
import com.smice.wefuck.dexkit.dsl.dexField
import com.smice.wefuck.features.api.ui.WeConversationListViewApi
import com.smice.wefuck.features.core.ClickableFeature
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.preferences.WePrefs.Companion.prefOption
import com.smice.wefuck.ui.content.AlertDialogContent
import com.smice.wefuck.ui.content.DefaultColumn
import com.smice.wefuck.ui.content.TextButton
import com.smice.wefuck.ui.content.dialogListItemColors
import com.smice.wefuck.ui.content.dialogSwitchColors
import com.smice.wefuck.ui.utils.dpToPx
import com.smice.wefuck.ui.utils.showComposeDialog
import com.smice.wefuck.ui.utils.theme.SeedResolver
import com.smice.wefuck.ui.utils.theme.ThemeSettings
import com.smice.wefuck.utils.WeLogger
import com.smice.wefuck.utils.HookCallback
import com.smice.wefuck.utils.HookParam
import com.smice.wefuck.utils.hookDirectly
import com.smice.wefuck.utils.android.isDarkMode
import com.smice.wefuck.utils.android.runOnUiThread
import java.lang.reflect.Field
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

/** Island geometry/recycled-row handling ported from Ujhhgtg/WeKit dev af7a994f. */
@Feature(name = "美化对话列表", categories = ["界面美化", "聊天"], description = "将置顶与普通会话分成圆角岛屿，支持未读高亮、涟漪及主题配色")
object BeautifyConversationList : ClickableFeature(), IResolveDex {
    private const val TAG = "BeautifyConversationList"
    private const val PLACED_TOP_BIT = 0x4000000000000000L
    private var layoutEnabled by prefOption("beautify_conversation_list_layout_enabled", true)
    private var highlightUnreadEnabled by prefOption("beautify_conversation_list_highlight_unread", false)
    private var hideDividersEnabled by prefOption("beautify_conversation_list_hide_dividers", true)

    // WeChat draws the title boundary in the list at actionBarHeight + pull-down offset.
    // The other Paint read by dispatchDraw is the taskbar mask: it is NOT constructor-written.
    private val fieldTitleBottomLinePaint by dexField(allowFailure = true) {
        matcher {
            declaredClass = "com.tencent.mm.ui.conversation.ConversationListView"
            type = "android.graphics.Paint"
            addReadMethod {
                name = "dispatchDraw"
                paramTypes("android.graphics.Canvas")
            }
            addWriteMethod { name = "<init>" }
        }
    }

    private class BackgroundState(var original: Drawable?, val applied: Drawable)
    private class RowState(row: View) {
        val left = row.paddingLeft
        val top = row.paddingTop
        val right = row.paddingRight
        val bottom = row.paddingBottom
        var gapTop = 0
        var island: IslandBackground? = null
    }

    // Values do not retain their weak View keys (including through view-bound callbacks).
    private val backgrounds = WeakHashMap<View, BackgroundState>()
    private val rows = WeakHashMap<View, RowState>()
    private val footerColors = WeakHashMap<View, Int>()
    private val fields = ConcurrentHashMap<Pair<Class<*>, String>, Field>()
    private val failuresLogged = ConcurrentHashMap.newKeySet<Pair<Class<*>, String>>()
    private var paletteKey: List<Any>? = null
    private var cachedPalette: Palette? = null
    private val bindListener = WeConversationListViewApi.IBindViewListener { _, row, conversation, context ->
        bindRow(row, conversation, context)
    }

    override fun onEnable() {
        hookTitleBottomBorder()
        LinearLayout::class.reflekt().firstMethod {
            name = "onMeasure"
            parameters(Int::class, Int::class)
        }.hookBefore {
            val gap = rows[thisObject as View]?.gapTop ?: return@hookBefore
            val spec = args[1] as Int
            val height = View.MeasureSpec.getSize(spec)
            if (gap > 0 && height > 0 && View.MeasureSpec.getMode(spec) == View.MeasureSpec.EXACTLY) {
                args[1] = View.MeasureSpec.makeMeasureSpec(height + gap, View.MeasureSpec.EXACTLY)
            }
        }
        // Native click animations can replace the background outside adapter binding.
        View::class.reflekt().firstMethod {
            name = "setBackgroundDrawable"
            parameters(Drawable::class)
        }.hookBefore {
            val state = backgrounds[thisObject as View] ?: return@hookBefore
            if (args[0] !== state.applied) {
                state.original = args[0] as? Drawable
                args[0] = state.applied
            }
        }
        WeConversationListViewApi.addListener(bindListener)
        refreshAppearance()
    }

    private fun hookTitleBottomBorder() {
        if (fieldTitleBottomLinePaint.isPlaceholder) {
            WeLogger.w(TAG, "Title boundary Paint not resolved; keeping native drawing")
            return
        }
        val field = fieldTitleBottomLinePaint.field
        WeLogger.i(TAG, "Title boundary Paint resolved: ${field.declaringClass.name}.${field.name}")
        field.declaringClass.getDeclaredMethod("dispatchDraw", Canvas::class.java)
            .hookDirectly(object : HookCallback() {
                override fun beforeHookedMethod(param: HookParam) {
                    if (!isEnabled || !layoutEnabled) return
                    val paint = field.get(param.thisObject) as? Paint ?: return
                    param.extra = paint to paint.alpha
                    paint.alpha = 0
                }

                override fun afterHookedMethod(param: HookParam) {
                    @Suppress("UNCHECKED_CAST")
                    val saved = param.extra as? Pair<Paint, Int> ?: return
                    saved.first.alpha = saved.second
                }
            })
    }

    override fun onDisable() {
        WeConversationListViewApi.removeListener(bindListener)
        runOnUiThread {
            restoreAppearance()
            WeConversationListViewApi.removeDividerOwner(this)
        }
        fields.clear()
        failuresLogged.clear()
    }

    override fun onClick(context: ComponentActivity) {
        showComposeDialog(context) {
            var layout by remember { mutableStateOf(layoutEnabled) }
            var highlight by remember { mutableStateOf(highlightUnreadEnabled) }
            var hideDividers by remember { mutableStateOf(hideDividersEnabled) }
            AlertDialogContent(
                title = { Text("美化对话列表") },
                text = {
                    DefaultColumn(scrollable = true) {
                        ListItem(
                            headlineContent = { Text("圆角岛屿布局") },
                            supportingContent = { Text("置顶与普通会话分组，保留原生会话点击和未读角标") },
                            trailingContent = {
                                Switch(layout, {
                                    layout = it
                                    layoutEnabled = it
                                    refreshAppearance()
                                }, colors = dialogSwitchColors())
                            }, colors = dialogListItemColors(),
                        )
                        ListItem(
                            headlineContent = { Text("未读会话高亮") },
                            trailingContent = {
                                Switch(highlight, {
                                    highlight = it
                                    highlightUnreadEnabled = it
                                    refreshAppearance()
                                }, colors = dialogSwitchColors())
                            }, colors = dialogListItemColors(),
                        )
                        ListItem(
                            headlineContent = { Text("隐藏岛内分割线") },
                            trailingContent = {
                                Switch(hideDividers, {
                                    hideDividers = it
                                    hideDividersEnabled = it
                                    refreshAppearance()
                                }, colors = dialogSwitchColors())
                            }, colors = dialogListItemColors(),
                        )
                    }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
            )
        }
    }

    private fun refreshAppearance() = runOnUiThread {
        restoreAppearance()
        WeConversationListViewApi.setDividerHidden(this, isEnabled && (layoutEnabled || hideDividersEnabled))
    }

    private fun bindRow(row: View, conversation: Any, context: WeConversationListViewApi.BindContext) {
        val dark = row.context.isDarkMode
        val palette = palette(row.context, dark)
        val unread = highlightUnreadEnabled && (numberField(conversation, "field_unReadCount") ?: 0L) > 0
        if (!layoutEnabled) {
            if (unread) {
                val previous = backgrounds[row]
                val original = if (previous != null) previous.original else row.background
                val accent = palette?.primary ?: 0x3CB371
                val highlight = ((accent and 0x00FFFFFF) or if (dark) 0x24000000 else 0x14000000).toDrawable()
                replaceBackground(row, LayerDrawable(arrayOf(original ?: ColorDrawable(), highlight)))
            } else restoreBackground(row)
            return
        }
        val state = rows.getOrPut(row) { RowState(row) }
        val island = state.island ?: IslandBackground(row.context).also { state.island = it }
        val pinned = isPinned(conversation)
        val container = WeConversationListViewApi.currentContainer()
        val pageColor = headerBackgroundColor(container, dark)
        val gapBefore = context.previousConversation?.let { isPinned(it) != pinned } == true
        val gapAfter = context.nextConversation?.let { isPinned(it) != pinned } == true
        state.gapTop = if (gapBefore) island.gap else 0
        island.update(dark, context.position == 0 || gapBefore,
            context.position == context.itemCount - 1 || gapAfter, gapBefore, unread, hideDividersEnabled, palette, pageColor)
        replaceBackground(row, island.drawable)
        val inset = 12.dpToPx(row.context)
        row.setPadding(state.left + inset, state.top + state.gapTop, state.right + inset, state.bottom)
        // Reused rows must lose their previous pin-boundary gap, including when already measured.
        if (row is ViewGroup) {
            for (i in 0 until row.childCount) {
                val child = row.getChildAt(i)
                if (child.background != null) replaceBackground(child, Color.TRANSPARENT.toDrawable())
            }
            val label = (row.getChildAt(1) as? ViewGroup)?.getChildAt(1)
            if (label?.background != null) replaceBackground(label, Color.TRANSPARENT.toDrawable())
        }
        container?.let { paintEmptyFooters(it, pageColor) }
    }

    private fun paintEmptyFooters(container: View, color: Int) {
        if (footerColors[container] == color) return
        val footers = WeConversationListViewApi.emptyFooterViews(container)
        if (footers.isEmpty()) return
        fun paint(view: View) {
            val applied = backgrounds[view]?.applied as? LayerDrawable
            if (applied == null) replaceBackground(view, LayerDrawable(arrayOf(color.toDrawable())))
            else (applied.getDrawable(0) as ColorDrawable).color = color
        }
        footers.forEach { paint(it); paint(it.getChildAt(0)) }
        footerColors[container] = color
    }

    // Sample an isolated drawable, never the live host background. setBounds()/draw() on a
    // live drawable can invalidate its View callback and alter ripple/render state while
    // ListView is binding rows (including during the taskbar return animation).
    private val headerPixel by lazy { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }
    private val headerCanvas by lazy { Canvas(headerPixel) }

    private fun headerBackgroundColor(container: View?, dark: Boolean): Int {
        var header = container?.let { WeConversationListViewApi.actionBarView(it) }
        while (header != null) {
            val background = header.background
            if (background != null) {
                val sample = background.constantState?.newDrawable(header.resources)?.mutate()
                // View-backed AppCompat backgrounds have no ConstantState. Do not draw them:
                // their draw() may delegate to the live ActionBarContainer and its drawables.
                if (sample != null && sample !== background) {
                    sample.state = background.state.clone()
                    sample.level = background.level
                    sample.alpha = background.alpha
                    sample.colorFilter = background.colorFilter
                    sample.setBounds(0, 0, 1, 1)
                    headerPixel.eraseColor(Color.TRANSPARENT)
                    sample.draw(headerCanvas)
                    val color = headerPixel.getPixel(0, 0)
                    if (Color.alpha(color) == 255) return color
                }
            }
            header = header.parent as? View
        }
        // Native WeChat title-bar neutrals, not the former iOS-like island page colors.
        return if (dark) 0xFF191919.toInt() else 0xFFEDEDED.toInt()
    }

    private fun replaceBackground(view: View, drawable: Drawable) {
        val previous = backgrounds.remove(view)
        val original = if (previous != null) previous.original else view.background
        backgrounds[view] = BackgroundState(original, drawable)
        if (view.background !== drawable) view.background = drawable
    }

    private fun restoreBackground(view: View) {
        val state = backgrounds.remove(view) ?: return
        view.background = state.original
    }

    private fun restoreAppearance() {
        footerColors.clear()
        val snapshots = backgrounds.entries.map { it.key to it.value.original }
        backgrounds.clear()
        snapshots.forEach { (view, background) -> view.background = background }
        val rowSnapshots = rows.entries.map { it.key to it.value }
        rows.clear()
        rowSnapshots.forEach { (view, state) -> view.setPadding(state.left, state.top, state.right, state.bottom) }
    }

    private data class Palette(val surface: Int, val primary: Int, val primaryContainer: Int, val divider: Int)

    private fun palette(context: Context, dark: Boolean): Palette? {
        // Use WeFuck's existing gate; do not import upstream's incompatible Monet runtime.
        if (!(ThemeSettings.applyToWechat && ThemeSettings.customColor)) return null
        val seed = SeedResolver.customSeed(context, dark)
        val key = listOf(seed, dark, ThemeSettings.paletteStyle, ThemeSettings.effectiveColorSpec)
        if (key != paletteKey) {
            val colors = SeedResolver.materialScheme(seed, dark)
            cachedPalette = Palette(colors.surface.toArgb(), colors.primary.toArgb(),
                colors.primaryContainer.toArgb(), colors.outlineVariant.toArgb())
            paletteKey = key
        }
        return cachedPalette
    }

    private class IslandBackground(context: Context) {
        private val surface = GradientDrawable()
        private val mask = GradientDrawable().apply { setColor(Color.WHITE) }
        private val divider = ColorDrawable()
        private val page = ColorDrawable()
        private val radius = 20.dpToPx(context).toFloat()
        private val inset = 12.dpToPx(context)
        val gap = 8.dpToPx(context)
        private var hasGap = false
        private val layers = LayerDrawable(arrayOf(surface, divider)).apply {
            setLayerHeight(1, 1)
            setLayerGravity(1, Gravity.BOTTOM or Gravity.FILL_HORIZONTAL)
            setLayerInsetRelative(1, 76.dpToPx(context), 0, 0, 0)
        }
        private val ripple = RippleDrawable(ColorStateList.valueOf(0), layers, mask)
        val drawable = LayerDrawable(arrayOf(page, InsetDrawable(ripple, inset, 0, inset, 0)))

        fun update(dark: Boolean, first: Boolean, last: Boolean, gapBefore: Boolean,
                   unread: Boolean, hideDivider: Boolean, palette: Palette?, pageColor: Int) {
            if (hasGap != gapBefore) {
                drawable.setDrawable(1, InsetDrawable(ripple, inset, if (gapBefore) gap else 0, inset, 0))
                hasGap = gapBefore
            }
            val top = if (first) radius else 0f
            val bottom = if (last) radius else 0f
            val corners = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
            surface.cornerRadii = corners
            mask.cornerRadii = corners
            page.color = pageColor
            surface.setColor(when {
                unread && palette != null -> palette.primaryContainer
                unread && dark -> 0xFF20372C.toInt()
                unread -> 0xFFECF6EF.toInt()
                palette != null -> palette.surface
                dark -> 0xFF1C1C1E.toInt()
                else -> Color.WHITE
            })
            divider.color = when {
                last || hideDivider -> Color.TRANSPARENT
                palette != null -> palette.divider
                dark -> 0xFF303033.toInt()
                else -> 0xFFEDEDEF.toInt()
            }
            ripple.setColor(ColorStateList.valueOf(if (dark) 0x20FFFFFF else 0x14000000))
        }
    }

    private fun isPinned(conversation: Any): Boolean =
        (numberField(conversation, "field_flag") ?: 0L) and PLACED_TOP_BIT != 0L

    private fun numberField(model: Any, name: String): Long? {
        val key = model.javaClass to name
        if (key in failuresLogged) return null
        return try {
            val field = fields.computeIfAbsent(key) {
                generateSequence(model.javaClass) { it.superclass }
                    .flatMap { it.declaredFields.asSequence() }
                    .first { it.name == name }.apply { isAccessible = true }
            }
            (field.get(model) as? Number)?.toLong()
        } catch (error: Exception) {
            if (failuresLogged.add(key)) WeLogger.w(TAG, "Cannot read $name on ${model.javaClass.name}", error)
            null
        }
    }
}
