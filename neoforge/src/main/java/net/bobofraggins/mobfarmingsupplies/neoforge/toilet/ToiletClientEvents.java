package net.bobofraggins.mobfarmingsupplies.neoforge.toilet;

import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.bobofraggins.mobfarmingsupplies.toilet.ToiletBlockEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class ToiletClientEvents {

    private ToiletClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(Registration.TOILET_BE_TYPE.get(), ToiletBlockEntityRenderer::new);
        // The seat is invisible: only its rider is drawn.
        event.registerEntityRenderer(Registration.TOILET_SEAT.get(), NoopRenderer::new);
    }
}
