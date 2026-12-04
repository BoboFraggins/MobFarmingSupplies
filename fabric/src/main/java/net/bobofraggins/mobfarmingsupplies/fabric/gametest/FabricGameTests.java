package net.bobofraggins.mobfarmingsupplies.fabric.gametest;

import java.util.List;
import net.bobofraggins.mobfarmingsupplies.gametest.MFSGameTests;
import net.bobofraggins.mobfarmingsupplies.gametest.MFSTestInstance;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;

/**
 * Hands the mod's game tests ({@link MFSGameTests}) to Fabric. Development only: not in the
 * release jar, and Fabric only looks up its {@code fabric-gametest} entrypoint in development.
 *
 * <p>Fabric API finds tests by their {@link GameTest} annotation, one method each, but the mod's
 * tests are made at run time (one per block). So when Fabric makes this entrypoint, it adds them
 * to the test registries itself, as they're set up, the way NeoForge's RegisterGameTestsEvent
 * does. That only happens on the game test server ({@code -Dfabric-api.gametest}).
 */
public final class FabricGameTests {

    private static boolean registered;

    public FabricGameTests() {
        if (registered || System.getProperty("fabric-api.gametest") == null) return;
        registered = true;
        DynamicRegistrySetupCallback.EVENT.register(view -> {
            Registry<TestEnvironmentDefinition<?>> environments = view.getOptional(Registries.TEST_ENVIRONMENT).orElse(null);
            var instances = view.getOptional(Registries.TEST_INSTANCE).orElse(null);
            if (environments == null || instances == null) return; // a registry load without tests
            MFSTestInstance.registerAll(
                    id -> Registry.registerForHolder(environments, ResourceKey.create(Registries.TEST_ENVIRONMENT, id),
                            new TestEnvironmentDefinition.AllOf(List.of())),
                    (id, test) -> Registry.register(instances, id, test));
        });
    }

    /** The mod and its data loaded on Fabric (Fabric warns about an entrypoint with no tests). */
    @GameTest
    public void loads(GameTestHelper helper) {
        helper.succeed();
    }
}
