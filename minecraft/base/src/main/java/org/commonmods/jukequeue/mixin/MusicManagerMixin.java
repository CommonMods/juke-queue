package org.commonmods.jukequeue.mixin;

import net.minecraft.client.sounds.MusicManager;
import org.commonmods.jukequeue.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
abstract class MusicManagerMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void jukeQueue$deferBackgroundMusic(CallbackInfo callback) {
        if (Playback.controlsMusic()) callback.cancel();
    }
}
