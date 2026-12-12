package org.commonmods.jukequeue;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** All methods run on the playback thread. */
interface PcmOutput extends AutoCloseable {
    interface Factory {
        PcmOutput open(AudioFormat format) throws LineUnavailableException;
    }

    void start();
    void pause();
    void write(byte[] buffer, int length);
    void drain();
    @Override void close();

    static PcmOutput speakers(AudioFormat format) throws LineUnavailableException {
        SourceDataLine line = AudioSystem.getSourceDataLine(format);
        line.open(format, 2048 * format.getFrameSize());
        return new PcmOutput() {
            public void start() { line.start(); }
            public void pause() { line.stop(); }
            public void write(byte[] buffer, int length) { line.write(buffer, 0, length); }
            public void drain() { line.drain(); }
            public void close() {
                line.stop();
                line.flush();
                line.close();
            }
        };
    }
}
