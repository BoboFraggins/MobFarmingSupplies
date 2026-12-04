package net.bobofraggins.mobfarmingsupplies.fabric;

import com.mojang.serialization.MapCodec;
import dev.architectury.platform.Platform;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import java.lang.reflect.Field;
import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommonClient;
import net.bobofraggins.mobfarmingsupplies.absorptionhopper.AbsorptionHopperBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.client.model.AnimatedItemModel;
import net.bobofraggins.mobfarmingsupplies.client.model.GuiBackdropRenderer;
import net.bobofraggins.mobfarmingsupplies.client.model.fabric.ExtraBlockModelsImpl;
import net.bobofraggins.mobfarmingsupplies.cloneomatic.CloneOMaticBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.enderinhibitor.EnderInhibitorBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.enderinhibitor.InhibitorItemRenderer;
import net.bobofraggins.mobfarmingsupplies.fan.FanBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.glamping.magichat.MagicHatHelmetLayer;
import net.bobofraggins.mobfarmingsupplies.glamping.magichat.fabric.MagicHatTrinketClientSetup;
import net.bobofraggins.mobfarmingsupplies.glamping.present.PresentRenderer;
import net.bobofraggins.mobfarmingsupplies.headpike.HeadPikeRenderer;
import net.bobofraggins.mobfarmingsupplies.lawnornament.GiantOrnamentItemRenderer;
import net.bobofraggins.mobfarmingsupplies.lawnornament.GiantOrnamentRenderer;
import net.bobofraggins.mobfarmingsupplies.logisticsorter.LogisticSorterItemRenderer;
import net.bobofraggins.mobfarmingsupplies.mobharvester.MobHarvesterRenderer;
import net.bobofraggins.mobfarmingsupplies.mobhead.MobHeadBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.mobhead.MobHeadItemRenderer;
import net.bobofraggins.mobfarmingsupplies.omnihopper.OmniHopperItemRenderer;
import net.bobofraggins.mobfarmingsupplies.picnicbasket.PicnicBasketRenderer;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.bobofraggins.mobfarmingsupplies.skulllights.SkullLightsRenderer;
import net.bobofraggins.mobfarmingsupplies.tank.fabric.TankItemRenderer;
import net.bobofraggins.mobfarmingsupplies.tank.fabric.TankRenderer;
import net.bobofraggins.mobfarmingsupplies.toilet.ToiletBlockEntityRenderer;
import net.bobofraggins.mobfarmingsupplies.upgradestation.UpgradeStationRenderer;
import net.bobofraggins.mobfarmingsupplies.experiencepylon.ExperiencePylonRenderer;
import net.bobofraggins.mobfarmingsupplies.incubator.IncubatorRenderer;
import net.bobofraggins.mobfarmingsupplies.disenchanter.DisenchanterRenderer;
import net.bobofraggins.mobfarmingsupplies.disenchanter.XpRuneProvider;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityTypes;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.bobofraggins.mobfarmingsupplies.toilet.ToiletBlockEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;

public class MobFarmingSuppliesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MobFarmingSuppliesCommonClient.registerKeyMappings();
        MobFarmingSuppliesCommonClient.init();
        // Oresight's x-ray outlines, submitted with the world's other geometry.
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(ctx ->
                net.bobofraggins.mobfarmingsupplies.oresight.OresightClient.render(ctx.poseStack(), ctx.submitNodeCollector()));
        BlockEntityRendererRegistry.register(
                Registration.ENDER_INHIBITOR_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.WITHER_INHIBITOR_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::wither);
        BlockEntityRendererRegistry.register(
                Registration.WARDEN_INHIBITOR_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::warden);
        BlockEntityRendererRegistry.register(
                Registration.MUFFLER_BE_TYPE.get(),
                EnderInhibitorBlockEntityRenderer::muffler);
        // Show Area wireframes for the Absorption and Essence Hoppers.
        BlockEntityRendererRegistry.register(
                Registration.ABSORPTION_HOPPER_BE_TYPE.get(),
                net.bobofraggins.mobfarmingsupplies.absorptionhopper.AbsorptionHopperBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.ESSENCE_HOPPER_BE_TYPE.get(),
                net.bobofraggins.mobfarmingsupplies.absorptionhopper.AbsorptionHopperBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.FAN_BE_TYPE.get(),
                FanBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.MOB_HARVESTER_BE_TYPE.get(),
                MobHarvesterRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.CLONE_O_MATIC_BE_TYPE.get(),
                CloneOMaticBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.GIANT_ORNAMENT_BE_TYPE.get(),
                GiantOrnamentRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.SKULL_LIGHT_HOOK_BE_TYPE.get(),
                SkullLightsRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.HEAD_PIKE_BE_TYPE.get(),
                HeadPikeRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.TANK_BE_TYPE.get(),
                TankRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.PICNIC_BASKET_BE_TYPE.get(),
                PicnicBasketRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.PRESENT_BE_TYPE.get(),
                PresentRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.MOB_HEAD_BE_TYPE.get(),
                MobHeadBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.TOILET_BE_TYPE.get(),
                ToiletBlockEntityRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.EXPERIENCE_PYLON_BE_TYPE.get(),
                ExperiencePylonRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.COLOR_WORKSTATION_BE_TYPE.get(),
                net.bobofraggins.mobfarmingsupplies.colorworkstation.ColorWorkstationRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.INCUBATOR_BE_TYPE.get(),
                IncubatorRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.UPGRADE_STATION_BE_TYPE.get(),
                UpgradeStationRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.DISENCHANTER_BE_TYPE.get(),
                DisenchanterRenderer::new);
        BlockEntityRendererRegistry.register(
                Registration.BLOCK_BREAKER_BE_TYPE.get(),
                net.bobofraggins.mobfarmingsupplies.blockbreaker.BlockBreakerRenderer::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance()
                .register(Registration.XP_RUNE.get(), XpRuneProvider::new);
        // The toilet seat is invisible: only its rider is drawn.
        EntityRendererRegistry.register(Registration.TOILET_SEAT, NoopRenderer::new);
        ExtraBlockModelsImpl.registerModelLoadingPlugin();
        registerSpecialModelRenderers();
        registerMagicHatLayer();
        // Magic Hat Trinkets Updated render layer — soft dependency, registered only if
        // present. MUST check isModLoaded() before ever calling into MagicHatTrinketClientSetup:
        // see that class's javadoc (and MagicHatTrinketSetup's) for why.
        if (Platform.isModLoaded("trinkets_updated")) {
            MagicHatTrinketClientSetup.registerClient();
        }
    }

    /**
     * Registers {@link MagicHatHelmetLayer} on players, armor stands, and zombies — the
     * same three targets as NeoForge's {@code EntityRenderersEvent.AddLayers} listener,
     * via Fabric API's per-renderer registration callback instead.
     */
    private static void registerMagicHatLayer() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof AvatarRenderer<?> avatarRenderer) {
                addMagicHatLayer(avatarRenderer, registrationHelper);
            } else if (entityType == EntityTypes.ARMOR_STAND || entityType == EntityTypes.ZOMBIE) {
                addMagicHatLayer(entityRenderer, registrationHelper);
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static <S extends HumanoidRenderState, M extends HumanoidModel<S>> void addMagicHatLayer(
            LivingEntityRenderer<?, ?, ?> renderer,
            LivingEntityRenderLayerRegistrationCallback.RegistrationHelper registrationHelper) {
        LivingEntityRenderer<?, S, M> typed = (LivingEntityRenderer<?, S, M>) renderer;
        registrationHelper.register(new MagicHatHelmetLayer<>(typed));
    }

    /**
     * Registers {@code mobfarmingsupplies:tank_renderer} and {@code logistic_sorter_renderer} and {@code omnidirectional_hopper_renderer} (referenced by
     * {@code items/tank.json} and {@code items/logistic_sorter.json})
     * against vanilla's {@code SpecialModelRenderers.ID_MAPPER}.
     *
     * <p>NeoForge has {@code RegisterSpecialModelRendererEvent} for this; Fabric has no
     * equivalent API, so we reach the (private but late-bound, live-map-backed) ID_MAPPER
     * field via reflection. Must run before the first model bake / resource reload, which
     * {@code onInitializeClient()} satisfies.
     */
    @SuppressWarnings("unchecked")
    private static void registerSpecialModelRenderers() {
        try {
            Field idMapperField = SpecialModelRenderers.class.getDeclaredField("ID_MAPPER");
            idMapperField.setAccessible(true);
            ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> idMapper =
                    (ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>>)
                            idMapperField.get(null);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "tank_renderer"),
                    TankItemRenderer.Unbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "logistic_sorter_renderer"),
                    LogisticSorterItemRenderer.Unbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "omnidirectional_hopper_renderer"),
                    OmniHopperItemRenderer.Unbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "einstein_rosen_bridge_renderer"),
                    OmniHopperItemRenderer.BridgeUnbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "mob_head_renderer"),
                    MobHeadItemRenderer.Unbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "inhibitor_item"),
                    InhibitorItemRenderer.Unbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "gui_backdrop"),
                    GuiBackdropRenderer.Unbaked.MAP_CODEC);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "giant_lawn_ornament"),
                    GiantOrnamentItemRenderer.Unbaked.MAP_CODEC);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to register mobfarmingsupplies special model renderers", e);
        }
        try {
            // Item model types, likewise registered in vanilla's private ItemModels.ID_MAPPER.
            Field idMapperField = ItemModels.class.getDeclaredField("ID_MAPPER");
            idMapperField.setAccessible(true);
            ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>> idMapper =
                    (ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>>)
                            idMapperField.get(null);
            idMapper.put(
                    Identifier.fromNamespaceAndPath(MobFarmingSuppliesCommon.MODID, "animated"),
                    AnimatedItemModel.Unbaked.MAP_CODEC);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to register mobfarmingsupplies item model types", e);
        }
    }
}
