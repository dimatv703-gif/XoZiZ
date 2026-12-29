package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import su.catlean.client.services.ModuleManager;

/** YaMuzik is opened through its native module keybind, configurable in ClickGUI. */
public final class YaMuzikClient implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient() {
        // Intentionally no fixed Y key mapping. AddonModuleAdapter exposes the
        // standard zizaClient bind setting when YaMuzik is right-clicked in ClickGUI.
    }
}
