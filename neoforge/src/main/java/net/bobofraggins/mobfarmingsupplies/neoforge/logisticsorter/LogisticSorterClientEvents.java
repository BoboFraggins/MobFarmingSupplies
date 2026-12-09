package net.bobofraggins.mobfarmingsupplies.neoforge.logisticsorter;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.logisticsorter.LogisticSorterItemRenderer;
import net.bobofraggins.mobfarmingsupplies.logisticsorter.LogisticSorterScreen;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class LogisticSorterClientEvents {

    private LogisticSorterClientEvents() {}

    // NeoForge's RegisterMenuScreensEvent has already fired by the time the common
    // MenuScreenRegistry.registerScreenFactory call runs, so register here directly.
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.LOGISTIC_SORTER_MENU.get(), LogisticSorterScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterSpecialModelRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.specialModelRenderers(registerEvent);
        if (event == null) return;
        event.register(
                Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "logistic_sorter_renderer"),
                LogisticSorterItemRenderer.Unbaked.MAP_CODEC);
    }
}
