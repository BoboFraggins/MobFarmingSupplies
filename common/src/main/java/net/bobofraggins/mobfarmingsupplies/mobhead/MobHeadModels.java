package net.bobofraggins.mobfarmingsupplies.mobhead;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The head of a mob, as drawn by Mob Heads: the {@code head} part of the mob's own model (with its
 * ears, horns, snout, ...) and the mob's own texture — nothing is copied out of the game, so a head
 * always matches its mob.
 *
 * <p>Each head is a fresh copy baked from the mob's model layer ({@code <mob id>#main}), never the
 * part of the model its renderer animates, so it can't be caught mid-animation. The texture and
 * render type come from the mob's renderer, via a throwaway instance of the mob.
 *
 * <p>A few mobs need more than their base texture to look like themselves; {@link #build} adds
 * those layers by hand (Enderman eyes, Sheep wool, the Drowned's outer skin, the Slime's jelly,
 * the Mooshroom's mushroom; from Mutant Monsters, the Mutant Enderman's eyes and the Mutant Snow
 * Golem's jack o'lantern), the way the mob's own render layers draw them. Other mods' mobs work the
 * same way when their models are vanilla-style, with a {@code <mob id>#main} layer and a
 * {@code head} part. Mobs that are all head
 * (slimes, ghasts) are drawn whole, less a ghast's dangling tentacles. A strider's is its body, and
 * a fish's or bug's is the front third of it ({@link #cutBehind}).
 */
public final class MobHeadModels {

    /** Vanilla heads are 8 pixels across; every Mob Head is scaled so its largest side matches. */
    private static final float HEAD_SIZE = 0.5f;

    private static final ResourceLocation ENDERMAN_EYES = ResourceLocation.withDefaultNamespace("textures/entity/enderman/enderman_eyes.png");
    private static final ResourceLocation SHEEP_WOOL = ResourceLocation.withDefaultNamespace("textures/entity/sheep/sheep_fur.png");
    private static final ResourceLocation SLIME = ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");
    private static final ResourceLocation DROWNED_OUTER = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned_outer_layer.png");
    private static final ResourceLocation KOB_PATTERN = ResourceLocation.withDefaultNamespace("textures/entity/fish/tropical_a_pattern_1.png");

    // Mutant Monsters (its 26.x versions renamed the Mutant Enderman's eyes).
    private static final ResourceLocation[] MUTANT_ENDERMAN_EYES = {
            ResourceLocation.fromNamespaceAndPath("mutantmonsters", "textures/entity/mutant_enderman/eyes.png"),
            ResourceLocation.fromNamespaceAndPath("mutantmonsters", "textures/entity/mutant_enderman/mutant_enderman_eyes.png")};
    private static final ResourceLocation MUTANT_SNOW_GOLEM_PUMPKIN =
            ResourceLocation.fromNamespaceAndPath("mutantmonsters", "textures/entity/mutant_snow_golem/jack_o_lantern.png");
    private static final ResourceLocation MUTANT_SNOW_GOLEM_GLOW =
            ResourceLocation.fromNamespaceAndPath("mutantmonsters", "textures/entity/mutant_snow_golem/glow.png");
    private static final ModelLayerLocation MUTANT_SNOW_GOLEM_HEAD = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("mutantmonsters", "mutant_snow_golem_head"), "main");

    /** Other mods' mobs whose head is a different part of their model than {@code head}. */
    private static final Map<String, String> MODDED_HEAD_PARTS = Map.of(
            "netherexp:banshee", "body",      // a floating skull
            "netherexp:wisp", "body",
            "netherexp:ecto_slab", "body0"); // one slab of the stack it's built from

    /**
     * Other mods' mobs that glow: textures drawn full-bright over the head as their renderers'
     * glow layers draw them (the first of each list that exists).
     */
    private static final Map<String, List<ResourceLocation>> MODDED_GLOWS = Map.of(
            "netherexp:carcass", List.of(ResourceLocation.fromNamespaceAndPath("netherexp", "textures/entity/carcass/carcass_glow.png")),
            "netherexp:ecto_slab", List.of(ResourceLocation.fromNamespaceAndPath("netherexp", "textures/entity/ecto_slab/active_glow.png")),
            "netherexp:stampede", List.of(ResourceLocation.fromNamespaceAndPath("netherexp", "textures/entity/stampede/stampede_glow.png")),
            "netherexp:vessel", List.of(ResourceLocation.fromNamespaceAndPath("netherexp", "textures/entity/vessel_glow.png")));

    private static final int FULL_BRIGHT = 0xF000F0;

    /** A cut head's cubes thinner than this are fins or antennae: they stick out rather than count towards its size. */
    private static final float MIN_SIZED_THICKNESS = 2f;

    /** A corner of a {@link CutQuad}, in block units in the model's own space. */
    public record CutVertex(float x, float y, float z, float u, float v) {}

    /** One face of a head that's been cut. */
    public record CutQuad(CutVertex[] vertices, Vector3f normal) {}

    /**
     * One pass of a head: a model part drawn with a render type and tint (-1 = none), or, for a
     * head that's been cut ({@link #cutBehind}), the faces left of it.
     */
    public record Layer(ModelPart part, RenderType renderType, int tint, @Nullable List<CutQuad> cut) {
        public Layer(ModelPart part, RenderType renderType, int tint) {
            this(part, renderType, tint, null);
        }
    }

    /**
     * A ready-to-draw head: its layers, bottom first, and optionally the mushroom a Mooshroom
     * wears on its head. Its bounds are in the model's own space (block units, y down, facing
     * -z); {@link #submit} centres it, stands it on y = 0 and scales it to vanilla head size.
     * One that {@code glows} ignores the light around it, as a Glow Squid does.
     */
    public record Head(List<Layer> layers, @Nullable BlockState mushroom,
                       float scale, float centreX, float bottomY, float centreZ, boolean glows) {}

    private static final Map<EntityType<?>, Optional<Head>> CACHE = new HashMap<>();
    private static int nextDummyId = 1;

    private MobHeadModels() {}

    /** The head for {@code type}, or null if it can't be drawn (no level yet, no head part, ...). */
    @Nullable
    public static Head get(EntityType<?> type) {
        Optional<Head> cached = CACHE.get(type);
        if (cached != null) return cached.orElse(null);
        if (Minecraft.getInstance().level == null) return null; // try again once a world is loaded
        Optional<Head> built;
        try {
            built = Optional.ofNullable(build(type));
        } catch (RuntimeException e) {
            built = Optional.empty();
        }
        CACHE.put(type, built);
        return built.orElse(null);
    }

    /** Drops every cached head (models are rebaked on a resource reload). */
    public static void clear() {
        CACHE.clear();
    }

    /**
     * Draws {@code type}'s head with its base on y = 0, centred on x and z, facing -z — the same
     * space a vanilla skull model is drawn in after its block or item transform.
     */
    public static void submit(EntityType<?> type, PoseStack poseStack, MultiBufferSource buffers, int light) {
        submit(type, poseStack, buffers, light, -1);
    }

    /** As {@link #submit(EntityType, PoseStack, MultiBufferSource, int)}, every layer tinted {@code tint} (-1 = none). */
    public static void submit(EntityType<?> type, PoseStack poseStack, MultiBufferSource buffers, int worldLight, int tint) {
        Head head = get(type);
        if (head == null) return;
        int light = head.glows() ? FULL_BRIGHT : worldLight;
        poseStack.pushPose();
        poseStack.scale(head.scale(), head.scale(), head.scale());
        poseStack.translate(-head.centreX(), -head.bottomY(), -head.centreZ());
        for (Layer layer : head.layers()) {
            int colour = tint == -1 ? layer.tint() : layer.tint() == -1 ? tint : FastColor.ARGB32.multiply(layer.tint(), tint);
            VertexConsumer buffer = buffers.getBuffer(layer.renderType());
            if (layer.cut() != null) drawCut(layer.cut(), poseStack.last(), buffer, light, colour);
            else layer.part().render(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, colour);
        }
        if (head.mushroom() != null) {
            // Where MushroomCowMushroomLayer puts the mushroom on the head.
            head.layers().getFirst().part().translateAndRotate(poseStack);
            poseStack.translate(0f, -0.7f, -0.2f);
            poseStack.mulPose(Axis.YP.rotationDegrees(-78f));
            poseStack.scale(-1f, -1f, 1f);
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    head.mushroom(), poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        }
        poseStack.popPose();
    }

    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Head build(EntityType<?> type) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        ModelPart part = bakeHead(layerFor(id), headPartFor(id));
        if (part == null) return null;

        Entity dummy = type.create(mc.level);
        if (!(dummy instanceof LivingEntity living)) return null;
        dummy.setId(nextDummyId++); // never added to a level, which is what assigns IDs
        if (!(mc.getEntityRenderDispatcher().getRenderer(living) instanceof LivingEntityRenderer renderer)) return null;
        ResourceLocation texture = renderer.getTextureLocation(living);
        List<Layer> layers = new ArrayList<>();
        layers.add(new Layer(part, renderer.getModel().renderType(texture), -1));
        BlockState mushroom = null;
        ModelPart sizedBy = part;
        switch (id.getNamespace().equals("minecraft") ? id.getPath() : id.toString()) {
            case "enderman" -> layers.add(new Layer(part, RenderType.eyes(ENDERMAN_EYES), -1));
            case "sheep" -> {
                ModelPart wool = bakeHead(ModelLayers.SHEEP_FUR, "head");
                if (wool != null) layers.add(new Layer(wool, RenderType.entityCutout(SHEEP_WOOL),
                        living instanceof Sheep sheep ? Sheep.getColor(sheep.getColor()) : -1));
            }
            case "drowned" -> {
                ModelPart outer = bakeHead(ModelLayers.DROWNED_OUTER_LAYER, "head");
                if (outer != null) layers.add(new Layer(outer, RenderType.entityCutout(DROWNED_OUTER), -1));
            }
            case "slime" -> {
                ModelPart outer = bakeHead(ModelLayers.SLIME_OUTER, null);
                layers.add(new Layer(outer, RenderType.entityTranslucent(SLIME), -1));
                sizedBy = outer; // the jelly, not the core inside it
            }
            case "mooshroom" -> {
                if (living instanceof MushroomCow cow) mushroom = cow.getVariant().getBlockState();
            }
            case "tropical_fish" -> {
                // The one type of head stands for every pattern: a clownfish, the best known.
                layers.set(0, new Layer(part, layers.getFirst().renderType(), DyeColor.ORANGE.getTextureDiffuseColor()));
                ModelPart pattern = bakeHead(ModelLayers.TROPICAL_FISH_SMALL_PATTERN, null);
                if (pattern != null) layers.add(new Layer(pattern, RenderType.entityCutout(KOB_PATTERN),
                        DyeColor.WHITE.getTextureDiffuseColor()));
            }
            // Its face is on top of its head: the neck it hangs from tips it about 90° forward.
            case "mutantmonsters:mutant_creeper" -> part.xRot = (float) (Math.PI / 2);
            case "mutantmonsters:mutant_enderman" -> {
                ResourceLocation eyes = firstExisting(MUTANT_ENDERMAN_EYES);
                if (eyes != null) layers.add(new Layer(part, RenderType.eyes(eyes), -1));
            }
            case "mutantmonsters:mutant_snow_golem" -> {
                // Its jack o'lantern is a second model drawn over the head (JackOLanternLayer), whose
                // face glows on top of that.
                ModelPart pumpkin = bakeHead(MUTANT_SNOW_GOLEM_HEAD, "head");
                if (pumpkin != null) {
                    layers.add(new Layer(pumpkin, RenderType.entityCutoutNoCull(MUTANT_SNOW_GOLEM_PUMPKIN), -1));
                    sizedBy = pumpkin;
                }
                layers.add(new Layer(part, RenderType.eyes(MUTANT_SNOW_GOLEM_GLOW), -1));
            }
            default -> {
                List<ResourceLocation> glows = MODDED_GLOWS.get(id.toString());
                ResourceLocation glow = glows == null ? null : firstExisting(glows.toArray(ResourceLocation[]::new));
                if (glow != null) layers.add(new Layer(part, RenderType.eyes(glow), -1));
            }
        }

        // Size the head by its own solid cubes, not its children or flat planes: guardian spikes,
        // warden tendrils and creaking branches would otherwise shrink the head itself to a speck.
        // They stick out instead, as the Ender Dragon head's horns do. A head part with no such
        // cubes uses them all.
        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        Float cut = cutFor(id);
        if (cut != null) {
            layers.replaceAll(layer -> new Layer(layer.part(), layer.renderType(), layer.tint(),
                    cutBehind(layer.part(), cut, min, max)));
        } else if (!bounds(sizedBy, true, min, max)) {
            bounds(sizedBy, false, min, max);
        }
        float size = Math.max(max[0] - min[0], Math.max(max[1] - min[1], max[2] - min[2]));
        if (!(size > 0)) return null;
        return new Head(List.copyOf(layers), mushroom, HEAD_SIZE / size,
                (min[0] + max[0]) / 2, max[1], (min[2] + max[2]) / 2, // y points down: max y is the base
                id.equals(ResourceLocation.withDefaultNamespace("glow_squid")));
    }

    /** The model layer a mob's head comes from: its own, except where it borrows another mob's. */
    private static ModelLayerLocation layerFor(ResourceLocation id) {
        if (!id.getNamespace().equals("minecraft")) return new ModelLayerLocation(id, "main");
        return switch (id.getPath()) {
            case "pufferfish" -> ModelLayers.PUFFERFISH_BIG; // puffed up: its small form is barely there
            case "tropical_fish" -> ModelLayers.TROPICAL_FISH_SMALL;
            default -> new ModelLayerLocation(id, "main");
        };
    }

    /**
     * The model part that is the mob's head, or null for the whole model: slimes are all head, and
     * so is a ghast's, squid's or strider's body. Fish and bugs are whole until {@link #cutBehind} is done.
     */
    @Nullable
    private static String headPartFor(ResourceLocation id) {
        if (!id.getNamespace().equals("minecraft")) return MODDED_HEAD_PARTS.getOrDefault(id.toString(), "head");
        return switch (id.getPath()) {
            case "ghast", "squid", "glow_squid", "strider" -> "body";
            case "slime", "magma_cube", "bee", "cod", "endermite", "pufferfish", "salmon", "silverfish",
                 "tadpole", "tropical_fish" -> null;
            default -> "head";
        };
    }

    /**
     * Where a fish's or bug's head ends: the model z (in pixels; they face -z) about a third of
     * the way along its body, or null for a mob that isn't cut.
     */
    @Nullable
    private static Float cutFor(ResourceLocation id) {
        if (!id.getNamespace().equals("minecraft")) return null;
        return switch (id.getPath()) {
            case "cod", "tadpole" -> 0f;
            case "bee" -> -2f;
            case "salmon" -> 3.2f;
            case "endermite" -> -1.5f;
            case "silverfish" -> 1f;
            case "pufferfish", "tropical_fish" -> -1f;
            default -> null;
        };
    }

    /**
     * The faces of {@code root} in front of {@code cutZ} (pixels). A cube across it loses its back:
     * the faces along it are shortened (with their textures, so nothing is squashed) and its back
     * face moves up to the cut to close it. A cube wholly behind it is dropped. Grows {@code min} /
     * {@code max} (block units) to what's left, not counting fins.
     *
     * <p>1.21.1's model faces can't be reached from outside their package, so each cube is read back
     * by having it draw itself into a {@link FaceCollector}, and what's left is drawn by
     * {@link #drawCut}.
     */
    private static List<CutQuad> cutBehind(ModelPart root, float cutZ, float[] min, float[] max) {
        float cut = cutZ / 16f;
        List<CutQuad> kept = new ArrayList<>();
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (path.endsWith("_wing")) return; // a bee's start just behind its cut, and would leave a sliver each side
            FaceCollector faces = new FaceCollector();
            cube.compile(pose, faces, 0, 0, -1);
            boolean crossesCut = faces.quads.stream()
                    .anyMatch(quad -> java.util.Arrays.stream(quad.vertices()).anyMatch(vertex -> vertex.z() < cut));
            if (!crossesCut) return;
            boolean sized = !flat(cube) && Math.min(cube.maxX - cube.minX, cube.maxY - cube.minY) >= MIN_SIZED_THICKNESS;
            for (CutQuad face : faces.quads) {
                CutQuad shortened = shortened(face, cut);
                kept.add(shortened);
                if (!sized) continue;
                for (CutVertex vertex : shortened.vertices()) {
                    min[0] = Math.min(min[0], vertex.x()); max[0] = Math.max(max[0], vertex.x());
                    min[1] = Math.min(min[1], vertex.y()); max[1] = Math.max(max[1], vertex.y());
                    min[2] = Math.min(min[2], vertex.z()); max[2] = Math.max(max[2], vertex.z());
                }
            }
        });
        return List.copyOf(kept);
    }

    /** {@code quad} with every corner behind {@code cut} brought up to it. */
    private static CutQuad shortened(CutQuad quad, float cut) {
        CutVertex[] vertices = quad.vertices().clone();
        for (int i = 0; i < vertices.length; i++) {
            CutVertex vertex = vertices[i];
            if (vertex.z() <= cut) continue;
            float u = vertex.u(), v = vertex.v();
            // A face along the cut keeps its texture in place: the corner's u and v slide with it.
            for (CutVertex front : quad.vertices()) {
                if (front.z() < cut && Math.abs(front.x() - vertex.x()) < 1e-4f && Math.abs(front.y() - vertex.y()) < 1e-4f) {
                    float t = (cut - front.z()) / (vertex.z() - front.z());
                    u = front.u() + (vertex.u() - front.u()) * t;
                    v = front.v() + (vertex.v() - front.v()) * t;
                }
            }
            vertices[i] = new CutVertex(vertex.x(), vertex.y(), cut, u, v);
        }
        return new CutQuad(vertices, quad.normal());
    }

    private static void drawCut(List<CutQuad> quads, PoseStack.Pose pose, VertexConsumer buffer, int light, int colour) {
        Vector3f position = new Vector3f();
        Vector3f normal = new Vector3f();
        for (CutQuad quad : quads) {
            pose.transformNormal(quad.normal(), normal);
            for (CutVertex vertex : quad.vertices()) {
                pose.pose().transformPosition(vertex.x(), vertex.y(), vertex.z(), position);
                buffer.addVertex(position.x, position.y, position.z, colour, vertex.u(), vertex.v(),
                        OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
        }
    }

    /** Takes down the faces a cube draws into it. */
    private static final class FaceCollector implements VertexConsumer {
        private final List<CutQuad> quads = new ArrayList<>();
        private final CutVertex[] pending = new CutVertex[4];
        private int count;

        @Override
        public void addVertex(float x, float y, float z, int colour, float u, float v, int overlay, int light,
                              float normalX, float normalY, float normalZ) {
            pending[count++] = new CutVertex(x, y, z, u, v);
            if (count == pending.length) {
                quads.add(new CutQuad(pending.clone(), new Vector3f(normalX, normalY, normalZ)));
                count = 0;
            }
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }

    /** The first of {@code textures} the loaded resource packs have, or null. */
    @Nullable
    private static ResourceLocation firstExisting(ResourceLocation... textures) {
        for (ResourceLocation texture : textures) {
            if (Minecraft.getInstance().getResourceManager().getResource(texture).isPresent()) return texture;
        }
        return null;
    }

    /**
     * A fresh copy of {@code partName} (null = the whole model) baked from {@code layer}, or null
     * if the layer has no such part. Ghast and squid tentacles are hidden: a head shouldn't dangle.
     */
    @Nullable
    private static ModelPart bakeHead(ModelLayerLocation layer, @Nullable String partName) {
        ModelPart root;
        try {
            root = Minecraft.getInstance().getEntityModels().bakeLayer(layer);
        } catch (IllegalArgumentException e) {
            return null; // no such layer: another mod's mob drawn some other way, or a renamed layer
        }
        for (int i = 0; ; i++) {
            ModelPart tentacle = find(root, "tentacle" + i);
            if (tentacle == null) break;
            tentacle.visible = false;
        }
        return partName == null ? root : find(root, partName);
    }

    /** The part named {@code name} anywhere under {@code root}, or null. */
    @Nullable
    private static ModelPart find(ModelPart root, String name) {
        return root.getAllParts().filter(p -> p.hasChild(name)).findFirst().map(p -> p.getChild(name)).orElse(null);
    }

    /**
     * Grows {@code min} / {@code max} (block units, the head's own pose applied) to the cubes of
     * {@code part} — only its own solid ones if {@code ownOnly}, else all of them. Returns whether any
     * cube was found.
     */
    private static boolean bounds(ModelPart part, boolean ownOnly, float[] min, float[] max) {
        boolean[] found = {false};
        Vector3f corner = new Vector3f();
        part.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (ownOnly && (!path.isEmpty() || flat(cube))) return;
            if (path.contains("tentacle")) return; // hidden, see bakeHead
            found[0] = true;
            for (int c = 0; c < 8; c++) {
                corner.set(((c & 1) == 0 ? cube.minX : cube.maxX) / 16f,
                        ((c & 2) == 0 ? cube.minY : cube.maxY) / 16f,
                        ((c & 4) == 0 ? cube.minZ : cube.maxZ) / 16f);
                pose.pose().transformPosition(corner);
                min[0] = Math.min(min[0], corner.x); min[1] = Math.min(min[1], corner.y); min[2] = Math.min(min[2], corner.z);
                max[0] = Math.max(max[0], corner.x); max[1] = Math.max(max[1], corner.y); max[2] = Math.max(max[2], corner.z);
            }
        });
        return found[0];
    }

    /** A zero-thickness plane (branches, flat ears). */
    private static boolean flat(ModelPart.Cube cube) {
        return cube.minX == cube.maxX || cube.minY == cube.maxY || cube.minZ == cube.maxZ;
    }
}
