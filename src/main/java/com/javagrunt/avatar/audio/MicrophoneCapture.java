package com.javagrunt.avatar.audio;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;

/**
 * Reads the selected microphone on its own thread and publishes the newest {@link AudioReading}.
 * Audio is analyzed in memory and thrown away; nothing is recorded.
 */
public final class MicrophoneCapture implements AutoCloseable {

    private static final int BLOCK_MILLIS = 20;
    private static final int SILENT_BLOCKS_BEFORE_WARNING = 3_000 / BLOCK_MILLIS;
    private static final List<AudioFormat> FORMATS = List.of(
            new AudioFormat(48_000, 16, 1, true, false),
            new AudioFormat(44_100, 16, 1, true, false),
            new AudioFormat(48_000, 16, 2, true, false),
            new AudioFormat(44_100, 16, 2, true, false));

    // One thread runs every session in turn, so the old line is released before the new one opens.
    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("avatar-audio").daemon().factory());

    private volatile double gainDb;
    private volatile double gateDb;
    private volatile AudioReading latest = AudioReading.silence(System.nanoTime());
    private volatile String status = "Microphone off";
    private Session session;

    public AudioReading latest() {
        return latest;
    }

    public String status() {
        return status;
    }

    public void setLevels(double gainDb, double gateDb) {
        this.gainDb = gainDb;
        this.gateDb = gateDb;
    }

    /** Switches input. Returns immediately; the device opens on the audio thread. */
    public synchronized void select(String deviceId) {
        if (session != null) {
            session.cancel();
        }
        session = new Session(deviceId == null ? "" : deviceId);
        executor.execute(session);
    }

    @Override
    public synchronized void close() {
        if (session != null) {
            session.cancel();
        }
        executor.shutdownNow();
    }

    private final class Session implements Runnable {

        private final String deviceId;
        private volatile boolean running = true;
        private volatile TargetDataLine line;

        Session(String deviceId) {
            this.deviceId = deviceId;
        }

        void cancel() {
            running = false;
            TargetDataLine open = line;
            if (open != null) {
                // Closing can block in the driver, so keep it away from the calling (UI) thread.
                Thread.startVirtualThread(open::close);
            }
        }

        @Override
        public void run() {
            latest = AudioReading.silence(System.nanoTime());
            if (!running) {
                return;
            }
            if (deviceId.equals(MicrophoneDevice.NONE.id())) {
                status = "Microphone off";
                return;
            }
            status = "Opening microphone";
            try (TargetDataLine opened = open(deviceId)) {
                line = opened;
                opened.start();
                capture(opened);
                if (running) {
                    status = "Microphone stopped sending audio";
                }
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
                if (running) {
                    status = "Microphone error: " + e.getMessage();
                }
            } finally {
                latest = AudioReading.silence(System.nanoTime());
            }
        }

        private void capture(TargetDataLine open) {
            AudioFormat format = open.getFormat();
            int channels = format.getChannels();
            int frames = (int) (format.getSampleRate() * BLOCK_MILLIS / 1000);
            byte[] bytes = new byte[frames * format.getFrameSize()];
            float[] mono = new float[frames];
            AudioAnalyzer analyzer = new AudioAnalyzer();
            String listening = "Listening at %.0f Hz".formatted(format.getSampleRate());
            int silentBlocks = 0;
            while (running) {
                int read = open.read(bytes, 0, bytes.length);
                if (read <= 0) {
                    return;
                }
                int count = Pcm.toMono(bytes, read, channels, mono);
                AudioReading reading = analyzer.analyze(mono, count, format.getSampleRate(), gainDb, gateDb,
                        System.nanoTime());
                latest = reading;
                // A real microphone always has some noise. Pure zeros mean it is muted, idle, or blocked by the OS.
                silentBlocks = reading.peakDb() <= AudioReading.SILENCE_DB ? silentBlocks + 1 : 0;
                status = silentBlocks > SILENT_BLOCKS_BEFORE_WARNING
                        ? "Only silence received: check mute, the chosen input, and OS microphone permission" : listening;
            }
        }

        private static TargetDataLine open(String deviceId) throws LineUnavailableException {
            Mixer.Info mixer = findMixer(deviceId);
            LineUnavailableException last = null;
            for (AudioFormat format : FORMATS) {
                DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
                TargetDataLine candidate = null;
                try {
                    candidate = (TargetDataLine) (mixer == null
                            ? AudioSystem.getLine(info) : AudioSystem.getMixer(mixer).getLine(info));
                    candidate.open(format);
                    return candidate;
                } catch (LineUnavailableException | IllegalArgumentException e) {
                    if (candidate != null) {
                        candidate.close();
                    }
                    last = new LineUnavailableException(e.getMessage());
                }
            }
            throw last;
        }

        private static Mixer.Info findMixer(String deviceId) throws LineUnavailableException {
            if (deviceId.isEmpty()) {
                return null;
            }
            for (Mixer.Info info : AudioSystem.getMixerInfo()) {
                if (info.getName().equals(deviceId)) {
                    return info;
                }
            }
            throw new LineUnavailableException("\"" + deviceId + "\" is not connected");
        }
    }
}
