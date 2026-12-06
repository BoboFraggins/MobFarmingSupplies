package net.bobofraggins.mobfarmingsupplies.experiencesyringe;

import net.bobofraggins.mobfarmingsupplies.experiencepylon.PylonExperience;
import net.minecraft.server.level.ServerPlayer;
import net.bobofraggins.mobfarmingsupplies.advancement.MFSTriggers;
import net.bobofraggins.mobfarmingsupplies.register.Registration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Experience Syringe — stores XP as a fluid and transfers it to/from the player.
 *
 * <ul>
 *   <li><b>Right-click</b> — withdraws enough XP from the syringe to complete the
 *       player's current level (i.e. reaches the next whole level boundary).</li>
 *   <li><b>Shift + right-click</b> — deposits the player's current in-level progress
 *       into the syringe, leaving them at exactly the start of that level. If the
 *       player is at an exact level boundary, deposits the full previous level's XP.</li>
 * </ul>
 *
 * <p>Capacity is {@value #CAPACITY} XP points (≈ 32 buckets of XP Juice at the
 * {@value #XP_PER_BUCKET} XP-per-bucket conversion rate), tripled for each level of
 * Efficiency (see {@link #capacity}). A durability bar shows the fill level in the inventory.
 */
public class ExperienceSyringeItem extends Item {

    /** XP points stored per bucket of XP fluid (1 bucket = 1 000 mB = 50 XP points). */
    public static final int XP_PER_BUCKET = 50;
    /** Capacity in XP points of a syringe without Efficiency (32 buckets). */
    public static final int CAPACITY = 32 * XP_PER_BUCKET; // 1 600
    /** Each level of Efficiency multiplies the capacity by this. */
    public static final int EFFICIENCY_MULTIPLIER = 3;
    /** Levels of Efficiency above this (from commands) add nothing more. */
    public static final int MAX_EFFICIENCY = 5;
    /** The largest capacity any syringe can have: Efficiency V, 3^5 × 1 600 = 388 800 XP. */
    public static final int MAX_CAPACITY = capacityFor(MAX_EFFICIENCY);

    private static int capacityFor(int efficiency) {
        int capacity = CAPACITY;
        for (int i = 0; i < efficiency; i++) capacity *= EFFICIENCY_MULTIPLIER;
        return capacity;
    }

    /** The syringe's level of Efficiency, at most {@link #MAX_EFFICIENCY}. */
    public static int efficiency(ItemStack stack) {
        for (var entry : stack.getEnchantments().entrySet()) {
            if (entry.getKey().is(Enchantments.EFFICIENCY)) return Math.min(entry.getIntValue(), MAX_EFFICIENCY);
        }
        return 0;
    }

    /** This syringe's capacity in XP points: {@link #CAPACITY}, tripled per level of Efficiency. */
    public static int capacity(ItemStack stack) {
        return capacityFor(efficiency(stack));
    }

    public static int storedXp(ItemStack stack) {
        return stack.getOrDefault(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), 0);
    }

    /** Converts XP points to mB for fluid system display (1 XP = 20 mB). */
    public static int xpToMb(int xp) {
        return (int) ((long) xp * 1000 / XP_PER_BUCKET);
    }

    /** Converts mB to XP points, clamped to {@link #MAX_CAPACITY} to avoid overflow. */
    public static int mbToXp(int mb) {
        return (int) Math.min((long) mb * XP_PER_BUCKET / 1000, MAX_CAPACITY);
    }

    public ExperienceSyringeItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        int stored = stack.getOrDefault(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), 0);

        if (player.isShiftKeyDown()) {
            // Deposit one level: the current level's progress, or at an exact level the level below.
            int toStore = Math.min(PylonExperience.pointsBelow(player, 1), capacity(stack) - stored);
            if (toStore > 0) {
                if (player instanceof ServerPlayer server) PylonExperience.addPoints(server, -toStore);
                stack.set(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), stored + toStore);
                playXpSound(level, player);
                if (player instanceof ServerPlayer serverPlayer) MFSTriggers.SYRINGE_USED.get().trigger(serverPlayer, "store");
            }
        } else {
            // Withdraw one level: exactly enough XP to reach the player's next whole level.
            int toGive = (int) Math.min(PylonExperience.pointsAbove(player, 1), stored);
            if (toGive > 0) {
                if (player instanceof ServerPlayer server) PylonExperience.addPoints(server, toGive);
                stack.set(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), stored - toGive);
                playXpSound(level, player);
                if (player instanceof ServerPlayer serverPlayer) MFSTriggers.SYRINGE_USED.get().trigger(serverPlayer, "withdraw");
            } else if (player instanceof ServerPlayer server) {
                PylonExperience.addPoints(server, 0); // a bar a hair short of full becomes the level
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static void playXpSound(Level level, Player player) {
        level.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.1f,
                0.5f + level.getRandom().nextFloat() * 0.1f);
    }

    /** XP required to advance from {@code level} to {@code level + 1}, matching vanilla formula. */
    public static int xpNeededForLevel(int level) {
        if (level >= 30) return 112 + (level - 30) * 9;
        if (level >= 15) return 37 + (level - 15) * 5;
        return 7 + level * 2;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay tooltip,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag) {
        int stored = stack.getOrDefault(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), 0);
        int storedMb   = xpToMb(stored);
        int capacityMb = xpToMb(capacity(stack));
        tooltipAdder.accept(
                Component.translatable(
                        "item.mobfarmingsupplies.experience_syringe.stored",
                        storedMb, capacityMb, stored)
                        .withStyle(stored == 0 ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.getOrDefault(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), 0) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int stored = stack.getOrDefault(Registration.EXPERIENCE_SYRINGE_STORED_XP.get(), 0);
        return Math.min(13, Math.round(13f * stored / capacity(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        // Neon green, matching the XP Juice fluid tint.
        return 0x39FF14;
    }
}
