package com.hollowpower.mixin;

import com.hollowpower.client.CinematicCamera;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cinematic cholar somoy WASD / jump / sneak lock, jate character hover kore thake. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void hollowpower$lock(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        if (CinematicCamera.isActive()) {
            this.movementForward = 0;
            this.movementSideways = 0;
            this.jumping = false;
            this.sneaking = false;
        }
    }
}
