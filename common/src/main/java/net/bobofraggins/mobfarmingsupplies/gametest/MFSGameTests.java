package net.bobofraggins.mobfarmingsupplies.gametest;

import java.util.ArrayList;
import java.util.List;

/**
 * Every game test of the mod. Each loader registers this list with its game test framework
 * through {@link MFSTestInstance#registerAll}: NeoForge from {@code neoforge.gametest.NeoForgeGameTests},
 * Fabric from {@code fabric.gametest.FabricGameTests}. Run with {@code ./gradlew
 * :neoforge:runGameTestServer} or {@code :fabric:runGameTestServer} (or {@code tools/test.sh});
 * the server runs them all, logs each failure and stops.
 */
public final class MFSGameTests {

    private MFSGameTests() {}

    public static List<GameTestKit.Spec> all() {
        List<GameTestKit.Spec> tests = new ArrayList<>();
        tests.addAll(DataLoadTests.all());
        tests.addAll(BlockTests.all());
        tests.addAll(MenuTests.all());
        tests.addAll(RecipeTests.all());
        tests.addAll(FeatureTests.all());
        tests.addAll(MachineTests.all());
        return tests;
    }
}
