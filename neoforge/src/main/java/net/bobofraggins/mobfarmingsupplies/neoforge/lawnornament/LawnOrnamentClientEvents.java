package net.bobofraggins.mobfarmingsupplies.neoforge.lawnornament;

import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.lawnornament.GiantOrnamentItemRenderer;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.bobofraggins.mobfarmingsupplies.neoforge.client.ClientRegistrations;

public final class LawnOrnamentClientEvents {

    private LawnOrnamentClientEvents() {}

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.renderers(registerEvent);
        if (event == null) return;
        event.registerBlockEntityRenderer(Registration.GIANT_ORNAMENT_BE_TYPE.get(), NeoGiantOrnamentRenderer::new);
        event.registerBlockEntityRenderer(Registration.SKULL_LIGHT_HOOK_BE_TYPE.get(), NeoSkullLightsRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterSpecialModelRenderers(RegisterEvent registerEvent) {
        var event = ClientRegistrations.specialModelRenderers(registerEvent);
        if (event == null) return;
        event.register(Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "giant_lawn_ornament"),
                GiantOrnamentItemRenderer.Unbaked.MAP_CODEC);
    }
}
