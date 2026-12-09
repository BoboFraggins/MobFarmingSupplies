package net.bobofraggins.mobfarmingsupplies.neoforge.mobhead;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.mobhead.MobHeadBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.mobhead.MobHeadItemRenderer;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class MobHeadClientEvents {

    private MobHeadClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(Registration.MOB_HEAD_BE_TYPE.get(), MobHeadBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterSpecialModelRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.specialModelRenderers(registerEvent);
        if (event == null) return;
        event.register(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "mob_head_renderer"),
                MobHeadItemRenderer.Unbaked.MAP_CODEC);
    }
}
