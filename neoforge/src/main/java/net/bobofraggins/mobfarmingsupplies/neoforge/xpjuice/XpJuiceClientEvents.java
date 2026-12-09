package net.bobofraggins.mobfarmingsupplies.neoforge.xpjuice;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.essencehopper.Essence;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

public final class XpJuiceClientEvents {

    private static final Identifier STILL =
            Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "block/xp_juice_still");
    private static final Identifier FLOW =
            Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "block/xp_juice_flow");

    private XpJuiceClientEvents() {}

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluid(new IClientFluidExtensions() {}, Registration.XP_JUICE_SOURCE.get());
        for (Essence essence : Essence.values()) {
            event.registerFluid(new IClientFluidExtensions() {}, Registration.ESSENCE_SOURCES.get(essence).get());
        }
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        var unbaked = new FluidModel.Unbaked(
                new Material(STILL),
                new Material(FLOW),
                null,
                FluidTintSources.constant(0xFFFFFFFF)); // the textures are green themselves
        event.register(Registration.XP_JUICE_SOURCE.get(), unbaked);
        for (Essence essence : Essence.values()) {
            String id = essence.fluidId();
            event.register(Registration.ESSENCE_SOURCES.get(essence).get(), new FluidModel.Unbaked(
                            new Material(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "block/" + id + "_still")),
                            new Material(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "block/" + id + "_flow")),
                            null,
                            FluidTintSources.constant(0xFFFFFFFF)));
        }
    }
}
