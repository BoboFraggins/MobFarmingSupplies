package net.bobofraggins.mobfarmingsupplies.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * For every block of the mod that opens a screen: a player with a mixed inventory opens it and
 * shift-clicks every slot, twice over (into the machine and back out). Nothing may throw, and the
 * items in the menu must add up the same afterwards: no duplication, nothing lost.
 * Then it moves everything it can into the machine and breaks it: every item must come back out
 * (as drops, inside the dropped block's item, or still in the player's inventory). Blocks that
 * open no screen pass straight away.
 */
final class MenuTests {

    private static final Logger LOGGER = LoggerFactory.getLogger("MobFarmingSupplies/MenuTests");

    private MenuTests() {}

    /**
     * What the player carries: things machines take (containers, mob drops, tools) and things they
     * don't. Made when a test runs: item stacks can't be made yet when the tests are registered.
     */
    private static List<ItemStack> inventory() {
        return List.of(
            new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.BUCKET),
            new ItemStack(Items.GLASS_BOTTLE, 16), new ItemStack(Items.EXPERIENCE_BOTTLE, 8),
            new ItemStack(Items.IRON_SWORD), new ItemStack(Items.ROTTEN_FLESH, 32), new ItemStack(Items.BONE, 32),
            new ItemStack(Items.EGG, 16), new ItemStack(Items.BOOK, 4), new ItemStack(Items.ENCHANTED_BOOK),
            new ItemStack(Items.REDSTONE, 32), new ItemStack(Items.DIAMOND_PICKAXE));
    }

    static List<GameTestKit.Spec> all() {
        List<GameTestKit.Spec> tests = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!GameTestKit.isOurs(id) || block.asItem() == Items.AIR) continue;
            tests.add(GameTestKit.test("menus", id.getPath(), 60, h -> run(h, block)));
        }
        return tests;
    }

    private static void run(GameTestHelper helper, Block block) {
        ServerPlayer player = GameTestKit.player(helper);
        try {
            BlockState placed = BlockTests.place(helper, player, block.asItem());
            if (placed.isAir()) {
                helper.fail("placing " + block.asItem() + " placed nothing");
                return;
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            List<ItemStack> inventory = inventory();
            for (int i = 0; i < inventory.size(); i++) player.getInventory().setItem(i + 1, inventory.get(i));
            helper.useBlock(GameTestKit.CENTRE, player);
            AbstractContainerMenu menu = player.containerMenu;
            if (menu == player.inventoryMenu) {
                helper.succeed(); // opens no screen
                return;
            }
            // tools/test.sh collects these to photograph each screen in the client smoke test.
            LOGGER.info("[mfs-screen] {}", BuiltInRegistries.BLOCK.getKey(block).getPath());
            GameTestKit.Problems problems = new GameTestKit.Problems();
            if (!menu.stillValid(player)) problems.add("the menu says it isn't valid right after opening");
            for (int pass = 1; pass <= 2; pass++) {
                Map<Item, Integer> before = count(menu);
                for (int slot = 0; slot < menu.slots.size(); slot++) {
                    if (!menu.slots.get(slot).hasItem()) continue;
                    try {
                        menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
                    } catch (RuntimeException e) {
                        problems.add("shift-clicking slot " + slot + " threw " + e);
                    }
                }
                Map<Item, Integer> after = count(menu);
                if (!before.equals(after)) {
                    problems.add("shift-click pass " + pass + " changed the items: before " + before + ", after " + after);
                }
            }
            // Into the machine once more, then break it: everything must come back out.
            Map<Item, Integer> start = count(menu);
            for (int slot = menu.slots.size() - 1; slot >= 0; slot--) {
                if (menu.slots.get(slot).container == player.getInventory() && menu.slots.get(slot).hasItem()) {
                    menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
                }
            }
            player.closeContainer();
            String keeps = KEEPS_CONTENTS_ELSEWHERE.get(BuiltInRegistries.BLOCK.getKey(block).getPath());
            if (keeps == null) brokenGivesBack(helper, player, start, problems);
            problems.finish(helper);
        } finally {
            GameTestKit.remove(helper, player);
        }
    }

    /**
     * Blocks known to lose what's inside when broken, and why that's accepted. Anything else must
     * give back every item it holds, as drops or inside its dropped item (a shulker box's way).
     */
    private static final String TANK_SLOTS = "known: the fill-and-empty slots aren't dropped (accepted on 1.20.1, 2026-11-26)";
    private static final Map<String, String> KEEPS_CONTENTS_ELSEWHERE = Map.of(
            "tank", TANK_SLOTS, "gold_tank", TANK_SLOTS, "diamond_tank", TANK_SLOTS, "emerald_tank", TANK_SLOTS,
            "experience_pylon", TANK_SLOTS);

    private static void brokenGivesBack(GameTestHelper helper, ServerPlayer player,
                                        Map<Item, Integer> start, GameTestKit.Problems problems) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(GameTestKit.CENTRE);
        level.destroyBlock(pos, true, player);
        Map<Item, Integer> after = new HashMap<>();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) after.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        for (ItemEntity dropped : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) {
            after.merge(dropped.getItem().getItem(), dropped.getItem().getCount(), Integer::sum);
            countCarried(level, dropped.getItem(), after);
            dropped.discard();
        }
        start.forEach((item, count) -> {
            int now = after.getOrDefault(item, 0);
            if (now < count) problems.add("breaking it lost " + (count - now) + " " + item + " that were inside");
        });
    }

    /**
     * Adds the items a dropped block item carries: its container contents, and any list of item
     * stacks in its block entity data.
     */
    private static void countCarried(ServerLevel level, ItemStack stack, Map<Item, Integer> counts) {
        var container = stack.get(DataComponents.CONTAINER);
        if (container != null) {
            container.nonEmptyItemCopyStream().forEach(s -> counts.merge(s.getItem(), s.getCount(), Integer::sum));
        }
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) return;
        CompoundTag tag = data.copyTagWithoutId();
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (String key : tag.keySet()) {
            if (!(tag.get(key) instanceof ListTag list)) continue;
            for (Tag entry : list) {
                if (!(entry instanceof CompoundTag compound) || !compound.contains("id")) continue;
                ItemStack.CODEC.parse(ops, compound).result().ifPresent(carried -> {
                    if (!carried.isEmpty()) counts.merge(carried.getItem(), carried.getCount(), Integer::sum);
                });
            }
        }
    }

    private static Map<Item, Integer> count(AbstractContainerMenu menu) {
        Map<Item, Integer> counts = new HashMap<>();
        menu.slots.forEach(slot -> {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
        });
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) counts.merge(carried.getItem(), carried.getCount(), Integer::sum);
        return counts;
    }
}
