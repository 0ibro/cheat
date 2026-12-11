package com.nightclient.mixin;

import com.nightclient.NightClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void nightclient$enableEspGlow(CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (NightClient.ESP_ENABLED
                && self instanceof LivingEntity
                && self != MinecraftClient.getInstance().player) {
            cir.setReturnValue(true);
        }
    }
}
