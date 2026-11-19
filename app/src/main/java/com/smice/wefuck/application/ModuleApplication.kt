package com.smice.wefuck.application

import android.app.Application
import com.smice.wefuck.loader.utils.NativeLoader
import com.smice.wefuck.utils.HostInfo

class ModuleApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        HostInfo.init(this)
        // This process is the module's own settings app, which never runs the hook bootstrap.
        // MMKV must be initialized here or the first Compose frame that reads WePrefs crashes.
        NativeLoader.initModuleProcess(this)
    }
}
