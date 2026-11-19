package com.smice.wefuck.features.api.ui

import android.app.Activity
import com.tencent.mm.ui.LauncherUI
import com.smice.wefuck.features.core.ApiFeature
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.ui.utils.LifecycleOwnerProvider
import com.smice.wefuck.ui.utils.rootView
import com.smice.wefuck.ui.utils.setLifecycleOwner

@Feature(name = "Compose 生命周期提供方", categories = ["API"])
object WeViewTreeLifecycleProvider : ApiFeature() {

    override fun onEnable() {
        LauncherUI::class.hookAfterOnCreate {
            val activity = thisObject as Activity

            val lifecycleOwner = LifecycleOwnerProvider.lifecycleOwner

            val decorView = activity.window.decorView
            decorView.setLifecycleOwner(lifecycleOwner)
            activity.rootView.setLifecycleOwner(lifecycleOwner)
        }
    }
}
