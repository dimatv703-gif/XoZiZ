package dev.dimatv703.zizaclient.addon;

import su.catlean.api.addon.feature.AddonModule;
import su.catlean.api.setting.settings.BindSetting;
import java.util.List;

public final class YaMuzikModule extends AddonModule {
    public static final YaMuzikModule INSTANCE = new YaMuzikModule();
    private static volatile BindSetting openMenuBind;

    private YaMuzikModule() {
        super("yamuzik", "misc", List.of("yandexmusic", "ym"));
    }

    public void setOpenMenuBind(BindSetting setting) {
        openMenuBind = setting;
    }

    public static BindSetting getOpenMenuBind() {
        return openMenuBind;
    }
}
