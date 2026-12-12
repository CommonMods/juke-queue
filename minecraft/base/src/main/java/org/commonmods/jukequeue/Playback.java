package org.commonmods.jukequeue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** One game session. Minecraft owns its music streams, the local player owns its PCM line. */
public final class Playback {
    static final Playback INSTANCE = new Playback();
    private List<ResourceLocation> events = List.of();
    private List<Path> files = List.of();
    private SimpleSoundInstance music;
    private AudioPlayer local;
    private int generation;
    private int index;
    private boolean useFiles;
    private boolean loading;
    private AudioPlayer.State state = AudioPlayer.State.STOPPED;

    private Playback() {}

    void refresh(Minecraft client) {
        if (loading || busy()) return;
        if (useFiles) {
            loadFiles(client);
        } else {
            events = client.getSoundManager().getAvailableSounds().stream()
                    .filter(id -> id.getNamespace().equals("minecraft") && id.getPath().startsWith("music."))
                    .sorted().toList();
            if (index >= events.size()) index = 0;
        }
    }

    private void loadFiles(Minecraft client) {
        Path dir = client.gameDirectory.toPath().resolve("music");
        loading = true;
        CompletableFuture.supplyAsync(() -> {
            if (Files.notExists(dir, LinkOption.NOFOLLOW_LINKS)) return List.<Path>of();
            if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalArgumentException("Not a local music folder");
            }
            try (var paths = Files.list(dir)) {
                return paths.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                        .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)
                                .matches(".+\\.(wav|aif|aiff|au)"))
                        .limit(10_000).sorted().toList();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }).whenCompleteAsync((tracks, error) -> {
            loading = false;
            if (error == null) {
                files = tracks;
                if (index >= count()) index = 0;
            } else {
                files = List.of();
                state = AudioPlayer.State.FAILED;
                System.getLogger("Juke Queue").log(System.Logger.Level.WARNING, "Could not list music", error);
            }
        }, client);
    }

    void changeSource(Minecraft client) {
        if (loading) return;
        stop(client);
        index = 0;
        useFiles = !useFiles;
        refresh(client);
    }

    boolean fromFiles() { return useFiles; }
    boolean loading() { return loading; }
    int count() { return useFiles ? files.size() : events.size(); }
    int index() { return index; }
    AudioPlayer.State state() { return state; }

    boolean busy() {
        return state == AudioPlayer.State.PLAYING || state == AudioPlayer.State.PAUSED;
    }

    String trackName() {
        if (count() == 0) return "";
        if (useFiles) return files.get(index).getFileName().toString();
        String name = events.get(index).getPath().substring("music.".length()).replace('.', ' ').replace('_', ' ');
        if (name.isBlank()) return events.get(index).toString();
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    void step(Minecraft client, int by) {
        if (loading || count() == 0) return;
        boolean playing = busy();
        stop(client);
        index = Math.floorMod(index + by, count());
        if (playing) play(client);
    }

    void toggle(Minecraft client) {
        if (loading || count() == 0) return;
        if (local != null && state == AudioPlayer.State.PAUSED) local.resume();
        else if (local != null && state == AudioPlayer.State.PLAYING) local.pause();
        else play(client);
    }

    private void play(Minecraft client) {
        stop(client);
        client.getMusicManager().stopPlaying();
        state = AudioPlayer.State.PLAYING;
        if (useFiles) {
            int id = generation;
            local = new AudioPlayer(files, status -> client.execute(() -> {
                if (id != generation) return;
                index = status.track();
                state = status.state();
                if (!busy()) {
                    local.close();
                    local = null;
                }
            }));
            local.setVolume(gain(client));
            local.play(index);
        } else {
            SoundEvent event = SoundEvent.createVariableRangeEvent(events.get(index));
            music = SimpleSoundInstance.forMusic(event);
            client.getSoundManager().play(music);
        }
    }

    void stop(Minecraft client) {
        generation++;
        if (music != null) client.getSoundManager().stop(music);
        if (local != null) local.close();
        music = null;
        local = null;
        state = AudioPlayer.State.STOPPED;
    }

    private static float gain(Minecraft client) {
        return client.options.getSoundSourceVolume(SoundSource.MUSIC)
                * client.options.getSoundSourceVolume(SoundSource.MASTER);
    }

    public static boolean controlsMusic() {
        Playback player = INSTANCE;
        if (!player.busy()) return false;
        Minecraft client = Minecraft.getInstance();
        if (player.local != null) player.local.setVolume(gain(client));
        if (player.music != null && !client.getSoundManager().isActive(player.music)) player.stop(client);
        return player.busy();
    }
}
