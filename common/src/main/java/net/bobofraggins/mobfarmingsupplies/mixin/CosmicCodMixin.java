package net.bobofraggins.mobfarmingsupplies.mixin;

import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorEvents;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Ender Inhibitor for Alex's Mobs' Cosmic Cod, which blinks about like an Enderman. On
 * NeoForge it fires the Enderman teleport event the inhibitor already cancels; on Fabric there's
 * no such event, so this stops it at the source on both. The method is named with its descriptor:
 * there's a {@code teleport()} too, and the arguments are plain doubles in every version and
 * loader, so nothing needs remapping. Does nothing without Alex's Mobs (any of its forks).
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityCosmicCod", remap = false)
public abstract class CosmicCodMixin {

    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void mobfarmingsupplies$inhibitTeleport(CallbackInfoReturnable<Boolean> cir) {
        if (EnderInhibitorEvents.inhibitorNearby((Entity) (Object) this)) cir.setReturnValue(false);
    }
}
