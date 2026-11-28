package com.kingmc.addon.mixin;

import com.kingmc.addon.modules.AntiF3F4;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public abstract class MixinKeyboard {

    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (AntiF3F4.blockHotkeyActive()) {
            // F3 = 292, F4 = 293
            if (key == 293 && (modifiers & 1) == 0) {
                // F4 pressed while F3 would be held — block render distance change
                ci.cancel();
            }
        }
    }
}
