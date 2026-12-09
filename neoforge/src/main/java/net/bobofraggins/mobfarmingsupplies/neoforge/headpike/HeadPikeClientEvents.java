package net.bobofraggins.mobfarmingsupplies.neoforge.headpike;

import net.bobofraggins.mobfarmingsupplies.headpike.HeadPikeScreen;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class HeadPikeClientEvents {

    private HeadPikeClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(Registration.HEAD_PIKE_BE_TYPE.get(), NeoHeadPikeRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterEvent registerEvent) {
        var event = ClientRegistrations.menuScreens(registerEvent);
        if (event == null) return;
        event.register(Registration.HEAD_PIKE_MENU.get(), HeadPikeScreen::new);
    }
}
