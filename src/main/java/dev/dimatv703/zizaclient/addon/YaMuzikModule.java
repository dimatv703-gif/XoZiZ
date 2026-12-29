package dev.dimatv703.zizaclient.addon;

import su.zizaclient.api.addon.feature.AddonModule;
import java.util.List;

public final class YaMuzikModule extends AddonModule {
    public static final YaMuzikModule INSTANCE = new YaMuzikModule();
    private YaMuzikModule() { super("yamuzik", "misc", List.of("yandexmusic", "ym")); }
    @Override public void onDisable() { YaMuzikAudio.stop(); YaMuzikState.clear(); }
}
