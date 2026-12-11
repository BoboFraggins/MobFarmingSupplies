package net.bobofraggins.mobfarmingsupplies.loot;

import java.util.Set;

/**
 * Shared sets of vanilla chest loot table IDs used to classify chests into
 * "common" (overworld dungeons/structures) and "rare" (nether/end structures)
 * tiers for DNA sample/booster pack chest-loot chances.
 */
public final class ChestLootTables {

    private ChestLootTables() {}

    public static final Set<String> OVERWORLD_CHESTS = Set.of(
            "minecraft:chests/simple_dungeon",
            "minecraft:chests/abandoned_mineshaft",
            "minecraft:chests/pillager_outpost",
            "minecraft:chests/woodland_mansion",
            "minecraft:chests/jungle_temple",
            "minecraft:chests/desert_pyramid",
            "minecraft:chests/stronghold_corridor",
            "minecraft:chests/stronghold_library",
            "minecraft:chests/stronghold_crossing",
            "minecraft:chests/ancient_city",
            "minecraft:chests/trial_chambers/reward",
            "minecraft:chests/trial_chambers/reward_rare",
            "minecraft:chests/ruined_portal",
            "minecraft:chests/igloo_chest",
            "minecraft:chests/shipwreck_treasure"
    );

    /** Village house chests — mostly food (bread, apples, potatoes, ...). */
    public static final Set<String> VILLAGE_HOUSE_CHESTS = Set.of(
            "minecraft:chests/village/village_plains_house",
            "minecraft:chests/village/village_desert_house",
            "minecraft:chests/village/village_savanna_house",
            "minecraft:chests/village/village_snowy_house",
            "minecraft:chests/village/village_taiga_house"
    );

    /** Ice and Fire's own chests, less its dragons' caves and roosts. */
    public static final Set<String> ICE_AND_FIRE_CHESTS = Set.of(
            "iceandfire:chest/graveyard",
            "iceandfire:chest/mausoleum_chest",
            "iceandfire:chest/cyclops_cave",
            "iceandfire:chest/hydra_cave",
            "iceandfire:chest/village_scribe"
    );

    public static final Set<String> NETHER_END_CHESTS = Set.of(
            "minecraft:chests/nether_bridge",
            "minecraft:chests/bastion_bridge",
            "minecraft:chests/bastion_hoglin_stable",
            "minecraft:chests/bastion_other",
            "minecraft:chests/bastion_treasure",
            "minecraft:chests/end_city_treasure"
    );
}
