package net.bobofraggins.mobfarmingsupplies.mobhead;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jetbrains.annotations.Nullable;

/**
 * Which mobs have a head, and the head item for each: vanilla's own head items where vanilla has
 * one, a player's own head for players, another mod's own head item where it has one for its mob,
 * and this mod's Mob Head (drawn from the mob's own model; see {@code MobHeadModels}) for
 * {@link #modHeads()}.
 */
public final class MobHeads {

    /** Mobs with a vanilla head item. */
    private static final Map<EntityType<?>, Item> VANILLA_HEADS = Map.of(
            EntityTypes.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityTypes.SKELETON, Items.SKELETON_SKULL,
            EntityTypes.CREEPER, Items.CREEPER_HEAD,
            EntityTypes.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL,
            EntityTypes.PIGLIN, Items.PIGLIN_HEAD,
            EntityTypes.GIANT, Items.ZOMBIE_HEAD,
            EntityTypes.ENDER_DRAGON, Items.DRAGON_HEAD);

    /**
     * Mobs given a Mob Head by this mod: those whose model has a head part that looks right drawn
     * on its own (with a few extra layers for some; see {@code MobHeadModels}). Ids, so a mob missing
     * from a version is skipped. Kept in alphabetical order, which is the order they're listed in
     * the creative tab and JEI.
     */
    private static final List<String> MOD_HEAD_IDS = List.of(
            "allay", "armadillo", "axolotl", "bat", "bee", "blaze", "bogged", "breeze", "camel",
            "camel_husk", "cat", "cave_spider", "chicken", "cod", "copper_golem", "cow", "creaking",
            "dolphin", "donkey", "drowned", "elder_guardian", "enderman", "endermite", "evoker", "fox", "frog", "frostbite",
            "ghast", "glow_squid", "goat", "guardian", "happy_ghast", "hoglin", "horse", "husk", "illusioner",
            "iron_golem", "llama", "magma_cube", "mooshroom", "mule", "nautilus", "ocelot", "panda", "parched",
            "parrot", "phantom", "pig", "piglin_brute", "pillager", "polar_bear", "pufferfish", "rabbit",
            "ravager", "salmon", "sheep", "shulker", "silverfish", "skeleton_horse", "slime", "sniffer", "snow_golem", "spider",
            "squid", "stray", "strider", "sulfur_cube", "tadpole", "trader_llama", "tropical_fish", "turtle", "vex", "villager",
            "vindicator", "wandering_trader", "warden",
            "witch", "wolf", "zoglin", "zombie_horse", "zombie_nautilus", "zombie_villager", "zombified_piglin");

    /**
     * Mobs from other mods given a Mob Head the same way, as full ids: those whose models have a
     * {@code head} part. Skipped when their mod isn't installed. Listed after the vanilla ones.
     */
    private static final List<String> MODDED_HEAD_IDS = List.of(
            "ecologics:coconut_crab", "ecologics:penguin", "ecologics:squirrel",
            "mutantmonsters:creeper_minion", "mutantmonsters:mutant_creeper", "mutantmonsters:mutant_enderman",
            "mutantmonsters:mutant_snow_golem", "mutantmonsters:mutant_zombie", "mutantmonsters:spider_pig",
            "netherexp:apparition", "netherexp:banshee", "netherexp:carcass", "netherexp:ecto_slab",
            "netherexp:stampede", "netherexp:vessel", "netherexp:wisp");

    /** Mobs from other mods whose own mod has a head item for them: they drop that one instead. */
    private static final Map<String, String> MODDED_OWN_HEADS = Map.ofEntries(
            Map.entry("iceandfire:amphithere", "iceandfire:amphithere_skull"),
            Map.entry("iceandfire:cockatrice", "iceandfire:cockatrice_skull"),
            Map.entry("iceandfire:cyclops", "iceandfire:cyclops_skull"),
            Map.entry("iceandfire:gorgon", "iceandfire:gorgon_head"),
            Map.entry("iceandfire:hippogryph", "iceandfire:hippogryph_skull"),
            Map.entry("iceandfire:hydra", "iceandfire:hydra_skull"),
            Map.entry("iceandfire:sea_serpent", "iceandfire:seaserpent_skull"),
            Map.entry("iceandfire:stymphalian_bird", "iceandfire:stymphalian_skull"),
            Map.entry("iceandfire:troll", "iceandfire:troll_skull"),
            Map.entry("mutantmonsters:mutant_skeleton", "mutantmonsters:mutant_skeleton_skull"));

    @Nullable private static List<EntityType<?>> modHeads;

    /**
     * The entity types in {@link #MOD_HEAD_IDS} and {@link #MODDED_HEAD_IDS} that exist, in that
     * order. Worked out on first use rather than when the class loads, which could be before other
     * mods' mobs are registered.
     */
    public static List<EntityType<?>> modHeads() {
        if (modHeads == null) {
            modHeads = java.util.stream.Stream.concat(
                            MOD_HEAD_IDS.stream().map(Identifier::withDefaultNamespace),
                            MODDED_HEAD_IDS.stream().map(Identifier::parse))
                    .map(BuiltInRegistries.ENTITY_TYPE::getOptional)
                    .flatMap(Optional::stream)
                    .<EntityType<?>>map(t -> t)
                    .toList();
        }
        return modHeads;
    }

    /** The head items other mods have for their own mobs (see {@link #MODDED_OWN_HEADS}) that exist. */
    private static Optional<Item> ownHead(EntityType<?> type) {
        String head = MODDED_OWN_HEADS.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        return head == null ? Optional.empty()
                : BuiltInRegistries.ITEM.getOptional(Identifier.parse(head)).filter(item -> item != Items.AIR);
    }

    private MobHeads() {}

    /** A Mob Head item for {@code type}. */
    public static ItemStack modHead(EntityType<?> type) {
        ItemStack stack = new ItemStack(Registration.MOB_HEAD_ITEM.get());
        stack.set(Registration.MOB_HEAD_TYPE.get(), type);
        return stack;
    }

    /** The head {@code entity} drops when beheaded, or empty if it has none (babies have none). */
    public static ItemStack headFor(LivingEntity entity) {
        if (entity instanceof Player player) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(net.minecraft.core.component.DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
            return head;
        }
        if (entity.isBaby()) return ItemStack.EMPTY;
        Item vanilla = VANILLA_HEADS.get(entity.getType());
        if (vanilla != null) return new ItemStack(vanilla);
        Optional<Item> own = ownHead(entity.getType());
        if (own.isPresent()) return new ItemStack(own.get());
        return modHeads().contains(entity.getType()) ? modHead(entity.getType()) : ItemStack.EMPTY;
    }

    /**
     * Every head Beheading can drop: the vanilla mob heads, a player head, every Mob Head and the
     * other mods' own heads it drops.
     */
    public static List<ItemStack> allHeads() {
        List<ItemStack> heads = new java.util.ArrayList<>();
        for (Item item : List.of(Items.ZOMBIE_HEAD, Items.SKELETON_SKULL, Items.WITHER_SKELETON_SKULL,
                Items.CREEPER_HEAD, Items.PIGLIN_HEAD, Items.DRAGON_HEAD, Items.PLAYER_HEAD)) {
            heads.add(new ItemStack(item));
        }
        for (EntityType<?> type : modHeads()) heads.add(modHead(type));
        for (String head : MODDED_OWN_HEADS.values().stream().sorted().toList()) {
            BuiltInRegistries.ITEM.getOptional(Identifier.parse(head))
                    .filter(item -> item != Items.AIR).ifPresent(item -> heads.add(new ItemStack(item)));
        }
        return heads;
    }
}
