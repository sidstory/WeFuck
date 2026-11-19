package com.smice.wefuck.ui.utils

import android.content.Context
import android.view.ContextThemeWrapper
import com.smice.wefuck.loader.utils.ResourcesInjector
import com.smice.wefuck.utils.reflection.ClassLoaders

class CommonContextWrapper(val base: Context) : ContextThemeWrapper(base, base.theme) {

    init {
        ResourcesInjector.injectModuleRes(resources)
    }

    override fun getClassLoader(): ClassLoader = ClassLoaders.MODULE
}
