package net.bobofraggins.mobfarmingsupplies.gametest;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * A registered game test that runs its {@link GameTestKit.Spec}'s body directly. Saved and sent
 * like a function test (its codec), so nothing about it needs the test function registry.
 */
public final class MFSTestInstance extends FunctionGameTestInstance {

    private final Consumer<GameTestHelper> body;

    private MFSTestInstance(GameTestKit.Spec spec, TestData<Holder<TestEnvironmentDefinition<?>>> data) {
        super(ResourceKey.create(Registries.TEST_FUNCTION, spec.id()), data);
        this.body = spec.body();
    }

    @Override
    public void run(GameTestHelper helper) {
        body.accept(helper);
    }

    /**
     * Registers every test of {@link MFSGameTests} with a loader. Each test's path before the slash
     * ("blocks", "menus", ...) becomes its batch: a test environment of that name with nothing to
     * set up, made by {@code environment}; {@code test} registers each test under its id.
     */
    public static void registerAll(Function<Identifier, Holder<TestEnvironmentDefinition<?>>> environment,
                                   BiConsumer<Identifier, GameTestInstance> test) {
        Map<String, Holder<TestEnvironmentDefinition<?>>> batches = new HashMap<>();
        for (GameTestKit.Spec spec : MFSGameTests.all()) {
            String batch = spec.id().getPath().substring(0, spec.id().getPath().indexOf('/'));
            Holder<TestEnvironmentDefinition<?>> env = batches.computeIfAbsent(batch, b ->
                    environment.apply(Identifier.fromNamespaceAndPath(GameTestKit.MODID, b)));
            test.accept(spec.id(), new MFSTestInstance(spec,
                    new TestData<>(env, GameTestKit.PLATFORM, spec.maxTicks(), 0, true)));
        }
    }
}
