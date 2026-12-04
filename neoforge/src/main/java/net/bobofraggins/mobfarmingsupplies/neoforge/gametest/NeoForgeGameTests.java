package net.bobofraggins.mobfarmingsupplies.neoforge.gametest;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.gametest.MFSGameTests;
import net.bobofraggins.mobfarmingsupplies.gametest.MFSTestInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * Hands the mod's game tests ({@link MFSGameTests}) to NeoForge, which fires the event only when
 * game tests are enabled (dev runs and {@code runGameTestServer}). Found by its annotation, so
 * nothing else refers to it: development only, not in the release jar.
 */
@EventBusSubscriber(modid = MobFarmingSuppliesCommon.MODID)
public final class NeoForgeGameTests {

    private NeoForgeGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        MFSTestInstance.registerAll(id -> event.registerEnvironment(id), event::registerTest);
    }
}
