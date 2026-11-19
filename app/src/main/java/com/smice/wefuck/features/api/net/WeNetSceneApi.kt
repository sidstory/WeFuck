package com.smice.wefuck.features.api.net

import dev.ujhhgtg.reflekt.reflekt
import com.smice.wefuck.dexkit.abc.IResolveDex
import com.smice.wefuck.dexkit.dsl.dexClass
import com.smice.wefuck.dexkit.dsl.dexMethod
import com.smice.wefuck.features.core.ApiFeature
import com.smice.wefuck.features.core.Feature

@Feature(name = "NetScene 服务", categories = ["API"], description = "提供 NetScene 发送能力")
object WeNetSceneApi : ApiFeature(), IResolveDex {

    fun sendNetScene(netScene: Any) {
        val queue = classMmKernel.clazz.reflekt()
            .firstMethod {
                returnType = methodAddNetSceneToQueue.method.declaringClass
            }.invokeStatic()!!
        methodAddNetSceneToQueue.method.invoke(queue, netScene, 0)
    }

    val classMmKernel by dexClass {
        matcher {
            usingEqStrings("MicroMsg.MMKernel", "Kernel not null, has initialized.")
        }
    }

    val methodAddNetSceneToQueue by dexMethod {
        matcher {
            usingEqStrings("MicroMsg.NetSceneQueue", "forbid in waiting: type=", "forbid in running: type=")
        }
    }
}
