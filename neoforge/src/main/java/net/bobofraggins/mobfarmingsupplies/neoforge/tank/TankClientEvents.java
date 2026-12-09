package net.bobofraggins.mobfarmingsupplies.neoforge.tank;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.bobofraggins.mobfarmingsupplies.tank.TankScreen;
import net.bobofraggins.mobfarmingsupplies.experiencepylon.ExperiencePylonScreen;
import net.bobofraggins.mobfarmingsupplies.incubator.IncubatorScreen;
import net.bobofraggins.mobfarmingsupplies.xpanvil.XpAnvilScreen;
import net.bobofraggins.mobfarmingsupplies.disenchanter.DisenchanterRenderer;
import net.bobofraggins.mobfarmingsupplies.disenchanter.DisenchanterScreen;
import net.bobofraggins.mobfarmingsupplies.disenchanter.XpRuneProvider;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class TankClientEvents {

    private TankClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(Registration.TANK_BE_TYPE.get(), TankRenderer::new);
        event.registerBlockEntityRenderer(Registration.EXPERIENCE_PYLON_BE_TYPE.get(), NeoExperiencePylonRenderer::new);
        event.registerBlockEntityRenderer(Registration.COLOR_WORKSTATION_BE_TYPE.get(), NeoColorWorkstationRenderer::new);
        event.registerBlockEntityRenderer(Registration.INCUBATOR_BE_TYPE.get(), NeoIncubatorRenderer::new);
        event.registerBlockEntityRenderer(Registration.UPGRADE_STATION_BE_TYPE.get(), NeoUpgradeStationRenderer::new);
        event.registerBlockEntityRenderer(Registration.DISENCHANTER_BE_TYPE.get(), DisenchanterRenderer::new);
        event.registerBlockEntityRenderer(Registration.BLOCK_BREAKER_BE_TYPE.get(),
                net.bobofraggins.mobfarmingsupplies.blockbreaker.BlockBreakerRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterEvent registerEvent) {
        var event = ClientRegistrations.particles(registerEvent);
        if (event == null) return;
        event.registerSpriteSet(Registration.XP_RUNE.get(), XpRuneProvider::new);
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.TANK_MENU.get(), TankScreen::new);
        event.register(Registration.EXPERIENCE_PYLON_MENU.get(), ExperiencePylonScreen::new);
        event.register(Registration.INCUBATOR_MENU.get(), IncubatorScreen::new);
        event.register(Registration.UPGRADE_STATION_MENU.get(), net.bobofraggins.mobfarmingsupplies.upgradestation.UpgradeStationScreen::new);
        event.register(Registration.XP_ANVIL_MENU.get(), XpAnvilScreen::new);
        event.register(Registration.COLOR_WORKSTATION_MENU.get(),
                net.bobofraggins.mobfarmingsupplies.colorworkstation.ColorWorkstationScreen::new);
        event.register(Registration.DISENCHANTER_MENU.get(), DisenchanterScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterSpecialModelRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.specialModelRenderers(registerEvent);
        if (event == null) return;
        event.register(
                Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "tank_renderer"),
                TankItemRenderer.Unbaked.MAP_CODEC);
    }
}
