package dev.dimatv703.zizaclient.addon;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.lwjgl.glfw.GLFW;
import su.catlean.api.setting.settings.BindSetting;
import net.minecraft.client.Minecraft;
import su.catlean.api.event.events.render.RenderScreenEvent;
import su.catlean.api.event.events.render.Release2DEvent;
import su.catlean.gofra.Flow;
import su.catlean.gofra.Gofra;
import su.catlean.api.setting.values.Bind;

/** Opens YaMuzik using its dedicated module-setting bind, not a hard-coded key. */
public final class YaMuzikClient implements ClientModInitializer {
    private boolean wasDown;

    @Override
    public void onInitializeClient() {
        Gofra.INSTANCE.plug(this);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            BindSetting setting = YaMuzikModule.getOpenMenuBind();
            if (setting == null || client.player == null || client.level == null) {
                wasDown = false;
                return;
            }

            Bind bind = (Bind) setting.getObject2();
            int key = bind.getValue();
            boolean down = key > 0
                    && GLFW.glfwGetKey(client.getWindow().handle(), key) == GLFW.GLFW_PRESS;

            if (down && !wasDown && client.gui.screen() == null) {
                client.gui.setScreen(new YaMuzikScreen(null));
            }
            wasDown = down;
        });
    }

    @Flow
    private void onRenderScreen(RenderScreenEvent event) {
        if (Minecraft.getInstance().gui.screen() instanceof YaMuzikScreen screen) {
            screen.renderOverlay(event.getContext(), event.getMouseX(), event.getMouseY(), event.getDelta());
        }
    }

    @Flow
    private void onRelease2D(Release2DEvent event) {
        if (Minecraft.getInstance().gui.screen() instanceof YaMuzikScreen screen) {
            screen.renderTextOverlay();
        }
    }
}
