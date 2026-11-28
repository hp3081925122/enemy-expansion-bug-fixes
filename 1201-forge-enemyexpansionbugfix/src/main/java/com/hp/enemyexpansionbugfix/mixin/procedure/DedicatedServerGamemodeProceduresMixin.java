package com.hp.enemyexpansionbugfix.mixin.procedure;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import static com.hp.enemyexpansionbugfix.helper.EeProcedureHelper.*;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.configuration.BetterConfigConfiguration;
import net.mcreator.enemyexpansion.entity.CrawlerEntity;
import net.mcreator.enemyexpansion.entity.FallerEntity;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.mcreator.enemyexpansion.entity.MeatureEntity;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.TrollenragedEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.init.EnemyexpansionModSounds;
import net.mcreator.enemyexpansion.procedures.CrawlerCollideProcedure;
import net.mcreator.enemyexpansion.procedures.TrollEnragedHurtProcedure;
import net.mcreator.enemyexpansion.procedures.TrollHurtProcedure;
import net.mcreator.enemyexpansion.procedures.TrollPetrificationProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 3 处专用服务端必崩（MCR-03）的过程类，并同步修补巨魔受击回调中的全实体轰飞、
 * 石化后未终止、陈旧坐标、召唤无上限及强行拉仇恨等连锁缺陷。
 */
public final class DedicatedServerGamemodeProceduresMixin {

    private DedicatedServerGamemodeProceduresMixin() {
    }

    /**
     * 修复 CrawlerCollideProcedure：彻底移除 Minecraft.getInstance() 客户端硬引用，改为双端安全的服务端模式判定。
     */
    @Mixin(value = CrawlerCollideProcedure.class, remap = false)
    public static abstract class CrawlerCollideProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixCrawlerCollide(Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || sourceentity == null || entity.level().isClientSide()) {
                return;
            }
            if (!entity.isAlive() || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (!EeBugFixHelper.isSurvivalOrAdventure(sourceentity)) {
                return;
            }
            MobEffect launchEffect = EnemyexpansionModMobEffects.EXPLOSIVE_LAUNCH.get();
            if (living.hasEffect(launchEffect)) {
                return;
            }
            if (entity instanceof CrawlerEntity || entity instanceof FallerEntity) {
                living.addEffect(new MobEffectInstance(launchEffect, 40, 1, false, false));
            } else if (entity instanceof IntruderEntity) {
                living.addEffect(new MobEffectInstance(launchEffect, 40, 0, false, false));
            }
        }
    }

    /**
     * 修复 TrollHurtProcedure：移除专服必崩的客户端游戏模式检测，补齐石化判活、实时坐标、LivingEntity 扫描与召唤上限。
     */
    @Mixin(value = TrollHurtProcedure.class, remap = false)
    public static abstract class TrollHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTrollHurt(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || sourceentity == null) {
                return;
            }
            // 日照石化优先结算；若已石化移除则立即终止后续吼叫与延迟任务
            TrollPetrificationProcedure.execute(world, x, y, z, entity, sourceentity);
            if (entity.isRemoved() || !entity.isAlive() || !(entity instanceof TrollEntity troll)) {
                return;
            }
            MobEffect metamorphosis = EnemyexpansionModMobEffects.METAMORPHOSIS.get();
            if (troll.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
                if (troll.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                        && !troll.hasEffect(MobEffects.POISON)
                        && !troll.hasEffect(metamorphosis)) {
                    troll.addEffect(new MobEffectInstance(metamorphosis, 5, 0, false, false));
                }
                return;
            }

            troll.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 4));
            troll.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            troll.setAnimation("roar");

            EnemyexpansionMod.queueServerWork(10, () -> {
                if (!troll.isAlive() || troll.isRemoved() || !(troll.level() instanceof ServerLevel serverLevel)) {
                    return;
                }
                Vec3 center = troll.position();
                BlockPos pos = troll.blockPosition();
                serverLevel.playSound(null, pos, EnemyexpansionModSounds.TROLL_ROAR.get(), SoundSource.HOSTILE, 1.0F, 1.0F);

                if (serverLevel.getRandom().nextDouble() < 0.05
                        && EeBugFixHelper.canSummonMoreNearby(serverLevel, center.x, center.y, center.z, MeatureEntity.class)) {
                    Entity spawned = EnemyexpansionModEntities.MEATURE.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                    if (spawned != null) {
                        spawned.setDeltaMovement(0.0, 0.0, 0.0);
                    }
                    playServerSound(serverLevel, pos, SOUND_ZOMBIE_CONVERTED_TO_DROWNED, SoundSource.HOSTILE, 1.0F, 1.0F);
                }

                // 仅扫描存活生物并排除巨魔自身及创造/旁观玩家，保留推开击飞，不强行拉取友好生物仇恨
                double vx = Math.sin(Math.toRadians(troll.getYRot() + 180.0F)) * 1.6;
                double vz = Math.cos(Math.toRadians(troll.getYRot())) * 1.6;
                AABB box = new AABB(center, center).inflate(5.0);
                for (LivingEntity target : serverLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        box,
                        candidate -> candidate != troll
                                && !(candidate instanceof TrollEntity)
                                && candidate.isAlive()
                                && !EeBugFixHelper.isCreativeOrSpectator(candidate)
                )) {
                    target.setDeltaMovement(vx, 0.65, vz);
                    target.hurtMarked = true;
                }

                if (serverLevel.getRandom().nextDouble() < BetterConfigConfiguration.TROLLBECOMESENRAGED.get() / 100.0
                        && !troll.hasEffect(metamorphosis)) {
                    troll.addEffect(new MobEffectInstance(metamorphosis, 18, 0, false, false));
                }
            });
        }
    }

    /**
     * 修复 TrollEnragedHurtProcedure：移除专服必崩的客户端游戏模式检测，补齐石化判活、实时坐标、LivingEntity 扫描与召唤上限。
     */
    @Mixin(value = TrollEnragedHurtProcedure.class, remap = false)
    public static abstract class TrollEnragedHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTrollEnragedHurt(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || sourceentity == null) {
                return;
            }
            // 日照石化优先结算；若已石化移除则立即终止后续吼叫与延迟任务
            TrollPetrificationProcedure.execute(world, x, y, z, entity, sourceentity);
            if (entity.isRemoved() || !entity.isAlive() || !(entity instanceof TrollenragedEntity troll)) {
                return;
            }

            troll.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 0));
            troll.setAnimation("roar");

            MobEffect metamorphosis = EnemyexpansionModMobEffects.METAMORPHOSIS.get();
            EnemyexpansionMod.queueServerWork(10, () -> {
                if (!troll.isAlive() || troll.isRemoved() || !(troll.level() instanceof ServerLevel serverLevel)) {
                    return;
                }
                Vec3 center = troll.position();
                BlockPos pos = troll.blockPosition();
                serverLevel.playSound(null, pos, EnemyexpansionModSounds.TROLL_ROAR.get(), SoundSource.HOSTILE, 1.0F, 1.0F);

                if (serverLevel.getRandom().nextDouble() < 0.05
                        && EeBugFixHelper.canSummonMoreNearby(serverLevel, center.x, center.y, center.z, MeatureEntity.class)) {
                    Entity spawned = EnemyexpansionModEntities.MEATURE.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                    if (spawned != null) {
                        spawned.setDeltaMovement(0.0, 0.0, 0.0);
                    }
                    playServerSound(serverLevel, pos, SOUND_ZOMBIE_CONVERTED_TO_DROWNED, SoundSource.HOSTILE, 1.0F, 1.0F);
                }

                // 仅扫描存活生物并排除狂暴巨魔自身及创造/旁观玩家，保留推开击飞，不强行拉取友好生物仇恨
                double vx = Math.sin(Math.toRadians(troll.getYRot() + 180.0F)) * 1.6;
                double vz = Math.cos(Math.toRadians(troll.getYRot())) * 1.6;
                AABB box = new AABB(center, center).inflate(5.0);
                for (LivingEntity target : serverLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        box,
                        candidate -> candidate != troll
                                && !(candidate instanceof TrollenragedEntity)
                                && candidate.isAlive()
                                && !EeBugFixHelper.isCreativeOrSpectator(candidate)
                )) {
                    target.setDeltaMovement(vx, 0.65, vz);
                    target.hurtMarked = true;
                }

                if (serverLevel.getRandom().nextDouble() < BetterConfigConfiguration.ENRAGEDBECOMESTROLL.get() / 100.0
                        && !troll.hasEffect(metamorphosis)) {
                    troll.addEffect(new MobEffectInstance(metamorphosis, 18, 0, false, false));
                }
            });
        }
    }
}
