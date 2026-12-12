package org.commonmods.jukequeue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** The worker owns the stream, playback cursor and output device. */
public final class AudioPlayer implements AutoCloseable {
    public enum State { PLAYING, PAUSED, STOPPED, FAILED }
    public record Status(int track, State state) {}
    private enum Action { PLAY, PAUSE, RESUME, NEXT, STOP, CLOSE }
    private record Command(Action action, int index) {}

    private final List<Path> tracks;
    private final PcmOutput.Factory outputs;
    private final Consumer<Status> listener;
    private final BlockingQueue<Command> commands = new LinkedBlockingQueue<>();
    private final Thread worker;
    private final byte[] buffer = new byte[4096];
    private volatile float volume = 1.0f;
    private State state = State.STOPPED;
    private int current;
    private AudioInputStream stream;
    private PcmOutput output;

    public AudioPlayer(List<Path> tracks, Consumer<Status> listener) {
        this(tracks, PcmOutput::speakers, listener);
    }

    AudioPlayer(List<Path> tracks, PcmOutput.Factory outputs, Consumer<Status> listener) {
        this.tracks = List.copyOf(tracks);
        this.outputs = outputs;
        this.listener = listener;
        worker = new Thread(this::run, "Juke Queue playback");
        worker.setDaemon(true);
        worker.start();
    }

    public void play(int index) {
        if (index < 0 || index >= tracks.size()) throw new IndexOutOfBoundsException(index);
        commands.add(new Command(Action.PLAY, index));
    }

    public void pause() { submit(Action.PAUSE); }
    public void resume() { submit(Action.RESUME); }
    public void next() { submit(Action.NEXT); }
    public void stop() { submit(Action.STOP); }

    public void setVolume(float gain) {
        if (!(gain >= 0.0f && gain <= 1.0f)) throw new IllegalArgumentException("Invalid volume");
        volume = gain;
    }

    private void submit(Action action) {
        commands.add(new Command(action, 0));
    }

    @Override
    public void close() {
        submit(Action.CLOSE);
    }

    private void run() {
        try {
            while (true) {
                Command command = state == State.PLAYING ? commands.poll() : commands.take();
                if (command == null) {
                    pump();
                    continue;
                }
                switch (command.action()) {
                    case CLOSE -> { return; }
                    case PLAY -> open(command.index());
                    case PAUSE -> {
                        if (state == State.PLAYING) {
                            output.pause();
                            report(State.PAUSED);
                        }
                    }
                    case RESUME -> {
                        if (state == State.PAUSED) {
                            output.start();
                            report(State.PLAYING);
                        }
                    }
                    case NEXT -> advance();
                    case STOP -> {
                        release();
                        report(State.STOPPED);
                    }
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            release();
        }
    }

    private void advance() {
        if (current + 1 < tracks.size()) open(current + 1);
        else {
            release();
            current = 0;
            report(State.STOPPED);
        }
    }

    private void open(int index) {
        release();
        current = index;
        try {
            Path file = tracks.get(index);
            if (!Files.isRegularFile(file)) throw new IOException("Track not found");
            stream = AudioSystem.getAudioInputStream(file.toFile());
            AudioFormat source = stream.getFormat();
            if (source.getChannels() < 1 || source.getChannels() > 2 ||
                    !(source.getSampleRate() >= 8000 && source.getSampleRate() <= 192000)) {
                throw new UnsupportedAudioFileException("Expected mono or stereo PCM");
            }
            AudioFormat target = new AudioFormat(source.getSampleRate(), 16, source.getChannels(), true, false);
            if (!source.matches(target)) stream = AudioSystem.getAudioInputStream(target, stream);
            output = outputs.open(target);
            output.start();
            report(State.PLAYING);
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException e) {
            failed(e);
        }
    }

    private void pump() {
        try {
            int read = stream.read(buffer);
            if (read < 0) {
                output.drain();
                advance();
            } else if (read > 0) {
                scalePcm(buffer, read, volume);
                output.write(buffer, read);
            }
        } catch (IOException | IllegalStateException e) {
            failed(e);
        }
    }

    // The decoder always produces little-endian signed 16-bit frames.
    private static void scalePcm(byte[] pcm, int length, float gain) {
        if (gain == 1.0f) return;
        for (int i = 0; i < length; i += 2) {
            int sample = (pcm[i + 1] << 8) | (pcm[i] & 255);
            int scaled = Math.round(sample * gain);
            pcm[i] = (byte) scaled;
            pcm[i + 1] = (byte) (scaled >> 8);
        }
    }

    private void failed(Exception cause) {
        release();
        System.getLogger("Juke Queue").log(System.Logger.Level.WARNING, "Playback failed", cause);
        report(State.FAILED);
    }

    private void report(State next) {
        state = next;
        listener.accept(new Status(current, next));
    }

    private void release() {
        if (output != null) {
            output.close();
            output = null;
        }
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException e) {
                System.getLogger("Juke Queue").log(System.Logger.Level.WARNING, "Failed to close track", e);
            }
            stream = null;
        }
    }
}
