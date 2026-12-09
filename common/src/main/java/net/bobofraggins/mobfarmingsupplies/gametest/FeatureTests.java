package net.bobofraggins.mobfarmingsupplies.gametest;

import dev.architectury.fluid.FluidStack;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.bobofraggins.mobfarmingsupplies.absorptionhopper.AbsorptionHopperBlockEntity;
import net.bobofraggins.mobfarmingsupplies.cloneomatic.CloneOMaticBlockEntity;
import net.bobofraggins.mobfarmingsupplies.disenchanter.DisenchanterBlockEntity;
import net.bobofraggins.mobfarmingsupplies.dna.DnaSampleItem;
import net.bobofraggins.mobfarmingsupplies.essencehopper.Essence;
import net.bobofraggins.mobfarmingsupplies.fan.FanBlock;
import net.bobofraggins.mobfarmingsupplies.mobhead.MobHeads;
import net.bobofraggins.mobfarmingsupplies.mobharvester.HarvesterUpgradeItem;
import net.bobofraggins.mobfarmingsupplies.mobharvester.MobHarvesterBlock;
import net.bobofraggins.mobfarmingsupplies.mobharvester.MobHarvesterBlockEntity;
import net.bobofraggins.mobfarmingsupplies.potion.TieredPotionItem;
import net.bobofraggins.mobfarmingsupplies.register.MFSRegistryHelper;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.bobofraggins.mobfarmingsupplies.tank.TankBlockEntity;
import net.bobofraggins.mobfarmingsupplies.tank.TankContents;
import net.bobofraggins.mobfarmingsupplies.upgradestation.UpgradeStationBlockEntity;
import net.bobofraggins.mobfarmingsupplies.upgradestation.UpgradingRecipe;
import net.bobofraggins.mobfarmingsupplies.xpanvil.XpAnvilBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the machines actually do, a scenario or two each. */
final class FeatureTests {

    private FeatureTests() {}

    static List<GameTestKit.Spec> all() {
        List<GameTestKit.Spec> t = new ArrayList<>();
        t.add(GameTestKit.test("tank", "bucket_in_and_out", 40, FeatureTests::tankBuckets));
        t.add(GameTestKit.test("tank", "xp_bottles", 40, FeatureTests::tankBottles));
        t.add(GameTestKit.test("tank", "fill_slot_empties_bucket", 60, FeatureTests::tankFillSlot));
        t.add(GameTestKit.test("tank", "keeps_contents_when_broken", 40, FeatureTests::tankKeepsContents));
        t.add(GameTestKit.test("absorption_hopper", "picks_up_and_pushes", 200, FeatureTests::absorptionHopperItems));
        t.add(GameTestKit.test("absorption_hopper", "collects_xp", 100, FeatureTests::absorptionHopperXp));
        t.add(GameTestKit.test("mob_harvester", "kills_and_drops", 200, FeatureTests::harvester));
        t.add(GameTestKit.test("mob_harvester", "beheading_drops_heads", 200, FeatureTests::harvesterBeheading));
        t.add(GameTestKit.test("mob_harvester", "looting_adds_drops", 200, FeatureTests::harvesterLooting));
        t.add(GameTestKit.test("clone_o_matic", "clones_sampled_mob", 200, FeatureTests::cloneOMatic));
        t.add(GameTestKit.test("fan", "pushes_items", 100, FeatureTests::fan));
        t.add(GameTestKit.test("brewing", "oresight", 600, h -> brew(h, Essence.SIGHT, Items.RAW_GOLD, TieredPotionItem.Kind.ORESIGHT)));
        t.add(GameTestKit.test("brewing", "flight", 600, h -> brew(h, Essence.AIR, Items.ELYTRA, TieredPotionItem.Kind.FLIGHT)));
        t.add(GameTestKit.test("xp_anvil", "repairs", 100, FeatureTests::anvil));
        t.add(GameTestKit.test("disenchanter", "pulls_enchantment", 400, FeatureTests::disenchanter));
        t.add(GameTestKit.test("upgrade_station", "every_recipe", 40, FeatureTests::upgradeStation));
        return t;
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────

    static Fluid xpJuice() {
        return MFSRegistryHelper.getFluid("xp_juice");
    }

    /**
     * Places {@code item} at {@link GameTestKit#CENTRE} and hands its block entity to {@code then}.
     * The stand-in player leaves the server when the test ends.
     */
    @SuppressWarnings("unchecked")
    static <T extends BlockEntity> void withPlaced(GameTestHelper helper, Item item, Class<T> type,
                                                          BiConsumer<ServerPlayer, T> then) {
        ServerPlayer player = GameTestKit.player(helper);
        BlockTests.place(helper, player, item);
        BlockEntity be = helper.getBlockEntity(GameTestKit.CENTRE, BlockEntity.class);
        if (!type.isInstance(be)) {
            GameTestKit.remove(helper, player);
            helper.fail("expected a " + type.getSimpleName() + " after placing " + item + ", found " + be);
            return;
        }
        try {
            then.accept(player, (T) be);
        } finally {
            // Tests that wait (succeedWhen) don't need the player any more once set up.
            GameTestKit.remove(helper, player);
        }
    }

    static void check(GameTestHelper helper, boolean ok, String problem) {
        if (!ok) helper.fail(problem);
    }

    private static ItemStack hand(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    // ── Tank ────────────────────────────────────────────────────────────────────

    private static void tankBuckets(GameTestHelper helper) {
        withPlaced(helper, Registration.TANK_ITEM.get(), TankBlockEntity.class, (player, tank) -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            helper.useBlock(GameTestKit.CENTRE, player);
            check(helper, tank.getAmount() == 1000 && tank.getStoredFluid().getFluid() == Fluids.WATER,
                    "a water bucket put " + tank.getAmount() + " mB of " + tank.getStoredFluid().getFluid() + " in");
            check(helper, hand(player).is(Items.BUCKET), "emptying a water bucket left " + hand(player) + " in hand");
            helper.useBlock(GameTestKit.CENTRE, player);
            check(helper, tank.getAmount() == 0, "filling a bucket left " + tank.getAmount() + " mB");
            check(helper, hand(player).is(Items.WATER_BUCKET), "filling a bucket gave " + hand(player));
            helper.succeed();
        });
    }

    private static void tankBottles(GameTestHelper helper) {
        withPlaced(helper, Registration.TANK_ITEM.get(), TankBlockEntity.class, (player, tank) -> {
            tank.insert(FluidStack.create(xpJuice(), 1000), 1000, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            helper.useBlock(GameTestKit.CENTRE, player);
            check(helper, hand(player).is(Items.EXPERIENCE_BOTTLE), "a glass bottle on XP Juice gave " + hand(player));
            check(helper, tank.getAmount() == 750, "filling a bottle left " + tank.getAmount() + " mB, not 750");
            helper.useBlock(GameTestKit.CENTRE, player);
            check(helper, hand(player).is(Items.GLASS_BOTTLE), "a Bottle o' Enchanting on the tank gave " + hand(player));
            check(helper, tank.getAmount() == 1000, "emptying a bottle left " + tank.getAmount() + " mB, not 1000");
            helper.succeed();
        });
    }

    private static void tankFillSlot(GameTestHelper helper) {
        withPlaced(helper, Registration.TANK_ITEM.get(), TankBlockEntity.class, (player, tank) -> {
            tank.transferContainer.setItem(0, new ItemStack(Items.WATER_BUCKET));
            helper.succeedWhen(() -> {
                check(helper, tank.getAmount() == 1000, "tank has " + tank.getAmount() + " mB");
                check(helper, tank.transferContainer.getItem(1).is(Items.BUCKET),
                        "output slot has " + tank.transferContainer.getItem(1));
            });
        });
    }

    private static void tankKeepsContents(GameTestHelper helper) {
        withPlaced(helper, Registration.TANK_ITEM.get(), TankBlockEntity.class, (player, tank) -> {
            tank.insert(FluidStack.create(Fluids.LAVA, 5000), 5000, false);
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(GameTestKit.CENTRE);
            BlockState state = level.getBlockState(pos);
            List<ItemStack> drops = Block.getDrops(state, level, pos, tank, player, BlockTests.toolFor(state));
            ItemStack dropped = drops.stream().filter(s -> s.is(Registration.TANK_ITEM.get())).findFirst().orElse(ItemStack.EMPTY);
            if (dropped.isEmpty()) {
                helper.fail("the tank dropped " + drops);
                return;
            }
            TankContents contents = dropped.getOrDefault(Registration.TANK_CONTENTS.get(), TankContents.EMPTY);
            check(helper, contents.amount() == 5000 && contents.storedFluid().getFluid() == Fluids.LAVA,
                    "the dropped tank holds " + contents.amount() + " mB of " + contents.storedFluid().getFluid());
            level.removeBlock(pos, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
            helper.placeAt(player, dropped, GameTestKit.CENTRE.below(), Direction.UP);
            if (!(level.getBlockEntity(pos) instanceof TankBlockEntity placed)) {
                helper.fail("placing the dropped tank placed no tank");
                return;
            }
            check(helper, placed.getAmount() == 5000 && placed.getStoredFluid().getFluid() == Fluids.LAVA,
                    "the placed tank holds " + placed.getAmount() + " mB of " + placed.getStoredFluid().getFluid());
            helper.succeed();
        });
    }

    // ── Absorption Hopper ───────────────────────────────────────────────────────

    private static void absorptionHopperItems(GameTestHelper helper) {
        ServerPlayer player = GameTestKit.player(helper);
        try {
            helper.setBlock(GameTestKit.CENTRE, Blocks.CHEST);
            BlockPos hopperAt = GameTestKit.CENTRE.above();
            ItemStack hopper = new ItemStack(MFSRegistryHelper.getItem("absorption_hopper"));
            player.setItemInHand(InteractionHand.MAIN_HAND, hopper);
            helper.placeAt(player, hopper, GameTestKit.CENTRE, Direction.UP);
            if (!(helper.getBlockEntity(hopperAt, BlockEntity.class) instanceof AbsorptionHopperBlockEntity be)) {
                helper.fail("no absorption hopper on the chest");
                return;
            }
            be.setPushSides(1 << 1); // bit 1 is down: into the chest
            ServerLevel level = helper.getLevel();
            Vec3 at = Vec3.atCenterOf(helper.absolutePos(hopperAt.above(2)));
            ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE, 10));
            item.setNoPickUpDelay();
            level.addFreshEntity(item);
            helper.succeedWhen(() -> {
                Container chest = (Container) helper.getBlockEntity(GameTestKit.CENTRE, BlockEntity.class);
                int inChest = chest.countItem(Items.COBBLESTONE);
                check(helper, inChest == 10, "chest has " + inChest + " cobblestone, hopper has "
                        + be.getInventory().countItem(Items.COBBLESTONE));
            });
        } finally {
            GameTestKit.remove(helper, player);
        }
    }

    private static void absorptionHopperXp(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("absorption_hopper"), AbsorptionHopperBlockEntity.class, (player, be) -> {
            Vec3 at = Vec3.atCenterOf(helper.absolutePos(GameTestKit.CENTRE.above(2)));
            helper.getLevel().addFreshEntity(new ExperienceOrb(helper.getLevel(), at.x, at.y, at.z, 10));
            helper.succeedWhen(() -> check(helper, be.getTankAmount() == 200 && be.getTankFluid().getFluid() == xpJuice(),
                    "tank has " + be.getTankAmount() + " mB of " + be.getTankFluid().getFluid() + ", wanted 200 mB of XP Juice"));
        });
    }

    // ── Mob Harvester and Fan ───────────────────────────────────────────────────

    private static void harvester(GameTestHelper helper) {
        helper.setBlock(GameTestKit.CENTRE.west(), Blocks.REDSTONE_BLOCK);
        ServerPlayer player = GameTestKit.player(helper);
        BlockState state;
        try {
            state = BlockTests.place(helper, player, MFSRegistryHelper.getItem("mob_harvester"));
        } finally {
            GameTestKit.remove(helper, player);
        }
        if (!state.hasProperty(MobHarvesterBlock.POWERED) || !state.getValue(MobHarvesterBlock.POWERED)) {
            helper.fail("the harvester isn't powered next to a block of redstone: " + state);
            return;
        }
        Cow cow = helper.spawn(EntityTypes.COW, GameTestKit.CENTRE.east());
        cow.setNoAi(true);
        helper.succeedWhen(() -> {
            check(helper, !cow.isAlive(), "the cow is still alive (" + cow.getHealth() + " health)");
            AABB area = new AABB(helper.absolutePos(GameTestKit.CENTRE)).inflate(4);
            boolean beef = !helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(Items.BEEF)).isEmpty();
            check(helper, beef, "the cow dropped no beef");
        });
    }

    /**
     * A powered Mob Harvester at {@link GameTestKit#CENTRE} holding {@code count} of the given
     * upgrade, and {@code cows} cows (without AI) in its kill zone; null if the test has failed.
     */
    private static List<Cow> harvesterWith(GameTestHelper helper, HarvesterUpgradeItem.UpgradeType type, int count, int cows) {
        helper.setBlock(GameTestKit.CENTRE.west(), Blocks.REDSTONE_BLOCK);
        ServerPlayer player = GameTestKit.player(helper);
        BlockState state;
        try {
            state = BlockTests.place(helper, player, MFSRegistryHelper.getItem("mob_harvester"));
        } finally {
            GameTestKit.remove(helper, player);
        }
        if (!(helper.getBlockEntity(GameTestKit.CENTRE, BlockEntity.class) instanceof MobHarvesterBlockEntity be)
                || !state.getValue(MobHarvesterBlock.POWERED)) {
            helper.fail("expected a powered Mob Harvester, found " + state);
            return null;
        }
        Item upgrade = MFSRegistryHelper.getItem("harvester_upgrade_" + type.name().toLowerCase());
        be.getUpgrades().setItem(type.ordinal(), new ItemStack(upgrade, count));
        List<Cow> spawned = new ArrayList<>();
        for (int i = 0; i < cows; i++) {
            Cow cow = helper.spawn(EntityTypes.COW, GameTestKit.CENTRE.east());
            cow.setNoAi(true);
            spawned.add(cow);
        }
        return spawned;
    }

    /** The items of the given kinds lying around the harvester, counted. */
    private static int droppedCount(GameTestHelper helper, java.util.function.Predicate<ItemStack> kind) {
        AABB area = new AABB(helper.absolutePos(GameTestKit.CENTRE)).inflate(4);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> kind.test(e.getItem()))
                .stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    /**
     * Full Beheading (5 upgrades: a head from half the kills): of 10 cows, at least one drops a
     * Cow Mob Head. All 10 missing has a chance of 1 in 1024.
     */
    private static void harvesterBeheading(GameTestHelper helper) {
        List<Cow> cows = harvesterWith(helper, HarvesterUpgradeItem.UpgradeType.BEHEADING, 5, 10);
        if (cows == null) return;
        ItemStack cowHead = MobHeads.modHead(EntityTypes.COW);
        helper.succeedWhen(() -> {
            check(helper, cows.stream().noneMatch(Cow::isAlive), "a cow is still alive");
            check(helper, droppedCount(helper, s -> ItemStack.isSameItemSameComponents(s, cowHead)) > 0,
                    "10 cows killed with full Beheading dropped no Cow Head");
        });
    }

    /**
     * Looting X (10 upgrades): 4 cows drop more beef and leather than they possibly could without
     * it (at most 3 beef and 2 leather each, so 20). With Looting X they drop about 52; 20 or less
     * has a chance well under 1 in 1000.
     */
    private static void harvesterLooting(GameTestHelper helper) {
        List<Cow> cows = harvesterWith(helper, HarvesterUpgradeItem.UpgradeType.LOOTING, 10, 4);
        if (cows == null) return;
        helper.succeedWhen(() -> {
            check(helper, cows.stream().noneMatch(Cow::isAlive), "a cow is still alive");
            int drops = droppedCount(helper, s -> s.is(Items.BEEF) || s.is(Items.LEATHER));
            check(helper, drops > 20, "4 cows killed with Looting X dropped " + drops
                    + " beef and leather, no more than they can without Looting (20)");
        });
    }

    // ── Clone-O-Matic ───────────────────────────────────────────────────────────

    /**
     * A Clone-O-Matic holding a cow's DNA Sample clones nothing while unpowered; powered, it makes
     * cows (and only cows) around itself, and keeps the sample.
     */
    private static void cloneOMatic(GameTestHelper helper) {
        Cow donor = helper.spawn(EntityTypes.COW, GameTestKit.CENTRE.east(3));
        ItemStack sample = DnaSampleItem.createSample(donor);
        donor.discard();
        withPlaced(helper, MFSRegistryHelper.getItem("clone_o_matic"), CloneOMaticBlockEntity.class, (player, be) ->
                be.getDnaSlots().setItem(0, sample.copy()));
        AABB area = new AABB(helper.absolutePos(GameTestKit.CENTRE)).inflate(CloneOMaticBlockEntity.SPAWN_RADIUS_XZ + 2);
        java.util.function.Supplier<List<net.minecraft.world.entity.Mob>> mobs = () ->
                helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area, net.minecraft.world.entity.Entity::isAlive);
        helper.runAfterDelay(40, () -> {
            check(helper, mobs.get().isEmpty(), "the unpowered Clone-O-Matic made " + mobs.get());
            helper.setBlock(GameTestKit.CENTRE.west(), Blocks.REDSTONE_BLOCK);
            helper.succeedWhen(() -> {
                List<net.minecraft.world.entity.Mob> made = mobs.get();
                check(helper, !made.isEmpty(), "the powered Clone-O-Matic made no cow");
                check(helper, made.stream().allMatch(m -> m.getType() == EntityTypes.COW),
                        "the Clone-O-Matic made something other than cows: " + made);
                CloneOMaticBlockEntity be = (CloneOMaticBlockEntity) helper.getBlockEntity(GameTestKit.CENTRE, BlockEntity.class);
                check(helper, ItemStack.isSameItemSameComponents(be.getDnaSlots().getItem(0), sample),
                        "the DNA Sample was used up: " + be.getDnaSlots().getItem(0));
            });
        });
    }

    private static void fan(GameTestHelper helper) {
        helper.setBlock(GameTestKit.CENTRE.east(), Blocks.REDSTONE_BLOCK);
        ServerPlayer player = GameTestKit.player(helper);
        BlockState state;
        try {
            state = BlockTests.place(helper, player, MFSRegistryHelper.getItem("fan"));
        } finally {
            GameTestKit.remove(helper, player);
        }
        if (!state.hasProperty(FanBlock.POWERED) || !state.getValue(FanBlock.POWERED)) {
            helper.fail("the fan isn't powered next to a block of redstone: " + state);
            return;
        }
        Direction facing = state.getValue(FanBlock.FACING);
        if (facing.getAxis() == Direction.Axis.Y) {
            helper.fail("the fan faces " + facing + "; the test expects it to face the player");
            return;
        }
        BlockPos start = GameTestKit.CENTRE.relative(facing);
        ItemEntity item = helper.spawnItem(Items.STICK, start);
        Vec3 from = item.position();
        helper.succeedWhen(() -> {
            double moved = item.position().subtract(from).dot(Vec3.atLowerCornerOf(facing.getUnitVec3i()));
            check(helper, moved >= 1.5, "the item moved " + String.format("%.2f", moved) + " blocks " + facing + ", wanted 1.5");
        });
    }

    // ── Brewing ─────────────────────────────────────────────────────────────────

    private static void brew(GameTestHelper helper, Essence essence, Item ingredient, TieredPotionItem.Kind kind) {
        helper.setBlock(GameTestKit.CENTRE, Blocks.BREWING_STAND);
        BrewingStandBlockEntity stand = helper.getBlockEntity(GameTestKit.CENTRE, BrewingStandBlockEntity.class);
        stand.setItem(0, new ItemStack(Registration.ESSENCE_BOTTLES.get(essence).get()));
        stand.setItem(3, new ItemStack(ingredient));
        stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
        helper.succeedWhen(() -> {
            ItemStack out = stand.getItem(0);
            check(helper, out.getItem() instanceof TieredPotionItem p && p.kind() == kind,
                    "the bottle slot has " + out + ", ingredient slot " + stand.getItem(3));
        });
    }

    // ── XP machines ─────────────────────────────────────────────────────────────

    private static void anvil(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("anvil"), XpAnvilBlockEntity.class, (player, anvil) -> {
            anvil.insert(FluidStack.create(xpJuice(), 1000), 1000, false);
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.setDamageValue(200);
            anvil.items().setItem(XpAnvilBlockEntity.INPUT, sword);
            helper.succeedWhen(() -> {
                ItemStack out = anvil.items().getItem(XpAnvilBlockEntity.OUTPUT);
                check(helper, out.is(Items.IRON_SWORD) && !out.isDamaged(), "output slot has " + out);
                check(helper, anvil.getAmount() == 800, "the repair left " + anvil.getAmount() + " mB, not 800");
            });
        });
    }

    private static void disenchanter(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("disenchanter"), DisenchanterBlockEntity.class, (player, be) -> {
            be.insert(FluidStack.create(xpJuice(), 1000), 1000, false);
            var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 3);
            sword.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 2);
            be.items().setItem(DisenchanterBlockEntity.ITEM, sword);
            be.items().setItem(DisenchanterBlockEntity.BOOK, new ItemStack(Items.BOOK));
            helper.succeedWhen(() -> {
                ItemStack out = be.items().getItem(DisenchanterBlockEntity.OUTPUT);
                check(helper, out.is(Items.ENCHANTED_BOOK), "output slot has " + out);
                int left = be.items().getItem(DisenchanterBlockEntity.ITEM).getEnchantments().size();
                check(helper, left == 1, "the sword has " + left + " enchantments left, wanted 1");
                check(helper, be.getAmount() == 750, "it used " + (1000 - be.getAmount()) + " mB, wanted 250");
            });
        });
    }

    private static void upgradeStation(GameTestHelper helper) {
        withPlaced(helper, MFSRegistryHelper.getItem("upgrade_station"), UpgradeStationBlockEntity.class, (player, be) -> {
            SimpleContainer items = field(be, "items");
            GameTestKit.Problems problems = new GameTestKit.Problems();
            int checked = 0;
            for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
                if (!(holder.value() instanceof UpgradingRecipe recipe) || recipe.mobHead().isPresent()) continue;
                ItemStack item = RecipeTests.first(recipe.item()), input = RecipeTests.first(recipe.input());
                if (item.isEmpty() || input.isEmpty()) {
                    problems.add(holder.id().identifier() + ": an ingredient matches no items");
                    continue;
                }
                checked++;
                items.setItem(UpgradeStationBlockEntity.ITEM_SLOT, item);
                items.setItem(UpgradeStationBlockEntity.INPUT_SLOT, input);
                ItemStack out = items.getItem(UpgradeStationBlockEntity.OUTPUT_SLOT);
                if (!out.is(recipe.result().item())) {
                    problems.add(holder.id().identifier() + ": " + item + " + " + input + " gave " + out
                            + ", not " + recipe.result().item().getRegisteredName());
                }
                items.setItem(UpgradeStationBlockEntity.ITEM_SLOT, ItemStack.EMPTY);
                items.setItem(UpgradeStationBlockEntity.INPUT_SLOT, ItemStack.EMPTY);
            }
            if (checked == 0) problems.add("found no upgrading recipes to try");
            problems.finish(helper);
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object owner, String name) {
        try {
            Field f = owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return (T) f.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("no field " + name + " on " + owner.getClass(), e);
        }
    }
}
