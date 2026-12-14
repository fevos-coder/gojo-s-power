package com.hollowpower.mixin;

import com.hollowpower.client.CinematicCamera;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cinematic cholar somoy mouse diye ghurano lock, jate character er mukh nijer jayga e thake. */
@Mixin(Entity.class)
public abstract class EntityLookMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void hollowpower$lockLook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (CinematicCamera.isActive() && (Object) this instanceof ClientPlayerEntity) {
            ci.cancel();
        }
    }
}
