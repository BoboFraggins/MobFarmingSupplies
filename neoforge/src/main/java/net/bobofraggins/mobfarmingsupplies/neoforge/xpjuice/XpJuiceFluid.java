package net.bobofraggins.mobfarmingsupplies.neoforge.xpjuice;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * The XP Juice fluid. Since 26.4 a fluid is one object (flowing is a state of it), and what
 * NeoForge's FluidType held is in the fluid's properties.
 */
public class XpJuiceFluid extends BaseFlowingFluid {

    public XpJuiceFluid() {
        super(properties("xp_juice_bucket", 10, SoundEvents.PLAYER_LEVELUP, SoundEvents.EXPERIENCE_ORB_PICKUP),
                Registration.XP_JUICE_BLOCK::get);
    }

    /** Fluid properties with a bucket, a light level and bucket sounds. */
    static Fluid.Properties properties(String bucket, int light, SoundEvent fill, SoundEvent empty) {
        Fluid.Properties properties = Fluid.Properties.of()
                .bucketItem(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, bucket)))
                .explosionResistance(100f)
                .soundEvent(fill); // the bucket fill sound
        var extended = properties.getExtendedProperties();
        extended.lightEmission(light);
        extended.sound(SoundActions.BUCKET_EMPTY, empty);
        return properties;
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
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 20;
    }
}
