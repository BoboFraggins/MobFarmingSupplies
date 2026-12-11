package net.bobofraggins.mobfarmingsupplies.mixin;

import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorEvents;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Ender Inhibitor for the Endersoul Clones a Mutant Enderman makes: they teleport to their target
 * through {@code teleportToEntity}. See {@link MutantEndermanMixin} for why both class names are
 * listed and the handler takes no arguments. Does nothing without Mutant Monsters.
 */
@Pseudo
@Mixin(targets = {
        "fuzs.mutantmonsters.world.entity.EndersoulClone",
        "fuzs.mutantmonsters.common.world.entity.EndersoulClone"
}, remap = false)
public abstract class EndersoulCloneMixin {

    @Inject(method = "teleportToEntity", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void mobfarmingsupplies$inhibitTeleport(CallbackInfoReturnable<Boolean> cir) {
        if (EnderInhibitorEvents.inhibitorNearby((Entity) (Object) this)) cir.setReturnValue(false);
    }
}
