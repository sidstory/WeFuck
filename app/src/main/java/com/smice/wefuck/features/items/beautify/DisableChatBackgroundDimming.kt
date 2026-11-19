package com.smice.wefuck.features.items.beautify

import android.graphics.drawable.ColorDrawable
import android.view.View
import android.widget.ImageView
import dev.ujhhgtg.reflekt.reflekt
import com.smice.wefuck.dexkit.abc.IResolveDex
import com.smice.wefuck.dexkit.dsl.dexMethod
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.features.core.SwitchFeature

// Ported from Ujhhgtg/WeKit (dev, af7a994f), adapted to the local DexKit DSL.
@Feature(name = "禁用聊天背景压暗", categories = ["界面美化"], description = "移除聊天背景图片上的半透明黑色遮罩")
object DisableChatBackgroundDimming : SwitchFeature(), IResolveDex {

    private val methodSetChatBackground by dexMethod {
        matcher {
            usingEqStrings(
                "MicroMsg.ChattingUI.ChattingBackgroundComponent",
                "initBackground: info:%s bgId:%s",
            )
        }
    }

    override fun onEnable() {
        methodSetChatBackground.hookAfter {
            thisObject!!.reflekt().fields { type = ImageView::class }.forEach { field ->
                val view = field.get() as? ImageView ?: return@forEach
                // Do not hide the actual wallpaper: only the host's known dim overlay.
                if ((view.background as? ColorDrawable)?.color == 0x99000000.toInt()) {
                    view.visibility = View.GONE
                }
            }
        }
    }
}
