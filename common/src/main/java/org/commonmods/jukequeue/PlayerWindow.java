package org.commonmods.jukequeue;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;

public final class PlayerWindow {
    private static final ResourceBundle LABELS = ResourceBundle.getBundle("Player");
    private final JFrame frame = new JFrame("Juke Queue");
    private final JLabel status = new JLabel(text("empty"));
    private final JList<String> queue = new JList<>();
    private final JButton open = new JButton(text("open"));
    private final JButton play = new JButton(text("play"));
    private final JButton stop = new JButton(text("stop"));
    private final JButton next = new JButton(text("next"));
    private AudioPlayer player;
    private AudioPlayer.State state = AudioPlayer.State.STOPPED;
    private int generation;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            var window = new PlayerWindow();
            window.frame.setVisible(true);
            if (args.length > 0) window.load(Arrays.stream(args).map(Path::of).toList());
        });
    }

    private static String text(String key) {
        return LABELS.getString("juke_queue." + key);
    }

    private PlayerWindow() {
        var panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        var header = new JPanel(new BorderLayout(12, 0));
        header.add(open, BorderLayout.LINE_START);
        header.add(status, BorderLayout.CENTER);
        panel.add(header, BorderLayout.PAGE_START);
        queue.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queue.setFixedCellHeight(26);
        queue.getAccessibleContext().setAccessibleName(text("queue"));
        panel.add(new JScrollPane(queue), BorderLayout.CENTER);
        var controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        controls.add(play);
        controls.add(stop);
        controls.add(next);
        panel.add(controls, BorderLayout.PAGE_END);
        frame.setContentPane(panel);
        var icon = PlayerWindow.class.getResource("/assets/juke_queue/icon.png");
        if (icon != null) frame.setIconImage(new ImageIcon(icon).getImage());
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) {
                generation++;
                if (player != null) player.close();
            }
        });
        frame.setMinimumSize(new Dimension(440, 230));
        frame.setSize(530, 345);
        frame.setLocationByPlatform(true);
        play.setEnabled(false);
        next.setEnabled(false);
        stop.setEnabled(false);
        open.addActionListener(event -> choose());
        play.addActionListener(event -> {
            switch (state) {
                case PLAYING -> player.pause();
                case PAUSED -> player.resume();
                default -> player.play(Math.max(0, queue.getSelectedIndex()));
            }
        });
        stop.addActionListener(event -> player.stop());
        next.addActionListener(event -> player.next());
    }

    private void choose() {
        var picker = new JFileChooser();
        picker.setMultiSelectionEnabled(true);
        picker.setFileFilter(new FileNameExtensionFilter("WAV, AIFF, AU, M3U, M3U8",
                "wav", "aif", "aiff", "au", "m3u", "m3u8"));
        if (picker.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            load(Arrays.stream(picker.getSelectedFiles()).map(File::toPath).toList());
        }
    }

    private void load(List<Path> files) {
        open.setEnabled(false);
        new SwingWorker<List<Path>, Void>() {
            @Override protected List<Path> doInBackground() throws IOException {
                return Playlist.read(files);
            }

            @Override protected void done() {
                if (!frame.isDisplayable()) return;
                open.setEnabled(true);
                try {
                    List<Path> tracks = get();
                    if (tracks.isEmpty()) {
                        status.setText(text("invalid"));
                        return;
                    }
                    int id = ++generation;
                    if (player != null) player.close();
                    queue.setListData(tracks.stream().map(p -> p.getFileName().toString()).toArray(String[]::new));
                    player = new AudioPlayer(tracks, change -> SwingUtilities.invokeLater(() -> {
                        if (id == generation) update(change);
                    }));
                    play.setEnabled(true);
                    update(new AudioPlayer.Status(0, AudioPlayer.State.STOPPED));
                } catch (ExecutionException error) {
                    status.setText(text("invalid"));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void update(AudioPlayer.Status change) {
        state = change.state();
        boolean playing = state == AudioPlayer.State.PLAYING;
        boolean paused = state == AudioPlayer.State.PAUSED;
        queue.setEnabled(!playing && !paused);
        queue.setSelectedIndex(change.track());
        queue.ensureIndexIsVisible(change.track());
        stop.setEnabled(playing || paused);
        next.setEnabled(state != AudioPlayer.State.STOPPED && change.track() + 1 < queue.getModel().getSize());
        play.setText(text(playing ? "pause" : paused ? "resume" : "play"));
        status.setText(state == AudioPlayer.State.FAILED ? text("failed")
                : text(playing ? "playing" : paused ? "paused" : "queue")
                + " · " + (change.track() + 1) + " / " + queue.getModel().getSize());
    }
}
