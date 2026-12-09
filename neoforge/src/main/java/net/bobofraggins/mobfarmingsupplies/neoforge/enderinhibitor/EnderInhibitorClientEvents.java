package net.bobofraggins.mobfarmingsupplies.neoforge.enderinhibitor;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.client.model.AnimatedItemModel;
import net.bobofraggins.mobfarmingsupplies.client.model.GuiBackdropRenderer;
import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorScreen;
import net.bobofraggins.mobfarmingsupplies.enderinhibitor.InhibitorItemRenderer;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class EnderInhibitorClientEvents {

    private EnderInhibitorClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(
                Registration.ENDER_INHIBITOR_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(
                Registration.WITHER_INHIBITOR_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::wither);
        event.registerBlockEntityRenderer(
                Registration.WARDEN_INHIBITOR_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::warden);
        event.registerBlockEntityRenderer(
                Registration.MUFFLER_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::muffler);
    }

    @SubscribeEvent
    public static void onRegisterSpecialModelRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.specialModelRenderers(registerEvent);
        if (event == null) return;
        event.register(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "inhibitor_item"),
                InhibitorItemRenderer.Unbaked.MAP_CODEC);
        event.register(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "gui_backdrop"),
                GuiBackdropRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent
    public static void onRegisterItemModels(RegisterEvent registerEvent) {
        var event = ClientRegistrations.itemModels(registerEvent);
        if (event == null) return;
        event.register(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "animated"),
                AnimatedItemModel.Unbaked.MAP_CODEC);
    }

    // NeoForge's RegisterMenuScreensEvent has already fired by the time the common
    // MenuScreenRegistry.registerScreenFactory call runs, so register here directly.
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.ENDER_INHIBITOR_MENU.get(), EnderInhibitorScreen::new);
    }
}
