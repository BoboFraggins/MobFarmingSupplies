package net.bobofraggins.mobfarmingsupplies.glamping.magichat.fabric.mixin;

import net.bobofraggins.mobfarmingsupplies.glamping.magichat.MagicHatZombieHandler;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric equivalent of NeoForge's {@code FinalizeSpawnEvent} for the Magic Hat's zombie
 * easter egg — Fabric has no such spawn-finalize event, so this mixin injects at the tail
 * of {@link Zombie#finalizeSpawn}, after vanilla's own equipment/baby-chance logic has run
 * (matching where NeoForge's event fires).
 */
@Mixin(Zombie.class)
public abstract class ZombieFinalizeSpawnMixin {

    @Inject(
            method = "finalizeSpawn(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;"
                    + "Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/world/entity/SpawnGroupData;Lnet/minecraft/nbt/CompoundTag;)"
                    + "Lnet/minecraft/world/entity/SpawnGroupData;",
            at = @At("TAIL"))
    private void mobfarmingsupplies$maybeEquipMagicHat(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            MobSpawnType spawnReason,
            SpawnGroupData spawnGroupData,
            @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag spawnTag,
            CallbackInfoReturnable<SpawnGroupData> cir) {
        if (spawnReason == MobSpawnType.COMMAND
                || spawnReason == MobSpawnType.SPAWN_EGG
                || spawnReason == MobSpawnType.BUCKET
                || spawnReason == MobSpawnType.DISPENSER) return;

        // The level's random, not self.level()'s: zombies spawned during world generation (with a
        // structure) are set up on a generation thread, where only the generation region's random
        // may be used. The server level's throws "Accessing LegacyRandomSource from multiple
        // threads" and crashes the game. (Forge's FinalizeSpawn event hands over the same level.)
        Zombie self = (Zombie) (Object) this;
        MagicHatZombieHandler.tryEquipMagicHat(self, level.getRandom());
    }
}
