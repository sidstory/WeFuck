package com.smice.wefuck.features.api.ui

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.HeaderViewListAdapter
import android.widget.ListView
import dev.ujhhgtg.reflekt.reflekt
import com.smice.wefuck.dexkit.abc.IResolveDex
import com.smice.wefuck.dexkit.dsl.DexMethodDelegate
import com.smice.wefuck.dexkit.dsl.dexMethod
import com.smice.wefuck.dexkit.dsl.dexField
import com.smice.wefuck.features.core.ApiFeature
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.utils.HookParam
import com.smice.wefuck.utils.WeLogger
import com.smice.wefuck.utils.android.runOnUiThread
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Collections
import java.util.IdentityHashMap
import java.util.WeakHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ConcurrentHashMap

/** Binding/divider coordination ported from Ujhhgtg/WeKit; retains local DexKit resolution. */
@Feature(name = "会话列表 View 绑定监听服务", categories = ["API"], description = "提供会话列表绑定、刷新与分割线协调能力")
object WeConversationListViewApi : ApiFeature(), IResolveDex {
    private const val TAG = "WeConversationListViewApi"

    data class BindContext(
        val position: Int,
        val itemCount: Int,
        val previousConversation: Any?,
        val nextConversation: Any?,
    )

    fun interface IBindViewListener {
        fun onBind(param: HookParam, row: View, conversation: Any, context: BindContext)
    }

    private val listeners = CopyOnWriteArrayList<IBindViewListener>()
    private var latestAdapter: WeakReference<Any>? = null
    private var latestContainer: WeakReference<View>? = null
    private val dividerOwners = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
    private data class ListDivider(val drawable: Drawable?, val height: Int, val applied: Drawable)
    private val listDividers = WeakHashMap<ListView, ListDivider>()
    private val rowDividers = WeakHashMap<View, Int>()
    private data class RecyclerAccess(val count: Method, val item: Method)
    private val recyclerAccessors = ConcurrentHashMap<Class<*>, RecyclerAccess>()

    private val methodLegacyGetView by dexMethod(allowFailure = true) {
        searchPackages("com.tencent.mm.ui.conversation")
        matcher {
            name = "getView"
            paramTypes("int", "android.view.View", "android.view.ViewGroup")
            usingEqStrings("MicroMsg.ConversationWithCacheAdapter", "Get Item duplicated: positionMaps: %s username [%s, %d] Map: %s datas: %d")
        }
    }
    private val methodMvvmGetView by dexMethod(allowFailure = true) {
        matcher {
            declaredClass {
                usingEqStrings("MicroMsg.ConversationAdapter.MvvmConversationAdapter", "Get Item duplicated: positionMaps: %s username [%s, %d] Map: %s datas: %d")
            }
            name = "getView"
            paramTypes("int", "android.view.View", "android.view.ViewGroup")
        }
    }
    // Optional host architecture on newer WeChat versions, not AndroidX bundled by this module.
    private val methodRecyclerBind by dexMethod(allowFailure = true) {
        matcher {
            paramTypes(null, null, "int", "int", "boolean", "java.util.List")
            returnType = "void"
            usingEqStrings("GROUP_KEY_TOP")
        }
    }

    private val fieldListActionBar by dexField(allowFailure = true) {
        matcher {
            declaredClass = "com.tencent.mm.ui.conversation.ConversationListView"
            type = "android.view.View"
            addReadMethod {
                paramCount = 0
                returnType = "void"
                usingEqStrings("resetActionBarView")
            }
        }
    }

    private val fieldRecyclerActionBar by dexField(allowFailure = true) {
        matcher {
            declaredClass {
                usingEqStrings("MicroMsg.ConversationRecyclerView", "[flushPendingHeaders] flushing %d headers")
            }
            type = "android.view.View"
            addReadMethod {
                paramCount = 0
                returnType = "void"
                usingEqStrings("resetActionBarView\$app_release")
            }
        }
    }

    /** The native header associated with this list, not a different tab's toolbar. */
    fun actionBarView(container: View): View? {
        val target = if (container is ListView) fieldListActionBar else fieldRecyclerActionBar
        if (target.isPlaceholder) return null
        return target.field.get(container) as? View
    }

    override fun onEnable() {
        hookListBinding(methodLegacyGetView)
        hookListBinding(methodMvvmGetView)
        if (!methodRecyclerBind.isPlaceholder) {
            val holderClass = methodRecyclerBind.method.parameterTypes[0]
            val adapterField = holderClass.declaredFields.singleOrNull { field ->
                !View::class.java.isAssignableFrom(field.type) &&
                    generateSequence(field.type) { it.superclass }.any {
                        // Adapter's nested class name may itself be obfuscated in WeChat.
                        it.name.startsWith("androidx.recyclerview.widget.")
                    }
            }?.apply { isAccessible = true }
            val containerField = holderClass.declaredFields.singleOrNull {
                it.type.name == "androidx.recyclerview.widget.RecyclerView"
            }?.apply { isAccessible = true }
            val itemViewField = generateSequence(holderClass) { it.superclass }
                .flatMap { it.declaredFields.asSequence() }
                .firstOrNull { it.name == "itemView" }?.apply { isAccessible = true }
            if (adapterField != null && containerField != null && itemViewField != null) {
                hookRecyclerBinding(adapterField, containerField, itemViewField)
            } else {
                WeLogger.w(TAG, "Unrecognized RecyclerView holder; keeping ListView bindings active")
            }
        }
        if (methodLegacyGetView.isPlaceholder && methodMvvmGetView.isPlaceholder && methodRecyclerBind.isPlaceholder) {
            WeLogger.w(TAG, "No supported conversation adapter found")
        }
    }

    private fun hookListBinding(method: DexMethodDelegate) {
        if (method.isPlaceholder) return
        method.hookAfter {
            val row = result as? View ?: return@hookAfter
            val adapter = thisObject as BaseAdapter
            dispatch(this, row, adapter, args[2] as? View, args[0] as Int, adapter.count, adapter::getItem)
        }
    }

    private fun hookRecyclerBinding(adapterField: Field, containerField: Field, itemViewField: Field) {
        methodRecyclerBind.hookAfter {
            val holder = args[0]!!
            val adapter = adapterField.get(holder)!!
            val row = itemViewField.get(holder) as View
            val access = recyclerAccessors.computeIfAbsent(adapter.javaClass) {
                RecyclerAccess(
                    adapter.reflekt().firstMethod { name = "getCount"; parameters(); superclass() }.self,
                    adapter.reflekt().firstMethod { name = "getItem"; parameters(Int::class); superclass() }.self,
                )
            }
            val count = access.count.invoke(adapter) as Int
            dispatch(this, row, adapter, containerField.get(holder) as? View, args[2] as Int, count) {
                access.item.invoke(adapter, it)
            }
        }
    }

    private fun dispatch(
        param: HookParam, row: View, adapter: Any, container: View?,
        position: Int, count: Int, itemAt: (Int) -> Any?,
    ) {
        latestAdapter = WeakReference(adapter)
        if (container != null) latestContainer = WeakReference(container)
        if (listeners.isNotEmpty() && position in 0 until count) {
            val conversation = itemAt(position)
            if (conversation != null) {
                val context = BindContext(position, count,
                    if (position > 0) itemAt(position - 1) else null,
                    if (position + 1 < count) itemAt(position + 1) else null)
                for (listener in listeners) {
                    try {
                        listener.onBind(param, row, conversation, context)
                    } catch (error: Exception) {
                        WeLogger.e(TAG, "conversation bind listener failed", error)
                    }
                }
            }
        }
        // Preserve WeFuck's geometry-based detection instead of upstream's fixed child indices.
        row.post { applyRowDividers(row) }
        applyListDivider(container as? ListView)
    }

    fun addListener(listener: IBindViewListener) { listeners.addIfAbsent(listener) }
    fun removeListener(listener: IBindViewListener) { listeners.remove(listener) }
    fun currentContainer(): View? = latestContainer?.get()

    fun refresh() = runOnUiThread {
        val adapter = latestAdapter?.get() ?: return@runOnUiThread
        val container = latestContainer?.get()
        if (container is ListView) {
            val installed = container.adapter
            val actual = (installed as? HeaderViewListAdapter)?.wrappedAdapter ?: installed
            if (actual !== adapter) return@runOnUiThread
            applyListDivider(container)
        }
        if (adapter is BaseAdapter) adapter.notifyDataSetChanged()
        else adapter.reflekt().firstMethod { name = "notifyDataSetChanged"; parameters(); superclass() }.invoke()
    }

    fun setDividerHidden(owner: Any, hidden: Boolean) = runOnUiThread {
        if (hidden) dividerOwners.add(owner) else dividerOwners.remove(owner)
        if (dividerOwners.isEmpty()) {
            val originals = rowDividers.entries.map { it.key to it.value }
            rowDividers.clear()
            originals.forEach { (view, visibility) -> view.visibility = visibility }
        }
        refresh()
    }

    fun removeDividerOwner(owner: Any) = setDividerHidden(owner, false)

    private fun applyListDivider(list: ListView?) {
        list ?: return
        if (dividerOwners.isNotEmpty()) {
            val state = listDividers.getOrPut(list) {
                ListDivider(list.divider, list.dividerHeight, ColorDrawable(Color.TRANSPARENT))
            }
            if (list.divider !== state.applied) list.divider = state.applied
            list.dividerHeight = 0
        } else {
            val state = listDividers.remove(list) ?: return
            if (list.divider === state.applied) {
                list.divider = state.drawable
                list.dividerHeight = state.height
            }
        }
    }

    private fun applyRowDividers(row: View) {
        if (dividerOwners.isEmpty()) return
        val maxHeight = (6f * row.resources.displayMetrics.density).toInt()
        fun visit(view: View) {
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) visit(view.getChildAt(i))
            } else if (view.height in 1..maxHeight && view.width >= row.rootView.width * 2 / 3) {
                rowDividers.putIfAbsent(view, view.visibility)
                view.visibility = View.GONE
            }
        }
        visit(row)
    }

    fun emptyFooterViews(container: View): List<ViewGroup> {
        val candidates = if (container is ListView) {
            val adapter = container.adapter as? HeaderViewListAdapter ?: return emptyList()
            (adapter.count - adapter.footersCount until adapter.count).map {
                adapter.getView(it, null, container)
            }
        } else {
            container.reflekt().fields { type = View::class }.mapNotNull { it.get() as? View }
        }
        return candidates.mapNotNull { view ->
            (view as? ViewGroup)?.takeIf {
                it.childCount == 1 && it.getChildAt(0).javaClass == View::class.java
            }
        }
    }
}
