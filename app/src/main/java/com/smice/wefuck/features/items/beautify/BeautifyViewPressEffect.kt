package com.smice.wefuck.features.items.beautify

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import dev.ujhhgtg.reflekt.reflekt
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.features.core.SwitchFeature
import com.smice.wefuck.utils.android.isDarkMode

// Ported from Ujhhgtg/WeKit (dev, af7a994f).
@Feature(name = "美化组件按下效果", categories = ["界面美化"], description = "为可点击的微信自定义组件添加涟漪反馈，保留已有涟漪背景")
object BeautifyViewPressEffect : SwitchFeature() {

    override fun onEnable() {
        View::class.reflekt().firstMethod {
            name = "setBackgroundDrawable"
            parameters(Drawable::class)
        }.hookBefore {
            val view = thisObject as View
            val original = args[0] as? Drawable
            // Narrow upstream's non-android filter to host views; never wrap module/system UI.
            if (!view.javaClass.name.startsWith("com.tencent.mm.")) return@hookBefore
            if (!view.isClickable || containsRipple(original)) return@hookBefore
            val color = if (view.context.isDarkMode) 0x20FFFFFF else 0x1F000000
            args[0] = RippleDrawable(ColorStateList.valueOf(color), original, null)
        }
    }

    private fun containsRipple(drawable: Drawable?): Boolean = when (drawable) {
        is RippleDrawable -> true
        is InsetDrawable -> containsRipple(drawable.drawable)
        is LayerDrawable -> (0 until drawable.numberOfLayers).any { containsRipple(drawable.getDrawable(it)) }
        else -> false
    }
}
