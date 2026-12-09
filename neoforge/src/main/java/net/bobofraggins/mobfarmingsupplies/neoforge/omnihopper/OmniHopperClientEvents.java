package net.bobofraggins.mobfarmingsupplies.neoforge.omnihopper;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.omnihopper.OmniHopperItemRenderer;
import net.bobofraggins.mobfarmingsupplies.bridge.EinsteinRosenBridgeMenu;
import net.bobofraggins.mobfarmingsupplies.omnihopper.OmniHopperMenu;
import net.bobofraggins.mobfarmingsupplies.omnihopper.OmniHopperScreen;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class OmniHopperClientEvents {

    private OmniHopperClientEvents() {}

    // NeoForge's RegisterMenuScreensEvent has already fired by the time the common
    // MenuScreenRegistry.registerScreenFactory call runs, so register here directly.
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.OMNI_HOPPER_MENU.get(), OmniHopperScreen<OmniHopperMenu>::new);
        event.register(Registration.BLOCK_BREAKER_MENU.get(),
                net.bobofraggins.mobfarmingsupplies.blockbreaker.BlockBreakerScreen::new);
        event.register(Registration.BRIDGE_MENU.get(), OmniHopperScreen<EinsteinRosenBridgeMenu>::new);
    }

    @SubscribeEvent
    public static void onRegisterSpecialModelRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.specialModelRenderers(registerEvent);
        if (event == null) return;
        event.register(
                Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "omnidirectional_hopper_renderer"),
                OmniHopperItemRenderer.Unbaked.MAP_CODEC);
        event.register(
                Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "einstein_rosen_bridge_renderer"),
                OmniHopperItemRenderer.BridgeUnbaked.MAP_CODEC);
    }
}
