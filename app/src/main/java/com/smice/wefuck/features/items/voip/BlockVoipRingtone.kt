package com.smice.wefuck.features.items.voip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.smice.wefuck.dexkit.abc.IResolveDex
import com.smice.wefuck.dexkit.dsl.dexMethod
import com.smice.wefuck.features.core.ClickableFeature
import com.smice.wefuck.features.core.Feature
import com.smice.wefuck.preferences.WePrefs.Companion.prefOption
import com.smice.wefuck.ui.content.AlertDialogContent
import com.smice.wefuck.ui.content.Button
import com.smice.wefuck.ui.content.DefaultColumn
import com.smice.wefuck.ui.content.TextButton
import com.smice.wefuck.ui.content.dialogSwitchColors
import com.smice.wefuck.ui.content.dialogListItemColors
import com.smice.wefuck.ui.utils.showComposeDialog

@Feature(name = "屏蔽铃声", categories = ["音视频通话"], description = "屏蔽音视频通话铃声")
object BlockVoipRingtone : ClickableFeature(), IResolveDex {

    private var disableOutCall by prefOption("voip_disable_ringtone_out_call", true)
    private var disableInCall by prefOption("voip_disable_ringtone_in_call", false)

    private val methodPlaySound by dexMethod {
        matcher {
            usingEqStrings("MicroMsg.BaseSceneSetting", "playSound Failed Throwable t = ")
        }
    }

    override fun onEnable() {
        methodPlaySound.hookBefore {
            val params = args[1] as? Bundle ?: return@hookBefore
            val scene = params.getString("scene") ?: return@hookBefore
            if (scene == "start") {
                val isOutCall = params.getBoolean("isOutCall")
                val disOutCall = isOutCall && disableOutCall
                val disInCall = !isOutCall && disableInCall
                if (disOutCall || disInCall) {
                    result = false
                }
            }
        }
    }

    override fun onClick(context: ComponentActivity) {
        showComposeDialog(context) {
            var outCall by remember { mutableStateOf(disableOutCall) }
            var inCall by remember { mutableStateOf(disableInCall) }

            AlertDialogContent(
                title = { Text("屏蔽铃声") },
                text = {
                    DefaultColumn {
                        ListItem(
                            colors = dialogListItemColors(),
                            modifier = Modifier.clickable { outCall = !outCall },
                            trailingContent = { Switch(checked = outCall, onCheckedChange = { outCall = it }, colors = dialogSwitchColors()) },
                            supportingContent = { Text("屏蔽拨出音视频通话时的铃声") },
                            headlineContent = { Text("屏蔽呼出铃声") },
                        )
                        ListItem(
                            colors = dialogListItemColors(),
                            modifier = Modifier.clickable { inCall = !inCall },
                            trailingContent = { Switch(checked = inCall, onCheckedChange = { inCall = it }, colors = dialogSwitchColors()) },
                            supportingContent = { Text("屏蔽收到音视频通话请求时的铃声") },
                            headlineContent = { Text("屏蔽呼入铃声") },
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        disableOutCall = outCall
                        disableInCall = inCall
                        onDismiss()
                    }) { Text("保存") }
                },
                dismissButton = { TextButton(onDismiss) { Text("取消") } }
            )
        }
    }
}
