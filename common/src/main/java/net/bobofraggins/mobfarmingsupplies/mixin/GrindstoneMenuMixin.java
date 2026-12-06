package net.bobofraggins.mobfarmingsupplies.mixin;

import net.bobofraggins.mobfarmingsupplies.experiencesyringe.ExperienceSyringeItem;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Grinding Efficiency off an Experience Syringe takes away the capacity it gave, so the grindstone
 * refuses (shows no result for) a syringe holding more XP than an unenchanted one can: empty it
 * down to {@link ExperienceSyringeItem#CAPACITY} first. No XP is ever lost.
 */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {

    @Inject(method = "removeNonCursesFrom", at = @At("RETURN"), cancellable = true)
    private void mobfarmingsupplies$refuseOverfullSyringe(ItemStack item, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        if (result.is(Registration.EXPERIENCE_SYRINGE.get())
                && ExperienceSyringeItem.storedXp(result) > ExperienceSyringeItem.capacity(result)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
