package net.bobofraggins.mobfarmingsupplies.xpjuice;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Platform bridge for XP Juice fluid instantiation.
 *
 * <p>NeoForge: returns an {@code XpJuiceFluid} (which extends NeoForge's {@code BaseFlowingFluid}).
 * Fabric: returns a {@code FabricXpJuiceFluid} (Architectury's {@code ArchitecturyFlowingFluid}).
 * Since 26.4 a fluid is one object, flowing being a state of it.
 */
public final class XpJuicePlatformHelper {

    private XpJuicePlatformHelper() {}

    @ExpectPlatform
    public static FlowingFluid createSourceFluid() {
        throw new AssertionError("Missing platform implementation");
    }
}
