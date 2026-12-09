package net.bobofraggins.mobfarmingsupplies.neoforge.tank;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import dev.architectury.hooks.fluid.neoforge.FluidStackHooksForge;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3fc;
import net.bobofraggins.mobfarmingsupplies.tank.TankContents;
import net.bobofraggins.mobfarmingsupplies.tank.TankTier;

public class TankItemRenderer implements SpecialModelRenderer<TankContents> {

    /** Which tank this renders: decides the case model and the capacity the fill level is relative to. */
    private final TankTier tier;

    /** Cached once on first render — block model parts never change after bake. */
    private List<BlockStateModelPart> cachedBlkParts = null;

    public TankItemRenderer(TankTier tier) {
        this.tier = tier;
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {}

    @Override
    @Nullable
    public TankContents extractArgument(ItemStack stack) {
        return stack.get(Registration.TANK_CONTENTS.get());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void submit(
            @Nullable TankContents data,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            int packedOverlay,
            boolean hasFoil,
            int tint) {
        Minecraft mc = Minecraft.getInstance();

        if (cachedBlkParts == null) {
            BlockStateModel blkModel = mc.getModelManager()
                    .getBlockStateModelSet()
                    .get(tier.block().defaultBlockState());
            List<BlockStateModelPart> parts = new ArrayList<>();
            blkModel.collectParts(RandomSource.create(), parts);
            cachedBlkParts = parts;
        }
        List<BlockStateModelPart> blkParts = cachedBlkParts;
        collector.submitCustomGeometry(poseStack, Sheets.cutoutBlockItemSheet(), (pose, vc) -> {
            QuadInstance qi = new QuadInstance();
            qi.setColor(0xFFFFFFFF);
            qi.setLightCoords(packedLight);
            qi.setOverlayCoords(packedOverlay);
            for (BlockStateModelPart part : blkParts) {
                for (Direction dir : Direction.values()) {
                    for (var quad : part.getQuads(dir)) {
                        vc.putBakedQuad(pose, quad, qi);
                    }
                }
                for (var quad : part.getQuads(null)) {
                    vc.putBakedQuad(pose, quad, qi);
                }
            }
        });

        if (data == null || data.isEmpty()) return;

        float fillFrac = Math.min(1f, Math.max(0.01f, (float) data.amount() / tier.capacity()));
        dev.architectury.fluid.FluidStack archFluid = data.storedFluid();
        FluidStack fluid = FluidStackHooksForge.toForge(archFluid.copyWithAmount(1));

        var fluidModel = mc.getModelManager()
                .getFluidStateModelSet()
                .get(fluid.getFluid().defaultFluidState());
        TextureAtlasSprite sprite = fluidModel.stillMaterial().sprite();

        // colorAsStack() delegates to the context-free color(FluidState) overload, which
        // returns no tint at all for biome-dependent fluids like water. There's no true
        // world position for a held item, so approximate with the viewing player's
        // position/level for the real biome-sampled colorInWorld.
        int fluidTint;
        if (fluidModel.fluidTintSource() == null) {
            fluidTint = 0xFFFFFFFF;
        } else if (mc.level != null && mc.player != null) {
            fluidTint = fluidModel.fluidTintSource().colorInWorld(
                    fluid.getFluid().defaultFluidState(),
                    fluid.getFluid().defaultFluidState().createLegacyBlock(),
                    mc.level, mc.player.blockPosition());
        } else {
            fluidTint = fluidModel.fluidTintSource().colorAsStack(fluid);
        }
        int fr = (fluidTint >> 16) & 0xFF;
        int fg = (fluidTint >>  8) & 0xFF;
        int fb = fluidTint & 0xFF;
        int fa = (fluidTint >> 24) & 0xFF;
        if (fa == 0) fa = 77;

        int fluidLight = fluid.getFluid().getExtendedProperties().getLightEmission() > 0 ? 0xF000F0 : packedLight;
        float fillTop = TankRenderer.FLOOR + fillFrac * TankRenderer.H;
        float uL = sprite.getU0(), uR = sprite.getU1();
        float vT = sprite.getV0();
        float vB = Mth.lerp(fillFrac, sprite.getV0(), sprite.getV1());
        float vMax = sprite.getV1();

        final int ffrF = fr, ffgF = fg, ffbF = fb, ffaF = fa, flF = fluidLight, overlayF = packedOverlay;
        collector.submitCustomGeometry(poseStack, Sheets.translucentBlockItemSheet(),
                (pose, vc) -> TankRenderer.renderCubeFill(
                        vc, pose, ffrF, ffgF, ffbF, ffaF, flF, overlayF, uL, vT, uR, vB, vMax, fillTop));
    }

    /** {@code tier} comes from the item's model JSON ({@code "tier": "gold"}); a basic tank leaves it out. */
    public record Unbaked(TankTier tier) implements SpecialModelRenderer.Unbaked<TankContents> {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                TankTier.CODEC.optionalFieldOf("tier", TankTier.BASIC).forGetter(Unbaked::tier)
        ).apply(i, Unbaked::new));

        @Override
        @Nullable
        public SpecialModelRenderer<TankContents> bake(SpecialModelRenderer.BakingContext context) {
            return new TankItemRenderer(tier);
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<TankContents>> type() {
            return MAP_CODEC;
        }
    }
}
