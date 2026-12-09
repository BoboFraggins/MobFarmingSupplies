package net.bobofraggins.mobfarmingsupplies.neoforge.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge 26.4 dropped its client registration events (RegisterRenderers, RegisterMenuScreensEvent,
 * RegisterParticleProvidersEvent, RegisterSpecialModelRendererEvent, RegisterItemModelsEvent):
 * vanilla now keeps renderers, screens, particle providers and model types in client registries,
 * which NeoForge fills through {@link RegisterEvent}. These wrappers give each old event's
 * register methods over a RegisterEvent, so the mod's client event classes read as before.
 * Each returns null unless the event is for its registry, as the handlers' bodies look up the
 * mod's registered objects, which only exist once the client registries are filled.
 */
public final class ClientRegistrations {

    private ClientRegistrations() {}

    /** In place of {@code EntityRenderersEvent.RegisterRenderers}. */
    @Nullable
    public static Renderers renderers(RegisterEvent event) {
        return is(event, ClientRegistries.BLOCK_ENTITY_RENDERER) || is(event, ClientRegistries.ENTITY_RENDERER)
                ? new Renderers(event) : null;
    }

    /** In place of {@code RegisterMenuScreensEvent}. */
    @Nullable
    public static MenuScreensRegistrar menuScreens(RegisterEvent event) {
        return is(event, ClientRegistries.MENU_SCREEN) ? new MenuScreensRegistrar(event) : null;
    }

    /** In place of {@code RegisterParticleProvidersEvent}. */
    @Nullable
    public static Particles particles(RegisterEvent event) {
        return is(event, ClientRegistries.PARTICLE_PROVIDER) ? new Particles(event) : null;
    }

    /** In place of {@code RegisterSpecialModelRendererEvent}. */
    @Nullable
    public static Codecs<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> specialModelRenderers(RegisterEvent event) {
        return is(event, ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE)
                ? new Codecs<>(event, ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE) : null;
    }

    /** In place of {@code RegisterItemModelsEvent}. */
    @Nullable
    public static Codecs<MapCodec<? extends ItemModel.Unbaked>> itemModels(RegisterEvent event) {
        return is(event, ClientRegistries.ITEM_MODEL_TYPE) ? new Codecs<>(event, ClientRegistries.ITEM_MODEL_TYPE) : null;
    }

    private static boolean is(RegisterEvent event, ResourceKey<? extends Registry<?>> key) {
        return event.getRegistryKey().equals(key);
    }

    public record Renderers(RegisterEvent event) {
        public <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
                BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
            event.register(ClientRegistries.BLOCK_ENTITY_RENDERER,
                    helper -> helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider));
        }

        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
            event.register(ClientRegistries.ENTITY_RENDERER,
                    helper -> helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(type), provider));
        }
    }

    public record MenuScreensRegistrar(RegisterEvent event) {
        public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(
                MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> constructor) {
            event.register(ClientRegistries.MENU_SCREEN,
                    helper -> helper.register(BuiltInRegistries.MENU.getKey(type), constructor));
        }
    }

    public record Particles(RegisterEvent event) {
        public <T extends ParticleOptions> void registerSpriteSet(
                ParticleType<T> type, ParticleResources.SpriteParticleRegistration<T> registration) {
            event.register(ClientRegistries.PARTICLE_PROVIDER, helper -> helper.register(
                    BuiltInRegistries.PARTICLE_TYPE.getKey(type),
                    ParticleResources.instantiateSpriteParticleRegistration(type, registration)));
        }
    }

    public record Codecs<C>(RegisterEvent event, ResourceKey<Registry<C>> key) {
        public void register(Identifier id, C codec) {
            event.register(key, helper -> helper.register(id, codec));
        }
    }
}
