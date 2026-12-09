package net.bobofraggins.mobfarmingsupplies.neoforge.absorptionhopper;

import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.neoforged.bus.api.SubscribeEvent;
import net.bobofraggins.mobfarmingsupplies.absorptionhopper.AbsorptionHopperScreen;
import net.bobofraggins.mobfarmingsupplies.absorptionhopper.AbsorptionHopperBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.essencehopper.EssenceHopperScreen;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class AbsorptionHopperClientEvents {

    private AbsorptionHopperClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(
                Registration.ABSORPTION_HOPPER_BE_TYPE.get(),
                NeoAbsorptionHopperRenderer::new);
        event.registerBlockEntityRenderer(
                Registration.ESSENCE_HOPPER_BE_TYPE.get(),
                NeoAbsorptionHopperRenderer::new);
    }

    // NeoForge's RegisterMenuScreensEvent has already fired by the time the common
    // MenuScreenRegistry.registerScreenFactory call runs, so register here directly.
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.ABSORPTION_HOPPER_MENU.get(), AbsorptionHopperScreen::new);
        event.register(Registration.ESSENCE_HOPPER_MENU.get(), EssenceHopperScreen::new);
    }
}
