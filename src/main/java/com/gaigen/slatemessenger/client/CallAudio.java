package com.gaigen.slatemessenger.client;

import com.gaigen.slatemessenger.VoiceProtocol;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Local devices and short-lived PCM buffers. Java Sound I/O runs off the game and network threads. */
final class CallAudio {
    private static final int BUFFER_FRAMES = 3;
    private static final int PLAYBACK_QUEUE = 5;
    private static final long MAX_PLAYOUT_AGE = TimeUnit.MILLISECONDS.toNanos(150);
    private static final int[] DEVICE_RATES = {16_000, 48_000, 44_100};
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("slate-messenger");

    private volatile Session active;
    private Path settings;
    private Devices devices = new Devices("", "", "");

    enum DeviceKind { MICROPHONE, OUTPUT, SPEAKER }

    record Devices(String microphone, String output, String speaker) {}

    record Device(String id, String label) {}

    record Choices(Devices selected, List<Device> microphones, List<Device> outputs) {
        boolean supports(DeviceKind kind, String id) {
            return id.isEmpty() || (kind == DeviceKind.MICROPHONE ? microphones : outputs).stream()
                    .anyMatch(device -> device.id().equals(id));
        }
    }

    record State(boolean active, boolean muted, boolean speaker, boolean micError, boolean outputError,
                 long elapsedMillis) {}

    void load(Path path) {
        settings = path;
        if (Files.notExists(path)) return;
        try (var input = Files.newInputStream(path)) {
            var values = new Properties();
            values.load(input);
            devices = new Devices(values.getProperty("microphone", ""), values.getProperty("output", ""),
                    values.getProperty("speaker", ""));
        } catch (IOException | IllegalArgumentException error) {
            LOG.debug("Could not read the Messenger audio settings", error);
        }
    }

    Devices selectedDevices() {
        return devices;
    }

    static Choices choices(Devices selected) {
        var microphones = new ArrayList<Device>();
        var outputs = new ArrayList<Device>();
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            var mixer = AudioSystem.getMixer(info);
            var device = new Device(info.toString(), info.getName());
            if (supports(mixer, TargetDataLine.class)) microphones.add(device);
            if (supports(mixer, SourceDataLine.class)) outputs.add(device);
        }
        return new Choices(selected, List.copyOf(microphones), List.copyOf(outputs));
    }

    void select(DeviceKind kind, String id) {
        devices = switch (kind) {
            case MICROPHONE -> new Devices(id, devices.output, devices.speaker);
            case OUTPUT -> new Devices(devices.microphone, id, devices.speaker);
            case SPEAKER -> new Devices(devices.microphone, devices.output, id);
        };
        var session = active;
        if (session != null) session.devices = devices;
        save();
    }

    private void save() {
        if (settings == null) return;
        var values = new Properties();
        values.setProperty("microphone", devices.microphone);
        values.setProperty("output", devices.output);
        values.setProperty("speaker", devices.speaker);
        try {
            Files.createDirectories(settings.getParent());
            Path temporary = Files.createTempFile(settings.getParent(), "messenger-audio-", ".tmp");
            try {
                try (var output = Files.newOutputStream(temporary)) {
                    values.store(output, "Slate Messenger audio devices");
                }
                Files.move(temporary, settings, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException error) {
            LOG.debug("Could not save the Messenger audio settings", error);
        }
    }

    State state() {
        var session = active;
        if (session == null) return new State(false, true, false, false, false, 0);
        return new State(true, session.muted, session.speaker, session.micError, session.outputError,
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - session.started));
    }

    boolean matches(UUID call) {
        var session = active;
        return session != null && session.id.equals(call);
    }

    void start(UUID call, Consumer<VoiceProtocol.Frame> sender, Runnable changed) {
        if (matches(call)) return;
        stop();
        var session = new Session(call, sender, changed, devices);
        active = session;
        session.capture.start();
        session.playback.start();
    }

    void stop() {
        var session = active;
        active = null;
        if (session != null) session.stop();
    }

    boolean toggleMute() {
        var session = active;
        if (session == null) return false;
        session.toggleMute();
        return true;
    }

    boolean toggleSpeaker() {
        var session = active;
        if (session == null) return false;
        session.speaker = !session.speaker;
        return true;
    }

    void receive(VoiceProtocol.Frame frame) {
        var session = active;
        if (session != null && session.id.equals(frame.call())) session.enqueue(frame.pcm());
    }

    private static boolean supports(Mixer mixer, Class<? extends DataLine> type) {
        for (int rate : DEVICE_RATES) {
            for (int channels = 1; channels <= 2; channels++) {
                if (mixer.isLineSupported(new DataLine.Info(type, format(rate, channels)))) return true;
            }
        }
        return false;
    }

    private static AudioFormat format(int rate, int channels) {
        return new AudioFormat(rate, 16, channels, true, false);
    }

    private static int frameBytes(AudioFormat format) {
        return ((int) format.getSampleRate() * VoiceProtocol.FRAME_MILLIS / 1000) * format.getFrameSize();
    }

    private static <T extends DataLine> T open(String id, Class<T> type) throws LineUnavailableException {
        Mixer mixer = null;
        if (!id.isEmpty()) {
            for (Mixer.Info info : AudioSystem.getMixerInfo()) {
                if (id.equals(info.toString())) {
                    mixer = AudioSystem.getMixer(info);
                    break;
                }
            }
            if (mixer == null) throw new LineUnavailableException("The selected audio device is unavailable");
        }
        for (int rate : DEVICE_RATES) {
            for (int channels = 1; channels <= 2; channels++) {
                var format = format(rate, channels);
                var info = new DataLine.Info(type, format);
                T line = null;
                try {
                    line = type.cast(mixer == null ? AudioSystem.getLine(info) : mixer.getLine(info));
                    int size = frameBytes(format) * BUFFER_FRAMES;
                    if (line instanceof TargetDataLine target) target.open(format, size);
                    else ((SourceDataLine) line).open(format, size);
                    line.start();
                    return line;
                } catch (IllegalArgumentException | LineUnavailableException unavailable) {
                    if (line != null) line.close();
                } catch (RuntimeException error) {
                    if (line != null) line.close();
                    throw error;
                }
            }
        }
        throw new LineUnavailableException("No compatible PCM format");
    }

    private record QueuedAudio(byte[] pcm, long arrival) {}

    private record PlaybackOutput(String device, int volume) {}

    private static final class Session {
        final UUID id;
        final Consumer<VoiceProtocol.Frame> sender;
        final Runnable changed;
        final long started = System.nanoTime();
        final Thread capture;
        final Thread playback;
        final ArrayBlockingQueue<QueuedAudio> queue = new ArrayBlockingQueue<>(PLAYBACK_QUEUE);
        volatile Devices devices;
        volatile boolean closed;
        volatile boolean muted;
        volatile boolean speaker;
        volatile boolean micError;
        volatile boolean outputError;

        Session(UUID id, Consumer<VoiceProtocol.Frame> sender, Runnable changed, Devices devices) {
            this.id = id;
            this.sender = sender;
            this.changed = changed;
            this.devices = devices;
            capture = new Thread(this::capture, "Slate Messenger microphone");
            playback = new Thread(this::play, "Slate Messenger playback");
            capture.setDaemon(true);
            playback.setDaemon(true);
        }

        synchronized void stop() {
            closed = true;
            capture.interrupt();
            playback.interrupt();
            queue.clear();
        }

        synchronized void toggleMute() {
            muted = !muted;
            if (!muted) micError = false;
        }

        synchronized void send(byte[] pcm, String microphone) {
            if (!closed && !muted && microphone.equals(devices.microphone)) {
                sender.accept(new VoiceProtocol.Frame(id, pcm));
            }
        }

        void enqueue(byte[] pcm) {
            if (closed) return;
            var frame = new QueuedAudio(pcm, System.nanoTime());
            if (!queue.offer(frame)) {
                queue.poll();
                queue.offer(frame);
            }
        }

        private void capture() {
            while (!closed && !Thread.currentThread().isInterrupted()) {
                if (muted) {
                    if (!waitBriefly()) return;
                    continue;
                }
                String microphone = devices.microphone;
                try (var line = open(microphone, TargetDataLine.class)) {
                    var format = line.getFormat();
                    var input = new byte[frameBytes(format)];
                    while (!closed && !muted && microphone.equals(devices.microphone) && line.isOpen()) {
                        if (line.available() < input.length) {
                            if (!waitBriefly()) return;
                        } else if (line.read(input, 0, input.length) == input.length) {
                            send(VoicePcm.toWire(input, format.getChannels()), microphone);
                        }
                    }
                    if (!line.isOpen() && !muted && !closed) inputFailed(microphone);
                } catch (LineUnavailableException | RuntimeException error) {
                    LOG.debug("Slate Messenger microphone unavailable", error);
                    inputFailed(microphone);
                }
            }
        }

        private synchronized void inputFailed(String microphone) {
            if (!closed && !muted && microphone.equals(devices.microphone)) {
                muted = true;
                micError = true;
                changed.run();
            }
        }

        private PlaybackOutput output() {
            var selected = devices;
            boolean loud = speaker;
            String id = loud && !selected.speaker.isEmpty() ? selected.speaker : selected.output;
            return new PlaybackOutput(id, loud ? 100 : 65);
        }

        private void play() {
            while (!closed && !Thread.currentThread().isInterrupted()) {
                var output = output();
                try (var line = open(output.device, SourceDataLine.class)) {
                    updateOutputError(false);
                    var format = line.getFormat();
                    var pcm = new byte[frameBytes(format)];
                    while (!closed && output.device.equals(output().device) && line.isOpen()) {
                        var frame = queue.poll(20, TimeUnit.MILLISECONDS);
                        if (frame == null || System.nanoTime() - frame.arrival > MAX_PLAYOUT_AGE) continue;
                        var current = output();
                        if (!output.device.equals(current.device)) break;
                        if (line.available() < pcm.length) continue;
                        VoicePcm.toOutput(frame.pcm, pcm, format.getChannels(), current.volume);
                        line.write(pcm, 0, pcm.length);
                    }
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (LineUnavailableException | RuntimeException error) {
                    LOG.debug("Slate Messenger playback device unavailable", error);
                    updateOutputError(true);
                    while (!closed && output.equals(output())) {
                        queue.clear();
                        if (!waitBriefly()) return;
                    }
                }
            }
        }

        private void updateOutputError(boolean failed) {
            if (!closed && outputError != failed) {
                outputError = failed;
                changed.run();
            }
        }

        private static boolean waitBriefly() {
            try {
                Thread.sleep(5);
                return true;
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
    }
}
