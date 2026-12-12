package org.commonmods.jukequeue;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class JukeScreen extends Screen {
    private final Screen parent;
    private final Playback playback = Playback.INSTANCE;
    private Button source;
    private Button previous;
    private Button next;
    private Button play;
    private Button stop;
    private StringWidget track;
    private StringWidget status;
    private AudioPlayer.State lastState;
    private int lastIndex;
    private boolean lastLoading;

    public JukeScreen(Screen parent) {
        super(Component.literal("Juke Queue"));
        this.parent = parent;
    }

    private static Component text(String key) {
        return Component.translatable("juke_queue." + key);
    }

    @Override
    protected void init() {
        playback.refresh(minecraft);
        int center = width / 2;
        int top = height / 2 - 86;
        addRenderableWidget(new StringWidget(center - 150, top, 300, 12, title, font));
        source = button(center - 110, top + 20, 220, Component.empty(), b -> {
            playback.changeSource(minecraft);
            sync();
        });
        track = addRenderableWidget(new StringWidget(center - 144, top + 53, 288, 12, Component.empty(), font));
        status = addRenderableWidget(new StringWidget(center - 144, top + 69, 288, 12, Component.empty(), font));
        previous = button(center - 144, top + 91, 30, Component.literal("<"), b -> {
            playback.step(minecraft, -1);
            sync();
        });
        previous.setTooltip(Tooltip.create(text("previous")));
        play = button(center - 110, top + 91, 108, text("play"), b -> {
            playback.toggle(minecraft);
            sync();
        });
        stop = button(center + 2, top + 91, 108, text("stop"), b -> {
            playback.stop(minecraft);
            sync();
        });
        next = button(center + 114, top + 91, 30, Component.literal(">"), b -> {
            playback.step(minecraft, 1);
            sync();
        });
        next.setTooltip(Tooltip.create(text("next")));
        button(center - 100, top + 142, 200, CommonComponents.GUI_DONE, b -> onClose());
        sync();
    }

    private Button button(int x, int y, int w, Component label, Button.OnPress action) {
        return addRenderableWidget(Button.builder(label, action).bounds(x, y, w, 20).build());
    }

    @Override
    public void tick() {
        super.tick();
        if (lastState != playback.state() || lastIndex != playback.index() || lastLoading != playback.loading()) sync();
    }

    private void sync() {
        lastState = playback.state();
        lastIndex = playback.index();
        lastLoading = playback.loading();
        source.setMessage(text(playback.fromFiles() ? "local" : "vanilla"));
        source.active = !lastLoading;
        previous.active = next.active = !lastLoading && playback.count() > 1;
        play.active = !lastLoading && playback.count() > 0 && (playback.fromFiles() || !playback.busy());
        stop.active = playback.busy();
        play.setMessage(text(switch (lastState) {
            case PAUSED -> "resume";
            case PLAYING -> playback.fromFiles() ? "pause" : "playing";
            default -> "play";
        }));
        track.setMessage(lastLoading ? Component.literal("…")
                : playback.count() == 0 ? text(playback.fromFiles() ? "folder_hint" : "empty")
                : Component.literal(playback.trackName()));
        status.setMessage(lastState == AudioPlayer.State.FAILED ? text("failed")
                : playback.count() == 0 || lastLoading ? Component.empty()
                : Component.literal((lastIndex + 1) + " / " + playback.count()));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
