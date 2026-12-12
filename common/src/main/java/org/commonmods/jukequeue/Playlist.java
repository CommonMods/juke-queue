package org.commonmods.jukequeue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Playlist {
    private static final int MAX_TRACKS = 10_000;
    private static final long MAX_PLAYLIST_BYTES = 2 * 1024 * 1024;

    private Playlist() {}

    public static List<Path> read(List<Path> inputs) throws IOException {
        List<Path> tracks = new ArrayList<>();
        for (Path input : inputs) {
            Path file = input.toAbsolutePath().normalize();
            requireLocal(file.toString());
            String extension = extension(file);
            if (!extension.equals("m3u") && !extension.equals("m3u8")) {
                add(tracks, file);
                continue;
            }
            if (!Files.isRegularFile(file) || Files.size(file) > MAX_PLAYLIST_BYTES) {
                throw new IOException("Invalid playlist: " + file);
            }
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.replace("\uFEFF", "").strip();
                    if (line.isBlank() || line.startsWith("#")) continue;
                    requireLocal(line);
                    add(tracks, file.getParent().resolve(line).normalize());
                }
            } catch (InvalidPathException invalid) {
                throw new IOException("Invalid track path", invalid);
            }
        }
        return List.copyOf(tracks);
    }

    private static void requireLocal(String name) throws IOException {
        if (name.startsWith("\\\\") || name.startsWith("//") || name.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")
                && !name.matches("^[A-Za-z]:[/\\\\].*")) {
            throw new IOException("Only local songs are supported");
        }
    }

    private static String extension(Path path) {
        if (path.getFileName() == null) return "";
        String name = path.getFileName().toString();
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private static void add(List<Path> tracks, Path file) throws IOException {
        requireLocal(file.toString());
        if (tracks.size() >= MAX_TRACKS) throw new IOException("Too many tracks");
        switch (extension(file)) {
            case "wav", "aif", "aiff", "au" -> tracks.add(file);
            default -> throw new IOException("Unsupported track: " + file.getFileName());
        }
    }
}
