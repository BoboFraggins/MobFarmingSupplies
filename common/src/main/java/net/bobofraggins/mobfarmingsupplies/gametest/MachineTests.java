package net.bobofraggins.mobfarmingsupplies.gametest;

import static net.bobofraggins.mobfarmingsupplies.gametest.FeatureTests.check;
import static net.bobofraggins.mobfarmingsupplies.gametest.FeatureTests.withPlaced;

import dev.architectury.fluid.FluidStack;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.bobofraggins.mobfarmingsupplies.blockbreaker.BlockBreakerBlockEntity;
import net.bobofraggins.mobfarmingsupplies.bridge.EinsteinRosenBridgeBlockEntity;
import net.bobofraggins.mobfarmingsupplies.colorworkstation.ColorWorkstationBlockEntity;
import net.bobofraggins.mobfarmingsupplies.dna.DnaSampleItem;
import net.bobofraggins.mobfarmingsupplies.enderinhibitor.InhibitorRegistry;
import net.bobofraggins.mobfarmingsupplies.essencehopper.Essence;
import net.bobofraggins.mobfarmingsupplies.essencehopper.EssenceHopperBlockEntity;
import net.bobofraggins.mobfarmingsupplies.experiencepylon.ExperiencePylonBlockEntity;
import net.bobofraggins.mobfarmingsupplies.experiencepylon.PylonExperience;
import net.bobofraggins.mobfarmingsupplies.filterscribingterminal.FilterScribingTerminalMenu;
import net.bobofraggins.mobfarmingsupplies.headpike.HeadPikeBlockEntity;
import net.bobofraggins.mobfarmingsupplies.headpike.HeadPikes;
import net.bobofraggins.mobfarmingsupplies.incubator.IncubatorBlockEntity;
import net.bobofraggins.mobfarmingsupplies.itemfilter.ItemFilterData;
import net.bobofraggins.mobfarmingsupplies.itemfilter.ItemMatcher;
import net.bobofraggins.mobfarmingsupplies.logisticsorter.LogisticSorterBlockEntity;
import net.bobofraggins.mobfarmingsupplies.logisticsorter.SideMode;
import net.bobofraggins.mobfarmingsupplies.muffler.MufflerBlockEntity;
import net.bobofraggins.mobfarmingsupplies.muffler.MufflerSounds;
import net.bobofraggins.mobfarmingsupplies.omnihopper.HopperSide;
import net.bobofraggins.mobfarmingsupplies.omnihopper.OmniHopperBlockEntity;
import net.bobofraggins.mobfarmingsupplies.register.MFSRegistryHelper;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the rest of the machines do, a scenario each: the item movers, the XP machines, the area
 * blocks and the workstations. ({@link FeatureTests} has the tank, hoppers, harvester, fan, anvil,
 * disenchanter, upgrade station and Clone-O-Matic.)
 */
final class MachineTests {

    private MachineTests() {}

    static List<GameTestKit.Spec> all() {
        List<GameTestKit.Spec> t = new ArrayList<>();
        t.add(GameTestKit.test("omnidirectional_hopper", "moves_filtered_items", 200, MachineTests::omniHopper));
        t.add(GameTestKit.test("logistic_sorter", "sorts_by_filter", 200, MachineTests::sorter));
        t.add(GameTestKit.test("einstein_rosen_bridge", "carries_items_across", 200, MachineTests::bridge));
        t.add(GameTestKit.test("block_breaker", "breaks_into_output", 100, h -> blockBreaker(h, false)));
        t.add(GameTestKit.test("block_breaker", "silk_touch", 100, h -> blockBreaker(h, true)));
        t.add(GameTestKit.test("essence_hopper", "collects_essence", 100, MachineTests::essenceHopper));
        t.add(GameTestKit.test("experience_pylon", "stores_and_returns_levels", 40, MachineTests::pylon));
        t.add(GameTestKit.test("incubator", "bakes_spawn_egg", 400, MachineTests::incubator));
        t.add(GameTestKit.test("ender_inhibitor", "covers_area", 40,
                h -> inhibitor(h, "ender_inhibitor", InhibitorRegistry.ENDER, EntityTypes.ENDERMAN, InhibitorRegistry.RANGE)));
        t.add(GameTestKit.test("wither_inhibitor", "covers_area", 40,
                h -> inhibitor(h, "wither_inhibitor", InhibitorRegistry.WITHER, EntityTypes.WITHER, InhibitorRegistry.RANGE)));
        t.add(GameTestKit.test("warden_inhibitor", "covers_area", 40,
                h -> inhibitor(h, "warden_inhibitor", InhibitorRegistry.WARDEN, EntityTypes.WARDEN, InhibitorRegistry.RANGE)));
        t.add(GameTestKit.test("muffler", "covers_area", 40, MachineTests::muffler));
        t.add(GameTestKit.test("head_pike", "wards_off_its_mob", 40, MachineTests::headPike));
        t.add(GameTestKit.test("color_workstation", "makes_dyes", 40, MachineTests::colorWorkstation));
        t.add(GameTestKit.test("toilet", "voids_items_and_gives_water", 200, MachineTests::toilet));
        t.add(GameTestKit.test("filter_scribing_terminal", "scribes_filter", 40, MachineTests::terminal));
        return t;
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────

    /** A block of the mod set at {@code pos} (no player: these don't care which way they face). */
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T set(GameTestHelper helper, BlockPos pos, String id, Class<T> type) {
        helper.setBlock(pos, ((net.minecraft.world.item.BlockItem) MFSRegistryHelper.getItem(id)).getBlock());
        BlockEntity be = helper.getBlockEntity(pos, BlockEntity.class);
        if (!type.isInstance(be)) throw new IllegalStateException("no " + type.getSimpleName() + " at " + pos + ": " + be);
        return (T) be;
    }

    /** A chest at {@code pos} holding {@code items}. */
    private static Container chest(GameTestHelper helper, BlockPos pos, ItemStack... items) {
        helper.setBlock(pos, Blocks.CHEST);
        Container chest = (Container) helper.getBlockEntity(pos, BlockEntity.class);
        for (int i = 0; i < items.length; i++) chest.setItem(i, items[i]);
        return chest;
    }

    /** Six side modes packed the way the hoppers, sorter and breaker store them (2 bits per side). */
    private static int pack(Function<Direction, Integer> ordinalOf) {
        int packed = 0;
        for (Direction d : Direction.values()) packed |= ordinalOf.apply(d) << (2 * d.get3DDataValue());
        return packed;
    }

    private static int hopperSides(Direction input, Direction output) {
        return pack(d -> (d == input ? HopperSide.INPUT : d == output ? HopperSide.OUTPUT : HopperSide.NONE).ordinal());
    }

    /** An Item Filter matching {@code item}. */
    private static ItemStack filterFor(Item item) {
        ItemStack filter = new ItemStack(Registration.ITEM_FILTER.get());
        filter.set(Registration.ITEM_FILTER_DATA.get(), new ItemFilterData(ItemMatcher.item(item), false));
        return filter;
    }

    /** An entity of {@code type} at {@code pos}, made but not added to the world. */
    private static Entity ghost(GameTestHelper helper, EntityType<?> type, BlockPos pos) {
        Entity entity = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(pos));
        entity.setPos(at.x, at.y, at.z);
        return entity;
    }

    // ── Item movers ─────────────────────────────────────────────────────────────

    /** Filtered to cobblestone: the cobblestone moves from the input chest to the output chest, the dirt stays. */
    private static void omniHopper(GameTestHelper helper) {
        BlockPos at = GameTestKit.CENTRE;
        Container in = chest(helper, at.west(), new ItemStack(Items.COBBLESTONE, 10), new ItemStack(Items.DIRT, 5));
        Container out = chest(helper, at.east());
        OmniHopperBlockEntity hopper = set(helper, at, "omnidirectional_hopper", OmniHopperBlockEntity.class);
        hopper.getFilters().setItem(0, filterFor(Items.COBBLESTONE));
        hopper.setConfig(hopperSides(Direction.WEST, Direction.EAST), false);
        helper.succeedWhen(() -> {
            check(helper, out.countItem(Items.COBBLESTONE) == 10, "the output chest has " + out.countItem(Items.COBBLESTONE) + " of 10 cobblestone");
            check(helper, out.countItem(Items.DIRT) == 0, "the filter let " + out.countItem(Items.DIRT) + " dirt through");
            check(helper, in.countItem(Items.DIRT) == 5, "the input chest has " + in.countItem(Items.DIRT) + " of its 5 dirt");
        });
    }

    /** Filtered to cobblestone: cobblestone goes to the MATCH chest, dirt to the NO_MATCH chest. */
    private static void sorter(GameTestHelper helper) {
        BlockPos at = GameTestKit.CENTRE;
        chest(helper, at.west(), new ItemStack(Items.COBBLESTONE, 10), new ItemStack(Items.DIRT, 5));
        Container match = chest(helper, at.east());
        Container noMatch = chest(helper, at.south());
        LogisticSorterBlockEntity sorter = set(helper, at, "logistic_sorter", LogisticSorterBlockEntity.class);
        sorter.getFilters().setItem(0, filterFor(Items.COBBLESTONE));
        sorter.setConfig(pack(d -> (d == Direction.WEST ? SideMode.INPUT : d == Direction.EAST ? SideMode.MATCH
                : d == Direction.SOUTH ? SideMode.NO_MATCH : SideMode.NONE).ordinal()), false);
        helper.succeedWhen(() -> {
            check(helper, match.countItem(Items.COBBLESTONE) == 10 && match.countItem(Items.DIRT) == 0,
                    "the MATCH chest has " + match.countItem(Items.COBBLESTONE) + " cobblestone and " + match.countItem(Items.DIRT) + " dirt");
            check(helper, noMatch.countItem(Items.DIRT) == 5 && noMatch.countItem(Items.COBBLESTONE) == 0,
                    "the NO_MATCH chest has " + noMatch.countItem(Items.DIRT) + " dirt and " + noMatch.countItem(Items.COBBLESTONE) + " cobblestone");
        });
    }

    /** Two bridges on one channel: items put in by one come out of the other, four blocks away. */
    private static void bridge(GameTestHelper helper) {
        BlockPos a = GameTestKit.CENTRE.north(2);
        BlockPos b = GameTestKit.CENTRE.south(2);
        chest(helper, a.west(), new ItemStack(Items.COBBLESTONE, 10));
        Container out = chest(helper, b.east());
        EinsteinRosenBridgeBlockEntity from = set(helper, a, "einstein_rosen_bridge", EinsteinRosenBridgeBlockEntity.class);
        EinsteinRosenBridgeBlockEntity to = set(helper, b, "einstein_rosen_bridge", EinsteinRosenBridgeBlockEntity.class);
        int channel = EinsteinRosenBridgeBlockEntity.randomChannel(helper.getLevel().getRandom());
        from.setChannel(channel);
        to.setChannel(channel);
        from.setConfig(hopperSides(Direction.WEST, null), false);
        to.setConfig(hopperSides(null, Direction.EAST), false);
        helper.succeedWhen(() -> check(helper, out.countItem(Items.COBBLESTONE) == 10,
                "the far bridge's chest has " + out.countItem(Items.COBBLESTONE) + " of 10 cobblestone"));
    }

    /** Stone in front of the INPUT side is broken into the OUTPUT chest: cobblestone, or stone with Silk Touch. */
    private static void blockBreaker(GameTestHelper helper, boolean silkTouch) {
        BlockPos at = GameTestKit.CENTRE;
        helper.setBlock(at.west(), Blocks.STONE);
        Container out = chest(helper, at.east());
        BlockBreakerBlockEntity breaker = set(helper, at, "block_breaker", BlockBreakerBlockEntity.class);
        breaker.setSilkTouch(silkTouch);
        breaker.setConfig(hopperSides(Direction.WEST, Direction.EAST), false);
        Item expected = silkTouch ? Items.STONE : Items.COBBLESTONE;
        helper.succeedWhen(() -> {
            check(helper, helper.getBlockState(at.west()).isAir(), "the stone is still there");
            check(helper, out.countItem(expected) == 1, "the output chest has " + out.countItem(expected) + " " + expected + ", not 1");
        });
    }

    // ── Essence Hopper ──────────────────────────────────────────────────────────

    /** With a Growth filter, a cow dying over the hopper fills its tank with Essence of Growth; a pig doesn't. */
    private static void essenceHopper(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("essence_hopper"), EssenceHopperBlockEntity.class, (player, be) -> {
            be.getInventory().setItem(EssenceHopperBlockEntity.UPGRADE_SLOT,
                    new ItemStack(MFSRegistryHelper.getItem(Essence.GROWTH.filterId())));
            ServerLevel level = helper.getLevel();
            helper.spawn(EntityTypes.PIG, GameTestKit.CENTRE.above()).kill(level);
            check(helper, be.getTankAmount() == 0, "a pig gave " + be.getTankAmount() + " mB to a Growth hopper");
            Cow cow = helper.spawn(EntityTypes.COW, GameTestKit.CENTRE.above());
            cow.kill(level);
            check(helper, be.getTankAmount() > 0 && Essence.of(be.getTankFluid()) == Essence.GROWTH,
                    "a cow left the tank with " + be.getTankAmount() + " mB of " + be.getTankFluid().getFluid());
            helper.succeed();
        });
    }

    // ── XP machines ─────────────────────────────────────────────────────────────

    /** A player's 10 levels go into the pylon (Store All) and come back out (Retrieve All). */
    private static void pylon(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("experience_pylon"), ExperiencePylonBlockEntity.class, (player, pylon) -> {
            player.giveExperienceLevels(10);
            PylonExperience.store(pylon, player, PylonExperience.ALL);
            check(helper, player.experienceLevel == 0 && player.experienceProgress == 0f,
                    "storing all left the player at level " + player.experienceLevel + " + " + player.experienceProgress);
            check(helper, pylon.getAmount() > 0 && PylonExperience.levelsFor(pylon.getAmount()) == 10,
                    "the pylon holds " + pylon.getAmount() + " mB (" + PylonExperience.levelsFor(pylon.getAmount()) + " levels), not 10 levels");
            PylonExperience.retrieve(pylon, player, PylonExperience.ALL);
            check(helper, player.experienceLevel == 10, "retrieving all gave back " + player.experienceLevel + " of 10 levels");
            check(helper, pylon.getAmount() == 0, "the pylon kept " + pylon.getAmount() + " mB");
            helper.succeed();
        });
    }

    /** A Frostbite's DNA Sample, an egg and XP Juice bake into a Frostbite Spawn Egg, keeping the sample. */
    private static void incubator(GameTestHelper helper) {
        Entity donor = helper.spawn(EntityTypes.FROSTBITE, GameTestKit.CENTRE.east(3));
        ItemStack sample = DnaSampleItem.createSample(donor);
        donor.discard();
        withPlaced(helper, MFSRegistryHelper.getItem("incubator"), IncubatorBlockEntity.class, (player, be) -> {
            be.insert(FluidStack.create(FeatureTests.xpJuice(), 1000), 1000, false);
            be.items().setItem(IncubatorBlockEntity.DNA_SLOT, sample.copy());
            be.items().setItem(IncubatorBlockEntity.FIRST_INPUT, new ItemStack(Items.EGG));
            helper.succeedWhen(() -> {
                ItemStack made = be.items().getItem(IncubatorBlockEntity.FIRST_OUTPUT);
                check(helper, made.is(Items.FROSTBITE_SPAWN_EGG), "the output slot has " + made);
                check(helper, be.items().getItem(IncubatorBlockEntity.FIRST_INPUT).isEmpty(), "the egg wasn't used");
                check(helper, ItemStack.isSameItemSameComponents(be.items().getItem(IncubatorBlockEntity.DNA_SLOT), sample),
                        "the DNA Sample was used up");
                check(helper, be.getAmount() == 750, "the tank has " + be.getAmount() + " mB left, not 1000 - 250");
            });
        });
    }

    // ── Area blocks ─────────────────────────────────────────────────────────────

    /**
     * An inhibitor covers its mob inside its area (within {@code range} blocks), not outside it,
     * and stops covering it once broken. Its effects (cancelled teleports, skulls, sonic booms) are
     * applied by mixins and loader events that ask exactly this.
     */
    private static void inhibitor(GameTestHelper helper, String id, InhibitorRegistry registry, EntityType<?> mob, int range) {
        withPlaced(helper, MFSRegistryHelper.getItem(id), BlockEntity.class, (player, be) -> {
            Entity inside = ghost(helper, mob, GameTestKit.CENTRE.east(range));
            Entity outside = ghost(helper, mob, GameTestKit.CENTRE.east(range + 2));
            check(helper, registry.covers(inside), "a " + mob + " " + range + " blocks away isn't covered");
            check(helper, !registry.covers(outside), "a " + mob + " " + (range + 2) + " blocks away is covered");
            helper.getLevel().destroyBlock(helper.absolutePos(GameTestKit.CENTRE), false);
            check(helper, !registry.covers(inside), "the broken inhibitor still covers its area");
            helper.succeed();
        });
    }

    /**
     * Sounds are muted on the client, which asks {@link MufflerSounds#muffles}. A game test server has
     * no client, so the placed Muffler is given to that check the way a client's copy registers itself.
     */
    private static void muffler(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("muffler"), MufflerBlockEntity.class, (player, be) -> {
            try {
                Method add = MufflerSounds.class.getDeclaredMethod("add", MufflerBlockEntity.class);
                Method remove = MufflerSounds.class.getDeclaredMethod("remove", MufflerBlockEntity.class);
                add.setAccessible(true);
                remove.setAccessible(true);
                add.invoke(null, be);
                try {
                    Vec3 in = Vec3.atCenterOf(helper.absolutePos(GameTestKit.CENTRE.east(MufflerBlockEntity.RANGE)));
                    Vec3 out = Vec3.atCenterOf(helper.absolutePos(GameTestKit.CENTRE.east(MufflerBlockEntity.RANGE + 1)));
                    check(helper, MufflerSounds.muffles(helper.getLevel(), in.x, in.y, in.z),
                            "a sound " + MufflerBlockEntity.RANGE + " blocks away isn't muffled");
                    check(helper, !MufflerSounds.muffles(helper.getLevel(), out.x, out.y, out.z),
                            "a sound " + (MufflerBlockEntity.RANGE + 1) + " blocks away is muffled");
                } finally {
                    remove.invoke(null, be);
                }
            } catch (ReflectiveOperationException e) {
                helper.fail("couldn't reach MufflerSounds: " + e);
                return;
            }
            helper.succeed();
        });
    }

    /** A Zombie Head on a pike stops zombies spawning naturally nearby; not skeletons, nor spawner zombies. */
    private static void headPike(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("head_pike"), HeadPikeBlockEntity.class, (player, pike) -> {
            ServerLevel level = helper.getLevel();
            Vec3 near = Vec3.atBottomCenterOf(helper.absolutePos(GameTestKit.CENTRE.east(5)));
            Entity zombie = ghost(helper, EntityTypes.ZOMBIE, GameTestKit.CENTRE.east(5));
            Entity skeleton = ghost(helper, EntityTypes.SKELETON, GameTestKit.CENTRE.east(5));
            check(helper, !HeadPikes.refuses(level, zombie, EntitySpawnReason.NATURAL, near.x, near.y, near.z),
                    "a bare pike refuses zombies");
            pike.setItem(0, new ItemStack(Items.ZOMBIE_HEAD));
            pike.setChanged();
            check(helper, HeadPikes.refuses(level, zombie, EntitySpawnReason.NATURAL, near.x, near.y, near.z),
                    "a pike with a Zombie Head lets a zombie spawn naturally 5 blocks away");
            check(helper, !HeadPikes.refuses(level, skeleton, EntitySpawnReason.NATURAL, near.x, near.y, near.z),
                    "a pike with a Zombie Head refuses skeletons");
            check(helper, !HeadPikes.refuses(level, zombie, EntitySpawnReason.SPAWNER, near.x, near.y, near.z),
                    "a pike with a Zombie Head refuses zombies from a spawner");
            helper.succeed();
        });
    }

    // ── Workstations ────────────────────────────────────────────────────────────

    /** 1000 mB of Essence of Color shows a stack of each dye; taking 5 costs 50 mB. */
    private static void colorWorkstation(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("color_workstation"), ColorWorkstationBlockEntity.class, (player, be) -> {
            be.insert(FluidStack.create(Registration.ESSENCE_SOURCES.get(Essence.COLOR).get(), 1000), 1000, false);
            Container dyes = be.dyes();
            Item first = ColorWorkstationBlockEntity.DYES.getFirst();
            check(helper, dyes.getItem(0).is(first) && dyes.getItem(0).getCount() == 64,
                    "the first dye slot shows " + dyes.getItem(0) + ", not 64 " + first);
            ItemStack taken = dyes.removeItem(0, 5);
            check(helper, taken.is(first) && taken.getCount() == 5, "taking 5 dyes gave " + taken);
            check(helper, be.getAmount() == 1000 - 5 * ColorWorkstationBlockEntity.MB_PER_DYE,
                    "5 dyes left " + be.getAmount() + " mB, not " + (1000 - 5 * ColorWorkstationBlockEntity.MB_PER_DYE));
            helper.succeed();
        });
    }

    /** A hopper above a toilet empties into it, and nothing comes out; an empty bucket fills with water. */
    private static void toilet(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("toilet"), BlockEntity.class, (player, be) -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            helper.useBlock(GameTestKit.CENTRE, player);
            check(helper, player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.WATER_BUCKET),
                    "an empty bucket on the toilet gave " + player.getItemInHand(InteractionHand.MAIN_HAND));
        });
        BlockPos hopperAt = GameTestKit.CENTRE.above();
        helper.setBlock(hopperAt, Blocks.HOPPER);
        Container hopper = (Container) helper.getBlockEntity(hopperAt, BlockEntity.class);
        hopper.setItem(0, new ItemStack(Items.COBBLESTONE, 10));
        helper.succeedWhen(() -> {
            check(helper, hopper.isEmpty(), "the hopper still has " + hopper.countItem(Items.COBBLESTONE) + " cobblestone");
            AABB area = new AABB(helper.absolutePos(GameTestKit.CENTRE)).inflate(4);
            check(helper, helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "items came out of the toilet");
        });
    }

    /** A Blank Filter and a cobblestone's "item" matcher scribe an Item Filter that takes cobblestone, not dirt. */
    private static void terminal(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("filter_scribing_terminal"), BlockEntity.class, (player, be) -> {
            helper.useBlock(GameTestKit.CENTRE, player);
            if (!(player.containerMenu instanceof FilterScribingTerminalMenu menu)) {
                helper.fail("using the terminal opened " + player.containerMenu);
                return;
            }
            menu.getSlot(FilterScribingTerminalMenu.INPUT_SLOT).set(new ItemStack(Registration.BLANK_FILTER.get()));
            menu.setScribingState(new ItemStack(Items.COBBLESTONE), false, 1); // 0 exact, 1 item, 2 mod, ...
            menu.clicked(FilterScribingTerminalMenu.OUTPUT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
            ItemStack filter = ItemStack.EMPTY;
            for (ItemStack s : player.getInventory().getNonEquipmentItems()) {
                if (s.is(Registration.ITEM_FILTER.get())) filter = s;
            }
            if (filter.isEmpty()) {
                helper.fail("taking the output gave the player no Item Filter");
                return;
            }
            ItemFilterData data = filter.get(Registration.ITEM_FILTER_DATA.get());
            var registries = helper.getLevel().registryAccess();
            check(helper, data != null && data.test(new ItemStack(Items.COBBLESTONE), registries)
                    && !data.test(new ItemStack(Items.DIRT), registries), "the scribed filter is " + data);
            check(helper, menu.getSlot(FilterScribingTerminalMenu.INPUT_SLOT).getItem().isEmpty(),
                    "the Blank Filter wasn't used up");
            helper.succeed();
        });
    }
}
