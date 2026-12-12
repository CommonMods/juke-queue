package org.commonmods.jukequeue.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.SoundOptionsScreen;
import net.minecraft.network.chat.Component;
import org.commonmods.jukequeue.JukeScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundOptionsScreen.class)
abstract class SoundOptionsMixin extends Screen {
    protected SoundOptionsMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void jukeQueue$button(CallbackInfo callback) {
        Component title = Component.literal("Juke Queue");
        addRenderableWidget(Button.builder(Component.literal("♪"), b -> minecraft.setScreen(new JukeScreen(this)))
                .bounds(6, 6, 20, 20).tooltip(Tooltip.create(title))
                .createNarration(narration -> title.copy()).build());
    }
}
