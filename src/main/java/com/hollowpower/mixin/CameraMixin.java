package com.hollowpower.mixin;

import com.hollowpower.client.CinematicCamera;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("RETURN"))
    private void hollowpower$cinematic(BlockView area, Entity focusedEntity, boolean tp, boolean inverseView,
                                       float tickDelta, CallbackInfo ci) {
        if (!CinematicCamera.isReady()) return;
        CinematicCamera.Frame f = CinematicCamera.frame(tickDelta);
        this.setPos(f.x(), f.y(), f.z());
        this.setRotation(f.yaw(), f.pitch());
        this.thirdPerson = true;      // jate nijer character ta dekha jay
    }
}
