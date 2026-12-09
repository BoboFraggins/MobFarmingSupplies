package net.bobofraggins.mobfarmingsupplies.essencehopper.neoforge;

import net.bobofraggins.mobfarmingsupplies.essencehopper.Essence;
import net.bobofraggins.mobfarmingsupplies.neoforge.xpjuice.EssenceFluid;
import net.minecraft.world.level.material.FlowingFluid;

public final class EssenceFluidPlatformImpl {

    private EssenceFluidPlatformImpl() {}

    public static FlowingFluid createSource(Essence essence) {
        return new EssenceFluid(essence);
    }
}
