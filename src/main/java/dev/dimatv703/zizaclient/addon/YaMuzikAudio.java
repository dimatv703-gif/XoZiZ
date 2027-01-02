package dev.dimatv703.zizaclient.addon;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public final class YaMuzikAudio {
    private static final AtomicBoolean STOP = new AtomicBoolean(true);
    private static final AtomicLong GENERATION = new AtomicLong();
    private static final int MAX_RECONNECTS = 5;
    private static volatile SourceDataLine line;
    private static volatile Thread worker;
    private static volatile float volume = 0.8f;
    private static volatile boolean paused = false;
    private static volatile long positionMs = 0L;
    private static volatile long durationMs = 0L;
    private static volatile String currentUrl;
    private static volatile Runnable currentStarted, currentFinished;
    private static volatile java.util.function.Consumer<String> currentError;

    private YaMuzikAudio() {}

    public static synchronized void play(String url, Runnable started, Runnable finished,
                                          java.util.function.Consumer<String> error) {
        play(url, 0L, started, finished, error, 0L);
    }

    public static synchronized void play(String url, long duration, Runnable started, Runnable finished,
                                         java.util.function.Consumer<String> error, long startAtMs) {
        stop();
        currentUrl = url;
        durationMs = Math.max(0L, duration);
        currentStarted = started;
        currentFinished = finished;
        currentError = error;
        positionMs = Math.max(0L, startAtMs);
        long generation = GENERATION.incrementAndGet();
        STOP.set(false);
        paused = false;
        worker = new Thread(() -> runPlayback(url, generation, started, finished, error, positionMs),
                "zizaClient-YaMuzik-Audio");
        worker.setDaemon(true);
        worker.start();
    }

    private static void runPlayback(String url, long generation, Runnable started, Runnable finished,
                                    java.util.function.Consumer<String> error, long startAtMs) {
        SourceDataLine output = null;
        boolean announced = false;
        long resumeAt = 0L;
        long decodedMs = 0L;
        int reconnects = 0;
        String lastFailure = null;
        try {
            while (generation == GENERATION.get() && !STOP.get()) {
                HttpURLConnection connection = null;
                Bitstream bitstream = null;
                CountingInputStream counted = null;
                long expectedTotal = -1L;
                try {
                    connection = openAudioConnection(url, resumeAt);
                    int status = connection.getResponseCode();
                    if (status != HttpURLConnection.HTTP_OK && status != HttpURLConnection.HTTP_PARTIAL) {
                        throw new IOException("CDN вернул HTTP " + status);
                    }
                    if (resumeAt > 0 && status != HttpURLConnection.HTTP_PARTIAL) {
                        throw new IOException("CDN не поддерживает докачку аудиопотока (HTTP " + status + ").");
                    }
                    String contentType = connection.getContentType();
                    if (contentType != null && (contentType.toLowerCase().contains("text/html")
                            || contentType.toLowerCase().contains("application/json"))) {
                        throw new IOException("Вместо аудио CDN вернул " + contentType + ".");
                    }
                    long contentLength = connection.getContentLengthLong();
                    expectedTotal = contentLength < 0 ? -1 : resumeAt + contentLength;
                    counted = new CountingInputStream(new BufferedInputStream(connection.getInputStream(), 16384));
                    bitstream = new Bitstream(counted);
                    Decoder decoder = new Decoder();
                    Header header;
                    boolean gotFrame = false;
                    while (generation == GENERATION.get() && !STOP.get()
                            && (header = bitstream.readFrame()) != null) {
                        gotFrame = true;
                        try {
                            SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                            int channels = samples.getChannelCount();
                            int sampleRate = samples.getSampleFrequency();
                            if (channels < 1 || channels > 2 || sampleRate <= 0) {
                                throw new UnsupportedAudioFileException("Неподдерживаемый MP3-параметр: "
                                        + sampleRate + " Hz, каналов: " + channels);
                            }
                            if (output == null) {
                                AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                                        sampleRate, 16, channels, channels * 2, sampleRate, false);
                                DataLine.Info info = new DataLine.Info(SourceDataLine.class, pcm);
                                output = (SourceDataLine) AudioSystem.getLine(info);
                                line = output;
                                output.open(pcm, 65536);
                                if (!paused) output.start();
                            }
                            short[] pcmSamples = samples.getBuffer();
                            int count = samples.getBufferLength();
                            long frameStartMs = decodedMs;
                            long frameDurationMs = Math.max(1L, (long) count * 1000L / (sampleRate * channels));
                            decodedMs += frameDurationMs;
                            int skip = 0;
                            if (frameStartMs < startAtMs) {
                                skip = (int) Math.min(count, Math.max(0L,
                                        (startAtMs - frameStartMs) * sampleRate * channels / 1000L));
                            }
                            if (skip >= count) {
                                positionMs = decodedMs;
                                continue;
                            }
                            byte[] pcmBytes = new byte[(count - skip) * 2];
                            float gain = volume;
                            for (int i = skip; i < count; i++) {
                                int sample = Math.max(Short.MIN_VALUE,
                                        Math.min(Short.MAX_VALUE, (int) (pcmSamples[i] * gain)));
                                int outIndex = (i - skip) * 2;
                                pcmBytes[outIndex] = (byte) sample;
                                pcmBytes[outIndex + 1] = (byte) (sample >> 8);
                            }
                            int offset = 0;
                            while (offset < pcmBytes.length && generation == GENERATION.get() && !STOP.get()) {
                                while (paused && generation == GENERATION.get() && !STOP.get()) {
                                    if (output.isRunning()) output.stop();
                                    Thread.sleep(40L);
                                }
                                if (generation != GENERATION.get() || STOP.get()) break;
                                if (!output.isRunning()) output.start();
                                offset += output.write(pcmBytes, offset, pcmBytes.length - offset);
                            }
                            positionMs = decodedMs;
                            if (!announced && generation == GENERATION.get() && !STOP.get()) {
                                announced = true;
                                started.run();
                            }
                        } finally {
                            bitstream.closeFrame();
                        }
                    }

                    long received = counted.count();
                    if (generation == GENERATION.get() && !STOP.get()
                            && expectedTotal > 0 && received + resumeAt < expectedTotal) {
                        throw new EOFException("Соединение оборвалось: получено "
                                + (received + resumeAt) + " из " + expectedTotal + " байт.");
                    }
                    if (!gotFrame && !announced && resumeAt == 0) {
                        throw new UnsupportedAudioFileException("В ответе CDN нет MP3-кадров. Проверь ссылку на аудио.");
                    }
                    if (generation == GENERATION.get() && !STOP.get()) {
                        if (output != null) {
                            output.drain();
                            finished.run();
                        } else if (!announced) {
                            throw new UnsupportedAudioFileException("Аудиопоток пуст.");
                        }
                    }
                    return;
                } catch (Exception failure) {
                    if (generation != GENERATION.get() || STOP.get()) return;
                    lastFailure = failure.getMessage() == null
                            ? failure.getClass().getSimpleName() : failure.getMessage();
                    long received = counted == null ? 0 : counted.count();
                    long nextOffset = resumeAt + received;
                    if (nextOffset <= resumeAt || reconnects >= MAX_RECONNECTS) throw failure;
                    resumeAt = nextOffset;
                    reconnects++;
                    try {
                        if (bitstream != null) bitstream.close();
                        else if (counted != null) counted.close();
                    } catch (Exception ignored) {}
                    bitstream = null;
                    counted = null;
                    if (connection != null) connection.disconnect();
                    connection = null;
                    Thread.sleep(Math.min(5000L, 500L << (reconnects - 1)));
                } finally {
                    if (bitstream != null) {
                        try { bitstream.close(); } catch (Exception ignored) {}
                    } else if (counted != null) {
                        try { counted.close(); } catch (Exception ignored) {}
                    }
                    if (connection != null) connection.disconnect();
                }
            }
        } catch (Exception | LinkageError failure) {
            if (generation == GENERATION.get() && !STOP.get()) {
                String detail = failure.getMessage() == null
                        ? failure.getClass().getSimpleName() : failure.getMessage();
                if (reconnects > 0) detail += " (после " + reconnects + " попыток восстановления)";
                error.accept("Ошибка аудио (" + failure.getClass().getSimpleName() + "): " + detail);
            }
        } finally {
            if (output != null) {
                try { output.stop(); } catch (Exception ignored) {}
                try { output.flush(); } catch (Exception ignored) {}
                try { output.close(); } catch (Exception ignored) {}
            }
            if (generation == GENERATION.get()) {
                line = null;
                STOP.set(true);
            }
        }
    }

    /**
     * Yandex CDN may answer with HTTP 308. HttpURLConnection does not reliably
     * follow 308 on every Java runtime, so follow redirects explicitly and keep
     * the Range header when resuming an interrupted stream.
     */
    private static HttpURLConnection openAudioConnection(String initialUrl, long resumeAt) throws IOException {
        URL current = new URL(initialUrl);
        for (int redirects = 0; redirects <= 8; redirects++) {
            HttpURLConnection connection = (HttpURLConnection) current.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36");
            connection.setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,application/octet-stream;q=0.8,*/*;q=0.5");
            connection.setRequestProperty("Accept-Encoding", "identity");
            if (resumeAt > 0) connection.setRequestProperty("Range", "bytes=" + resumeAt + "-");

            int status = connection.getResponseCode();
            if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                String location = connection.getHeaderField("Location");
                connection.disconnect();
                if (location == null || location.isBlank()) {
                    throw new IOException("CDN перенаправил поток (HTTP " + status + "), но не прислал Location.");
                }
                URL redirected = new URL(current, location);
                if (!"https".equalsIgnoreCase(redirected.getProtocol())) {
                    throw new IOException("CDN перенаправил аудиопоток на небезопасный адрес.");
                }
                current = redirected;
                continue;
            }
            return connection;
        }
        throw new IOException("Слишком много перенаправлений CDN (более 8).");
    }

    private static final class CountingInputStream extends FilterInputStream {
        private long count;
        CountingInputStream(InputStream input) { super(input); }
        @Override public int read() throws IOException {
            int value = super.read();
            if (value >= 0) count++;
            return value;
        }
        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
            int value = super.read(bytes, offset, length);
            if (value > 0) count += value;
            return value;
        }
        long count() { return count; }
    }

    public static synchronized void stop() {
        GENERATION.incrementAndGet();
        STOP.set(true);
        paused = false;
        SourceDataLine active = line;
        if (active != null) {
            try { active.stop(); } catch (Exception ignored) {}
            try { active.flush(); } catch (Exception ignored) {}
            try { active.close(); } catch (Exception ignored) {}
        }
        Thread thread = worker;
        if (thread != null && thread != Thread.currentThread()) thread.interrupt();
        worker = null;
    }

    public static synchronized void togglePause() {
        if (STOP.get()) return;
        paused = !paused;
        SourceDataLine active = line;
        if (active != null) {
            if (paused) { active.stop(); active.flush(); }
            else active.start();
        }
    }

    public static boolean isPaused() { return paused; }
    public static float getVolume() { return volume; }
    public static long getPositionMs() { return positionMs; }
    public static long getDurationMs() { return durationMs; }

    public static synchronized void seekTo(long targetMs) {
        String url = currentUrl;
        if (url == null || durationMs <= 0 || STOP.get()) return;
        play(url, durationMs, currentStarted, currentFinished, currentError,
                Math.max(0L, Math.min(durationMs, targetMs)));
    }

    public static void setVolume(float value) {
        volume = Math.max(0f, Math.min(1f, value));
    }

    public static boolean isPlaying() {
        // Keep the compact HUD widget visible while a track is paused or the
        // audio line is being initialized/recreated. STOP is the only inactive state.
        return currentUrl != null && !STOP.get();
    }
}
