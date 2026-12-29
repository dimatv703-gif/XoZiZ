package dev.dimatv703.zizaclient.addon;

public final class YaMuzikState {
    private static volatile YandexMusicClient.Track current;
    private YaMuzikState() {}
    public static YandexMusicClient.Track getCurrent() { return current; }
    public static void setCurrent(YandexMusicClient.Track track) { current = track; }
    public static void clear() { current = null; }
}
