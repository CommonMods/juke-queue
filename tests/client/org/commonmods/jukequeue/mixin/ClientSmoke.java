package org.commonmods.jukequeue.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class ClientSmoke {
    @Inject(method = "init", at = @At("TAIL"))
    private void reachedMenu(CallbackInfo ci) {
        System.out.println("COMMONMODS_CLIENT_READY");
        Minecraft.getInstance().stop();
    }
}
