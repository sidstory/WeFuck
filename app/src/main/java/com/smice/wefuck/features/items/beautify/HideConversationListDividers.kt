package com.smice.wefuck.features.items.beautify

import com.smice.wefuck.features.api.ui.WeConversationListViewApi
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.features.core.SwitchFeature

@Feature(name = "隐藏对话列表分割线", categories = ["界面美化"], description = "隐藏主页对话列表里对话间的分割线")
object HideConversationListDividers : SwitchFeature() {
    override fun onEnable() {
        WeConversationListViewApi.setDividerHidden(this, true)
    }

    override fun onDisable() {
        WeConversationListViewApi.removeDividerOwner(this)
    }
}
