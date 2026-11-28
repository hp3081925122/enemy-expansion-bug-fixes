package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.configuration.BetterConfigConfiguration;
import net.mcreator.enemyexpansion.entity.CrawlerEntity;
import net.mcreator.enemyexpansion.entity.FallerEntity;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.mcreator.enemyexpansion.entity.InvisicreeperEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.procedures.ExplosiveLaunchCountdownProcedure;
import net.mcreator.enemyexpansion.procedures.ExplosiveLaunchHappensProcedure;
import net.mcreator.enemyexpansion.procedures.ExplosiveLaunchStartedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ExplosiveLaunch 全部 3 个过程（MCR-34 / MCR-35 / MCR-43 / 等级失效）：
 * 1. ExplosiveLaunchCountdownProcedure：原生 sendParticles 替代 Brigadier /particle 命令；
 * 2. ExplosiveLaunchStartedProcedure：仅服务端播一次引信音效与营火信号烟粒子，消除双端重复音效；
 * 3. ExplosiveLaunchHappensProcedure：从 EXPIRING_EFFECT_AMPLIFIER 恢复真实效果等级，单次随机均匀四方向弹射并同步速度，
 *    原生构造 InvisicreeperEntity 与本地化名称替代 4 处 Brigadier /summon。
 */
public final class ExplosiveLaunchProceduresMixin {

    private ExplosiveLaunchProceduresMixin() {
    }

    @Mixin(value = ExplosiveLaunchCountdownProcedure.class, remap = false)
    public abstract static class ExplosiveLaunchCountdownMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$nativeCountdownParticle(
                LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world instanceof ServerLevel serverLevel && serverLevel.random.nextFloat() < 0.3F) {
                serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    @Mixin(value = ExplosiveLaunchStartedProcedure.class, remap = false)
    public abstract static class ExplosiveLaunchStartedMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$serverOnlyStartSound(
                LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world instanceof ServerLevel serverLevel) {
                SoundEvent primed = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.tnt.primed"));
                if (primed != null) {
                    serverLevel.playSound(null, BlockPos.containing(x, y, z), primed, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y, z, 10, 0.3, 0.3, 0.3, 1.0);
            }
        }
    }

    @Mixin(value = ExplosiveLaunchHappensProcedure.class, remap = false)
    public abstract static class ExplosiveLaunchHappensMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$nativeExplosiveLaunch(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            Integer cachedAmp = EeBugFixHelper.EXPIRING_EFFECT_AMPLIFIER.get();
            int amp = cachedAmp != null ? cachedAmp : -1;
            if (amp < 0 && entity instanceof LivingEntity living) {
                MobEffectInstance inst = living.getEffect(EnemyexpansionModMobEffects.EXPLOSIVE_LAUNCH.get());
                if (inst != null) {
                    amp = inst.getAmplifier();
                }
            }
            if (amp < 0) {
                amp = 0;
            }

            // 单次随机均匀四方向弹射，保留原式 0.1 * (amp + 1) 并强制同步速度到客户端
            double power = 0.1 * (amp + 1);
            Vec3 velocity = switch (serverLevel.random.nextInt(4)) {
                case 0 -> new Vec3(0.0, power, power);
                case 1 -> new Vec3(0.0, power, -power);
                case 2 -> new Vec3(power, power, 0.0);
                default -> new Vec3(-power, power, 0.0);
            };
            entity.setDeltaMovement(velocity);
            entity.hurtMarked = true;

            byte radius;
            Component customName;
            boolean localize = EeBugFixConfig.isLocalizeHardcodedTooltipsEnabled();
            if (entity instanceof IntruderEntity) {
                radius = 4;
                customName = localize ? Component.translatable("entity.enemyexpansion.intruder") : Component.literal("Intruder");
            } else if (entity instanceof CrawlerEntity) {
                radius = 3;
                customName = localize ? Component.translatable("entity.enemyexpansion.crawler") : Component.literal("Crawler");
            } else if (entity instanceof FallerEntity) {
                radius = 2;
                customName = localize ? Component.translatable("entity.enemyexpansion.faller") : Component.literal("Faller");
            } else {
                radius = 1;
                customName = Component.literal("Explosion");
            }

            InvisicreeperEntity creeper = EnemyexpansionModEntities.INVISICREEPER.get().create(serverLevel);
            if (creeper != null) {
                creeper.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
                CompoundTag nbt = new CompoundTag();
                creeper.addAdditionalSaveData(nbt);
                nbt.putShort("Fuse", (short) 1);
                nbt.putByte("ExplosionRadius", radius);
                nbt.putBoolean("ignited", true);
                creeper.readAdditionalSaveData(nbt);
                creeper.setSilent(true);
                creeper.setNoAi(true);
                creeper.setHealth(1.0F);
                creeper.setCustomName(customName);
                serverLevel.addFreshEntity(creeper);
            }

            if (!Boolean.TRUE.equals(BetterConfigConfiguration.CREEPSDONTDIEEXPLODING.get())
                    && entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.CARDIAC.get(), 1, 0));
            }
        }
    }
}
