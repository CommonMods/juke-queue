package org.commonmods.jukequeue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.commonmods.jukequeue.AudioPlayer.State.*;

class AudioPlayerTest {
    @TempDir Path dir;
    private final BlockingQueue<AudioPlayer.Status> events = new LinkedBlockingQueue<>();

    private Path wav(String name, byte[] samples) throws IOException {
        Path path = dir.resolve(name);
        var format = new AudioFormat(44100, 16, 1, true, false);
        try (var data = new AudioInputStream(new ByteArrayInputStream(samples), format, samples.length / 2)) {
            AudioSystem.write(data, AudioFileFormat.Type.WAVE, path.toFile());
        }
        return path;
    }

    private void expect(int track, AudioPlayer.State state) throws InterruptedException {
        assertEquals(new AudioPlayer.Status(track, state), events.poll(5, TimeUnit.SECONDS));
    }

    @Test
    void playsDecodedPcmInOrderAndReleasesTheDevice() throws Exception {
        var tracks = List.of(wav("first.wav", new byte[]{1, 2}), wav("second.wav", new byte[]{3, 4}));
        var sink = new MemoryOutput();
        try (var player = new AudioPlayer(tracks, format -> sink, events::add)) {
            player.play(0);
            expect(0, PLAYING);
            expect(1, PLAYING);
            expect(0, STOPPED);
            assertArrayEquals(new byte[]{1, 2, 3, 4}, sink.bytes.toByteArray());
            assertEquals(2, sink.closes);
            assertEquals(2, sink.drains);
        }
    }

    @Test
    void scalesSignedSamplesBeforeWritingToTheDevice() throws Exception {
        var sink = new MemoryOutput();
        var samples = wav("level.wav", new byte[]{0, 100, 0, -100});
        try (var player = new AudioPlayer(List.of(samples), format -> sink, events::add)) {
            player.setVolume(0.5f);
            player.play(0);
            expect(0, PLAYING);
            expect(0, STOPPED);
            assertArrayEquals(new byte[]{0, 50, 0, -50}, sink.bytes.toByteArray());
            assertThrows(IllegalArgumentException.class, () -> player.setVolume(Float.NaN));
        }
    }

    @Test
    void pausesWithoutClosingAndSkipsWithoutDraining() throws Exception {
        var tracks = List.of(wav("first.wav", new byte[8192]), wav("second.wav", new byte[]{8, 9}));
        var sink = new MemoryOutput();
        AtomicInteger opens = new AtomicInteger();
        try (var player = new AudioPlayer(tracks, format -> {
            if (opens.getAndIncrement() == 0) sink.gate = new CountDownLatch(1);
            return sink;
        }, events::add)) {
            player.play(0);
            expect(0, PLAYING);
            player.pause();
            sink.gate.countDown();
            expect(0, PAUSED);
            assertEquals(0, sink.closes);
            player.next();
            expect(1, PLAYING);
            expect(0, STOPPED);
            assertEquals(1, sink.drains);
            assertEquals(2, sink.closes);
        }
    }

    @Test
    void resumesFromThePausedFrameAndStopsImmediately() throws Exception {
        var sink = new MemoryOutput();
        sink.gate = new CountDownLatch(1);
        try (var player = new AudioPlayer(List.of(wav("one.wav", new byte[8192])), format -> sink, events::add)) {
            player.play(0);
            expect(0, PLAYING);
            player.pause();
            sink.gate.countDown();
            expect(0, PAUSED);
            sink.gate = new CountDownLatch(1);
            player.resume();
            expect(0, PLAYING);
            player.stop();
            sink.gate.countDown();
            expect(0, STOPPED);
            assertEquals(2, sink.starts);
            assertEquals(1, sink.closes);
            assertEquals(0, sink.drains);
        }
    }

    @Test
    void aMissingTrackCanBeSkipped() throws Exception {
        var tracks = List.of(dir.resolve("missing.wav"), wav("good.wav", new byte[]{7, 7}));
        var sink = new MemoryOutput();
        try (var player = new AudioPlayer(tracks, format -> sink, events::add)) {
            player.play(0);
            expect(0, FAILED);
            player.next();
            expect(1, PLAYING);
            expect(0, STOPPED);
            assertArrayEquals(new byte[]{7, 7}, sink.bytes.toByteArray());
        }
    }

    private static final class MemoryOutput implements PcmOutput {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CountDownLatch gate = new CountDownLatch(0);
        int starts;
        int closes;
        int drains;

        public void start() { starts++; }
        public void pause() {}
        public void drain() { drains++; }
        public void close() { closes++; }
        public void write(byte[] buffer, int size) {
            try {
                if (!gate.await(5, TimeUnit.SECONDS)) throw new AssertionError("Playback gate timed out");
                bytes.write(buffer, 0, size);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
    }
}
