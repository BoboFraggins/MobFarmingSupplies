package net.bobofraggins.mobfarmingsupplies.mixin;

import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorEvents;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Ender Inhibitor for Mutant Monsters' Mutant Enderman. It isn't a vanilla {@code EnderMan} and
 * moves itself without firing NeoForge's teleport event, so the inhibitor's usual hooks miss it.
 *
 * <p>Every teleport it makes (random, toward its target, when hurt, after a hit) goes through
 * {@code teleportToPosition}; refusing that keeps it in place. {@code updateBlockFrenzy} is where it
 * tears blocks out of the world to throw, the counterpart of a vanilla Enderman picking one up.
 *
 * <p>Mutant Monsters 26.x moved its classes under {@code fuzs.mutantmonsters.common}; both names are
 * listed so the same mixin works on every version. Handlers take no arguments and methods are matched
 * by name, because the argument types differ between versions (and are intermediary names in a 1.21.1
 * Fabric jar). Does nothing without Mutant Monsters.
 */
@Pseudo
@Mixin(targets = {
        "fuzs.mutantmonsters.world.entity.mutant.MutantEnderman",
        "fuzs.mutantmonsters.common.world.entity.mutant.MutantEnderman"
}, remap = false)
public abstract class MutantEndermanMixin {

    @Inject(method = "teleportToPosition", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void mobfarmingsupplies$inhibitTeleport(CallbackInfoReturnable<Boolean> cir) {
        if (EnderInhibitorEvents.inhibitorNearby((Entity) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "updateBlockFrenzy", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void mobfarmingsupplies$inhibitBlockGrab(CallbackInfo ci) {
        if (EnderInhibitorEvents.inhibitorNearby((Entity) (Object) this)) ci.cancel();
    }
}
