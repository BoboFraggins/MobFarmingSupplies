package net.bobofraggins.mobfarmingsupplies.neoforge.filterscribingterminal;

import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.neoforged.bus.api.SubscribeEvent;
import net.bobofraggins.mobfarmingsupplies.filterscribingterminal.FilterScribingTerminalScreen;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class FilterScribingTerminalClientEvents {

    private FilterScribingTerminalClientEvents() {}

    // NeoForge's RegisterMenuScreensEvent has already fired by the time the common
    // MenuScreenRegistry.registerScreenFactory call runs, so register here directly.
    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.FILTER_SCRIBING_TERMINAL_MENU.get(), FilterScribingTerminalScreen::new);
    }
}
