package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import su.catlean.api.addon.feature.AddonModule;
import java.util.List;

public final class YaMuzikModule extends AddonModule {
    public static final YaMuzikModule INSTANCE = new YaMuzikModule();
    private YaMuzikModule() { super("yamuzik", "misc", List.of("yandexmusic", "ym")); }

    @Override public void onEnable() {
        Minecraft client = Minecraft.getInstance();
        Screen parent = client.gui.screen();
        if (!(parent instanceof YaMuzikScreen)) {
            client.gui.setScreen(new YaMuzikScreen(parent));
        }
    }

    @Override public void onDisable() {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() instanceof YaMuzikScreen screen) screen.onClose();
    }
}
