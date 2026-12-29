package dev.dimatv703.zizaclient.addon;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class YaMuzikClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("clicktp_zizaclient", "yamuzik"));
    private static KeyMapping openMenu;

    @Override public void onInitializeClient() {
        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.clicktp_zizaclient.yamuzik", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_Y, CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.consumeClick()) {
                if (client.player != null && !(client.gui.screen() instanceof YaMuzikScreen)) {
                    client.gui.setScreen(new YaMuzikScreen(client.gui.screen()));
                }
            }
        });
    }
}
