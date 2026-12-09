package net.bobofraggins.mobfarmingsupplies.neoforge.mobharvester;

import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.neoforged.bus.api.SubscribeEvent;
import net.bobofraggins.mobfarmingsupplies.mobharvester.MobHarvesterScreen;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class MobHarvesterClientEvents {

    private MobHarvesterClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(
                Registration.MOB_HARVESTER_BE_TYPE.get(),
                MobHarvesterRendererNeoForge::new);
    }

    // MobHarvesterScreen registration via Architectury's MenuScreenRegistry (deferred to
    // FMLClientSetupEvent in MobFarmingSuppliesCommonClient) never fires on NeoForge —
    // architectury's own RegisterMenuScreensEvent has already run by then. Register
    // directly here, same as AbsorptionHopper/Tank.
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.MOB_HARVESTER_MENU.get(), MobHarvesterScreen::new);
    }
}
