package com.hollowpower.mixin;

import com.hollowpower.client.PoseClient;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ability cholar somoy player model er dui hat custom pose e rakhe. */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void hollowpower$pose(LivingEntity entity, float limbAngle, float limbDistance, float animationProgress,
                                  float headYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof PlayerEntity) {
            BipedEntityModel<?> self = (BipedEntityModel<?>) (Object) this;
            PoseClient.apply(entity, self.rightArm, self.leftArm);
        }
    }
}
