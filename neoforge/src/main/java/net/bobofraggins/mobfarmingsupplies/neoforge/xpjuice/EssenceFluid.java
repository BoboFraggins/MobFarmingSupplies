package net.bobofraggins.mobfarmingsupplies.neoforge.xpjuice;

import net.bobofraggins.mobfarmingsupplies.essencehopper.Essence;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/** An essence's fluid: glows, and flows like lava without forming new sources. */
public class EssenceFluid extends BaseFlowingFluid {

    public EssenceFluid(Essence essence) {
        super(XpJuiceFluid.properties(essence.bucketId(), 15, SoundEvents.BUCKET_FILL_LAVA, SoundEvents.BUCKET_EMPTY_LAVA),
                () -> Registration.ESSENCE_BLOCKS.get(essence).get());
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 2;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return 2;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 30;
    }
}
