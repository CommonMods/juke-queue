package org.commonmods.jukequeue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PlaylistTest {
    @TempDir Path dir;

    @Test
    void supportsUtf8RelativeNamesCommentsAndRepeats() throws IOException {
        Path playlist = dir.resolve("weekend.m3u8");
        Path song = dir.resolve("夜の海.WAV");
        Files.writeString(playlist, "\uFEFF#EXTM3U\n#EXTINF:10,Track\n夜の海.WAV\n\n./夜の海.WAV\n");
        Path ending = dir.resolve("ending.aiff");
        assertEquals(List.of(song, song, ending), Playlist.read(List.of(playlist, ending)));
    }

    @Test
    void rejectsNetworkUrlsNestedPlaylistsAndUnrecognizedTracks() throws IOException {
        Path list = dir.resolve("test.m3u");
        for (String track : List.of("https://example.org/track.wav", "\\\\host\\share\\track.wav",
                "file:///tmp/song.wav", "parent.m3u8", "movie.mp4")) {
            Files.writeString(list, track);
            assertThrows(IOException.class, () -> Playlist.read(List.of(list)), track);
        }
    }
}
