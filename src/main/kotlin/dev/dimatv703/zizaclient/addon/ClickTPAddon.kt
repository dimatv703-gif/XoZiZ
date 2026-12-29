package dev.dimatv703.zizaclient.addon

import su.zizaclient.api.addon.CatLeanAddon
import su.zizaclient.api.addon.CatLeanApi

object ClickTPAddon : CatLeanAddon {
    override fun onCatLeanAddon(api: CatLeanApi) {
        fun register(name: String, action: () -> Unit) {
            try {
                action()
            } catch (error: Throwable) {
                api.logger("clicktp").info(
                    "Failed to register $name: ${error.javaClass.simpleName}: ${error.message}"
                )
            }
        }

        register("ClickTP") { api.registry.registerModule(ClickTPModule) }
        register("auraZ") { api.registry.registerModule(AuraZModule) }
        register("EbatteSratte") { api.registry.registerModule(EbatteSratteModule) }
        register("Troll") { api.registry.registerModule(TrollModule) }
        register("Twerk") { api.registry.registerModule(TwerkModule) }
        register("SkinDerp") { api.registry.registerModule(SkinDerpModule) }
        register("Derp") { api.registry.registerModule(DerpModule) }
        register("HandDerp") { api.registry.registerModule(HandDerpModule) }
        register("SpiderG") { api.registry.registerModule(SpiderGModule) }
        register("YaMuzik") { api.registry.registerModule(YaMuzikModule.INSTANCE) }
        register("FriendsAC") { api.registry.registerModule(FriendsACModule) }
        register("YaMuzik HUD widget") { api.registry.registerWidget(YaMuzikWidget()) }
        register("Friends online HUD widget") { api.registry.registerWidget(FriendsOnlineWidget()) }

        api.logger("clicktp").info("ClickTP addon loaded")
    }
}
