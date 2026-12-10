package net.bobofraggins.mobfarmingsupplies.mixin;

import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorEvents;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Ender Inhibitor for Infernal Mobs' teleporting modifiers, Ender (blinks away when hurt) and
 * Ninja (blinks to its attacker): both go through {@code AbstractTeleporter.tryTeleportTo}. It
 * fires NeoForge's plain teleport event rather than the Enderman one the inhibitor cancels, so it
 * needs stopping here. Does nothing without Infernal Mobs (AtomicStryker's).
 */
@Pseudo
@Mixin(targets = "atomicstryker.infernalmobs.common.AbstractTeleporter", remap = false)
public abstract class InfernalTeleporterMixin {

    @Inject(method = "tryTeleportTo", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void mobfarmingsupplies$inhibitTeleport(LivingEntity mob, double x, double y, double z,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (EnderInhibitorEvents.inhibitorNearby(mob)) cir.setReturnValue(false);
    }
}
