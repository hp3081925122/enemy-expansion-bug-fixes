package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.entity.VampbiterEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.procedures.BittenActiveProcedure;
import net.mcreator.enemyexpansion.procedures.BittenConversionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Bitten 药水相关过程（MCR-27 / MCR-36 / MCR-15 / MCR-16 / MCR-35）：
 * 1. BittenActiveProcedure：前置服务端判定，白天露天改用按阈值续期虚弱，消除每 tick 同步风暴；
 * 2. BittenConversionProcedure：仅服务端执行，跳过已驯服宠物，校验标签、密度上限与一次性占位锁，
 *    仅在成功生成 VampbiterEntity 后才播放单次音效并移除原实体。
 */
public final class BittenProceduresMixin {

    private BittenProceduresMixin() {
    }

    @Mixin(value = BittenActiveProcedure.class, remap = false)
    public abstract static class BittenActiveMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeBittenActive(
                LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity living) || !living.isAlive()) {
                return;
            }
            if (world instanceof Level level && level.isDay()
                    && world.canSeeSkyFromBelowWater(BlockPos.containing(x, y, z))) {
                    ((EeBugFixHelper.EffectTick) living).eeBugFix$deferWeakness();
            }
        }
    }

    @Mixin(value = BittenConversionProcedure.class, remap = false)
    public abstract static class BittenConversionMixin {

        @Unique
        private static final TagKey<EntityType<?>> EEBUGFIX_BITTEN_CONVERTABLE_TAG =
                TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("enemyexpansion", "bitten_convertable"));

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeBittenConversion(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (entity instanceof TamableAnimal tamable && tamable.isTame()) {
                return;
            }
            if (!entity.getType().is(EEBUGFIX_BITTEN_CONVERTABLE_TAG)) {
                return;
            }
            if (!EeBugFixHelper.canSummonMoreNearby(
                    serverLevel, entity.getX(), entity.getY(), entity.getZ(), VampbiterEntity.class)) {
                return;
            }
            if (!EeBugFixHelper.tryAcquireOneShotLock(entity)) {
                return;
            }
            try {
                BlockPos pos = BlockPos.containing(entity.getX(), entity.getY(), entity.getZ());
                Entity spawned = EnemyexpansionModEntities.VAMPBITER.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                if (!EeBugFixHelper.hasJoinedLevel(serverLevel, spawned)) {
                    return;
                }
                spawned.setDeltaMovement(0.0, 0.0, 0.0);
                SoundEvent convertSound = ForgeRegistries.SOUND_EVENTS.getValue(
                        new ResourceLocation("entity.zombie_villager.converted"));
                if (convertSound != null) {
                    serverLevel.playSound(null, pos, convertSound, SoundSource.HOSTILE, 1.0F, 1.0F);
                }
                entity.discard();
            } finally {
                EeBugFixHelper.releaseOneShotLock(entity);
            }
        }
    }
}
