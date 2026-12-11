package net.bobofraggins.mobfarmingsupplies.register;

import dev.architectury.platform.Platform;
import dev.architectury.registry.registries.RegistrySupplier;
import net.bobofraggins.mobfarmingsupplies.dna.DnaSamplePackItem;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.bobofraggins.mobfarmingsupplies.loot.ChestLootTables;

/**
 * Registers optional DNA Booster Pack items that are only present when the
 * matching third-party mod is loaded.
 *
 * <p>Each pack field is {@code null} when its mod is absent, so callers must
 * null-check before using it (e.g. in the creative tab).
 *
 * <p>{@link #register()} must be called before {@link Registration#register()}
 * fires so entries are included in the DeferredRegister submission.
 */
public final class ModCompatRegistration {

    private ModCompatRegistration() {}

    // ── Registered item handles (null when the mod is absent) ────────────────────

    @Nullable public static RegistrySupplier<DnaSamplePackItem> DNA_BOOSTER_AQUACULTURE;
    @Nullable public static RegistrySupplier<DnaSamplePackItem> DNA_BOOSTER_AETHER_PASSIVE;
    @Nullable public static RegistrySupplier<DnaSamplePackItem> DNA_BOOSTER_AETHER_HOSTILE;
    @Nullable public static RegistrySupplier<DnaSamplePackItem> DNA_BOOSTER_EVILCRAFT;
    @Nullable public static RegistrySupplier<DnaSamplePackItem> DNA_BOOSTER_MUTANT_MONSTERS;
    @Nullable public static RegistrySupplier<DnaSamplePackItem> DNA_BOOSTER_ANTARCHY;

    // ── Mob pools ─────────────────────────────────────────────────────────────────

    private static final List<String> AQUACULTURE_MOBS = List.of(
            "aquaculture:arapaima", "aquaculture:arrau_turtle", "aquaculture:atlantic_cod",
            "aquaculture:atlantic_halibut", "aquaculture:atlantic_herring", "aquaculture:bayad",
            "aquaculture:blackfish", "aquaculture:bluegill", "aquaculture:boulti",
            "aquaculture:box_turtle", "aquaculture:brown_shrooma", "aquaculture:brown_trout",
            "aquaculture:capitaine", "aquaculture:carp", "aquaculture:catfish",
            "aquaculture:gar", "aquaculture:jellyfish", "aquaculture:largemouth_bass",
            "aquaculture:minnow", "aquaculture:muskellunge", "aquaculture:pacific_halibut",
            "aquaculture:perch", "aquaculture:pink_salmon", "aquaculture:piranha",
            "aquaculture:pollock", "aquaculture:rainbow_trout", "aquaculture:red_grouper",
            "aquaculture:red_shrooma", "aquaculture:smallmouth_bass",
            "aquaculture:starshell_turtle", "aquaculture:synodontis",
            "aquaculture:tambaqui", "aquaculture:tuna"
    );

    private static final List<String> AETHER_PASSIVE_MOBS = List.of(
            "aether_ii:flying_cow", "aether_ii:phyg", "aether_ii:sheepuff",
            "aether_ii:arctic_kirrid", "aether_ii:highfields_kirrid", "aether_ii:magnetic_kirrid",
            "aether_ii:arctic_burrukai", "aether_ii:highfields_burrukai", "aether_ii:magnetic_burrukai",
            "aether_ii:arctic_taegore", "aether_ii:highfields_taegore", "aether_ii:magnetic_taegore"
    );

    private static final List<String> AETHER_HOSTILE_MOBS = List.of(
            "aether_ii:aechor_plant", "aether_ii:carrion_sprout", "aether_ii:cockatrice",
            "aether_ii:blue_swet", "aether_ii:golden_swet", "aether_ii:skephid",
            "aether_ii:tempest", "aether_ii:zephyr"
    );

    private static final List<String> EVILCRAFT_MOBS = List.of(
            "evilcraft:poisonous_libelle", "evilcraft:werewolf"
    );

    // The same ids in every Mutant Monsters version (1.21.1 through 26.x).
    private static final List<String> MUTANT_MONSTERS_MOBS = List.of(
            "mutantmonsters:mutant_creeper", "mutantmonsters:mutant_enderman",
            "mutantmonsters:mutant_skeleton", "mutantmonsters:mutant_snow_golem",
            "mutantmonsters:mutant_zombie", "mutantmonsters:spider_pig",
            "mutantmonsters:creeper_minion"
    );

    // Antarchy's mobs that have loot, minus its bosses (King, Queen, Kraken, Alpha Mantis, Brutalfly,
    // Emperor Scorpion, Hercules Beetle, Toreterror, Basilisk, Nightmare: boss bars or its boss tags).
    // The same ids from Antarchy 2.4.7 through 2.5.2, on 1.21.1 and 26.x.
    private static final List<String> ANTARCHY_MOBS = List.of(
            "antarchy:apple_cow", "antarchy:golden_apple_cow", "antarchy:enchanted_golden_apple_cow",
            "antarchy:bed_bug", "antarchy:cheep", "antarchy:crawling_blight", "antarchy:flytrap",
            "antarchy:jerry", "antarchy:lucid", "antarchy:manticore", "antarchy:mantis",
            "antarchy:molevore", "antarchy:moleworm", "antarchy:octopus_bomb", "antarchy:ouranwood_deer",
            "antarchy:skulking_fright", "antarchy:spit_bug", "antarchy:springbug", "antarchy:stink_bug",
            "antarchy:stratoshark", "antarchy:vortex", "antarchy:worm"
    );

    // ── Table-driven packs ───────────────────────────────────────────────────────

    /**
     * A booster pack for another mod's mobs: registered as {@code dna_booster_pack_<name>} when
     * {@code modId} is loaded, found in {@code chests} at the rare-tier chance (NeoForge reads the
     * matching {@code loot_modifiers/dna_booster_pack_<name>.json}; Fabric reads this). Mob ids
     * are the same across each mod's forks and versions; ones missing from a version are skipped.
     */
    public record BoosterPack(String modId, String name, List<String> mobs, Set<String> chests) {}

    private static Set<String> union(Set<String> a, Set<String> b) {
        return Set.copyOf(Stream.concat(a.stream(), b.stream()).toList());
    }

    /** Vanilla's Nether chests (no End city). */
    private static final Set<String> NETHER_CHESTS = Set.of(
            "minecraft:chests/nether_bridge", "minecraft:chests/bastion_bridge",
            "minecraft:chests/bastion_hoglin_stable", "minecraft:chests/bastion_other",
            "minecraft:chests/bastion_treasure");

    public static final List<BoosterPack> PACKS = List.of(
            // Jaden's Nether Expansion: its mobs with loot. All hostile, so one pack. Nether chests,
            // including its own Nether structures'.
            new BoosterPack("netherexp", "nether_expansion",
                    List.of("netherexp:apparition", "netherexp:banshee", "netherexp:ecto_slab", "netherexp:vessel"),
                    union(NETHER_CHESTS, Set.of("netherexp:chests/chapel", "netherexp:chests/sanctum_food",
                            "netherexp:chests/sanctum_supply"))),
            // Ice and Fire (Community Edition and the original): its mobs with loot, less its bosses
            // (dragons, Sea Serpent, Cyclops, Hydra, Gorgon, Dread Lich, Dread Queen; see
            // no_dna_sampling). Found in its own non-dragon structures' chests and Overworld chests.
            new BoosterPack("iceandfire", "ice_and_fire_passive",
                    List.of("iceandfire:amphithere", "iceandfire:hippocampus", "iceandfire:hippogryph",
                            "iceandfire:pixie"),
                    union(ChestLootTables.OVERWORLD_CHESTS, ChestLootTables.ICE_AND_FIRE_CHESTS)),
            new BoosterPack("iceandfire", "ice_and_fire_hostile",
                    List.of("iceandfire:cockatrice", "iceandfire:deathworm", "iceandfire:dread_beast",
                            "iceandfire:dread_ghoul", "iceandfire:dread_knight", "iceandfire:dread_scuttler",
                            "iceandfire:dread_thrall", "iceandfire:ghost", "iceandfire:siren",
                            "iceandfire:stymphalian_bird", "iceandfire:troll"),
                    union(ChestLootTables.OVERWORLD_CHESTS, ChestLootTables.ICE_AND_FIRE_CHESTS)),
            // Alex's Mobs (all its forks): its mobs with loot, by spawn category, less its boss
            // (Void Worm), Warped Mosco and giants (Cachalot Whale, Laviathan, Giant Squid, Bone
            // Serpent); see no_dna_sampling. It has no chests of its own: Overworld chests.
            new BoosterPack("alexsmobs", "alexs_mobs_passive", List.of(
                    "alexsmobs:bald_eagle", "alexsmobs:banana_slug", "alexsmobs:bison",
                    "alexsmobs:blobfish", "alexsmobs:blue_jay", "alexsmobs:bunfungus", "alexsmobs:catfish",
                    "alexsmobs:cockroach", "alexsmobs:comb_jelly", "alexsmobs:cosmaw",
                    "alexsmobs:cosmic_cod", "alexsmobs:crocodile", "alexsmobs:crow", "alexsmobs:emu",
                    "alexsmobs:enderiophage", "alexsmobs:flutter", "alexsmobs:fly",
                    "alexsmobs:flying_fish", "alexsmobs:froststalker", "alexsmobs:gazelle",
                    "alexsmobs:grizzly_bear", "alexsmobs:kangaroo", "alexsmobs:lobster",
                    "alexsmobs:mimic_octopus", "alexsmobs:moose", "alexsmobs:mudskipper",
                    "alexsmobs:potoo", "alexsmobs:raccoon", "alexsmobs:rattlesnake",
                    "alexsmobs:roadrunner", "alexsmobs:seagull", "alexsmobs:shoebill",
                    "alexsmobs:tarantula_hawk", "alexsmobs:toucan", "alexsmobs:tusklin",
                    "alexsmobs:warped_toad"),
                    ChestLootTables.OVERWORLD_CHESTS),
            new BoosterPack("alexsmobs", "alexs_mobs_hostile", List.of(
                    "alexsmobs:centipede_head", "alexsmobs:crimson_mosquito", "alexsmobs:dropbear",
                    "alexsmobs:farseer", "alexsmobs:guster", "alexsmobs:mimicube", "alexsmobs:murmur",
                    "alexsmobs:rocky_roller", "alexsmobs:skelewag", "alexsmobs:skreecher",
                    "alexsmobs:soul_vulture", "alexsmobs:straddler"),
                    ChestLootTables.OVERWORLD_CHESTS),
            // Alex's Caves (all its forks): one pack per cave biome, of its mobs with loot that live
            // there (spawning or in its structures), found in that biome's ruins and cabins. Less
            // its bosses and giants (Luxtructosaurus, Tremorzilla, Atlatitan, Hullbreaker, Forsaken).
            new BoosterPack("alexscaves", "alexs_caves_magnetic", List.of(
                    "alexscaves:teletor", "alexscaves:boundroid", "alexscaves:ferrouslime",
                    "alexscaves:notor"),
                    Set.of("alexscaves:chests/magnetic_ruins", "alexscaves:chests/underground_cabin_magnetic_caves")),
            new BoosterPack("alexscaves", "alexs_caves_primordial", List.of(
                    "alexscaves:grottoceratops", "alexscaves:relicheirus", "alexscaves:tremorsaurus",
                    "alexscaves:trilocaris"),
                    Set.of("alexscaves:chests/caveman_house", "alexscaves:chests/underground_cabin_primordial_caves")),
            new BoosterPack("alexscaves", "alexs_caves_toxic", List.of(
                    "alexscaves:brainiac", "alexscaves:gammaroach", "alexscaves:nucleeper",
                    "alexscaves:radgill", "alexscaves:raycat"),
                    Set.of("alexscaves:chests/toxic_ruins", "alexscaves:chests/underground_cabin_toxic_caves")),
            new BoosterPack("alexscaves", "alexs_caves_abyssal", List.of(
                    "alexscaves:gossamer_worm", "alexscaves:lanternfish", "alexscaves:sea_pig",
                    "alexscaves:tripodfish", "alexscaves:mine_guardian"),
                    Set.of("alexscaves:chests/abyssal_ruins", "alexscaves:chests/underground_cabin_abyssal_chasm")),
            new BoosterPack("alexscaves", "alexs_caves_forlorn", List.of(
                    "alexscaves:corrodent", "alexscaves:gloomoth", "alexscaves:underzealot",
                    "alexscaves:vesper", "alexscaves:watcher"),
                    Set.of("alexscaves:chests/forlorn_ruins", "alexscaves:chests/underground_cabin_forlorn_hollows")),
            new BoosterPack("alexscaves", "alexs_caves_candy", List.of(
                    "alexscaves:candicorn", "alexscaves:caniac", "alexscaves:caramel_cube",
                    "alexscaves:gingerbread_man", "alexscaves:gum_worm", "alexscaves:gumbeeper",
                    "alexscaves:gummy_bear", "alexscaves:licowitch", "alexscaves:sweetish_fish"),
                    Set.of("alexscaves:chests/gingerbread_town", "alexscaves:chests/licowitch_tower", "alexscaves:chests/licowitch_tower_secret", "alexscaves:chests/underground_cabin_candy_cavity")));

    /** The {@link #PACKS} registered (their mods are loaded), by pack. */
    public static final Map<BoosterPack, RegistrySupplier<DnaSamplePackItem>> REGISTERED = new LinkedHashMap<>();

    /** Every booster pack registered, the older named ones first: for the creative tab and JEI. */
    public static List<RegistrySupplier<DnaSamplePackItem>> allPacks() {
        List<RegistrySupplier<DnaSamplePackItem>> all = new ArrayList<>();
        for (RegistrySupplier<DnaSamplePackItem> pack : java.util.Arrays.asList(DNA_BOOSTER_AQUACULTURE,
                DNA_BOOSTER_AETHER_PASSIVE, DNA_BOOSTER_AETHER_HOSTILE, DNA_BOOSTER_EVILCRAFT,
                DNA_BOOSTER_MUTANT_MONSTERS, DNA_BOOSTER_ANTARCHY)) {
            if (pack != null) all.add(pack);
        }
        all.addAll(REGISTERED.values());
        return all;
    }

    // ── Registration ──────────────────────────────────────────────────────────────

    private static boolean registered;

    /**
     * Registers every third-party booster pack whose mod is loaded, in {@link #allPacks()} order.
     * Called from {@link Registration}'s static initializer right after {@code DNA_SAMPLE_WRONG},
     * so the packs follow it in the item registry.
     */
    public static void register() {
        if (registered) return;
        registered = true;

        if (Platform.isModLoaded("aquaculture")) {
            DNA_BOOSTER_AQUACULTURE = Registration.ITEMS.register(
                    "dna_booster_pack_aquaculture",
                    () -> new DnaSamplePackItem(new Item.Properties()
                            .setId(Registration.itemKey("dna_booster_pack_aquaculture"))
                            .stacksTo(1), () -> AQUACULTURE_MOBS));
        }

        if (Platform.isModLoaded("aether_ii")) {
            DNA_BOOSTER_AETHER_PASSIVE = Registration.ITEMS.register(
                    "dna_booster_pack_aether_passive",
                    () -> new DnaSamplePackItem(new Item.Properties()
                            .setId(Registration.itemKey("dna_booster_pack_aether_passive"))
                            .stacksTo(1), () -> AETHER_PASSIVE_MOBS));
            DNA_BOOSTER_AETHER_HOSTILE = Registration.ITEMS.register(
                    "dna_booster_pack_aether_hostile",
                    () -> new DnaSamplePackItem(new Item.Properties()
                            .setId(Registration.itemKey("dna_booster_pack_aether_hostile"))
                            .stacksTo(1), () -> AETHER_HOSTILE_MOBS));
        }

        if (Platform.isModLoaded("evilcraft")) {
            DNA_BOOSTER_EVILCRAFT = Registration.ITEMS.register(
                    "dna_booster_pack_evilcraft",
                    () -> new DnaSamplePackItem(new Item.Properties()
                            .setId(Registration.itemKey("dna_booster_pack_evilcraft"))
                            .stacksTo(1), () -> EVILCRAFT_MOBS));
        }

        if (Platform.isModLoaded("mutantmonsters")) {
            DNA_BOOSTER_MUTANT_MONSTERS = Registration.ITEMS.register(
                    "dna_booster_pack_mutant_monsters",
                    () -> new DnaSamplePackItem(new Item.Properties()
                            .setId(Registration.itemKey("dna_booster_pack_mutant_monsters"))
                            .stacksTo(1), () -> MUTANT_MONSTERS_MOBS));
        }

        if (Platform.isModLoaded("antarchy")) {
            DNA_BOOSTER_ANTARCHY = Registration.ITEMS.register(
                    "dna_booster_pack_antarchy",
                    () -> new DnaSamplePackItem(new Item.Properties()
                            .setId(Registration.itemKey("dna_booster_pack_antarchy"))
                            .stacksTo(1), () -> ANTARCHY_MOBS));
        }

        for (BoosterPack pack : PACKS) {
            if (!Platform.isModLoaded(pack.modId())) continue;
            String id = "dna_booster_pack_" + pack.name();
            REGISTERED.put(pack, Registration.ITEMS.register(id,
                    () -> new DnaSamplePackItem(new Item.Properties().setId(Registration.itemKey(id)).stacksTo(1), pack::mobs)));
        }
    }
}
