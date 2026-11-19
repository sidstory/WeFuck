package com.smice.wefuck.loader.startup

import com.smice.wefuck.loader.abc.IHookBridge
import com.smice.wefuck.loader.abc.ILoaderService

object StartupInfo {

    lateinit var modulePath: String
    lateinit var loaderService: ILoaderService
    var hookBridge: IHookBridge? = null
}
