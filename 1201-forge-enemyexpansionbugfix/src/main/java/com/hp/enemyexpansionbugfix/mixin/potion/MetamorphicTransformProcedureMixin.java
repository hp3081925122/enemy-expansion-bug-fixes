package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.configuration.BetterConfigConfiguration;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.TrollenragedEntity;
import net.mcreator.enemyexpansion.entity.VampbiterEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.procedures.MetamorphicTransformProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MetamorphicTransformProcedure（MCR-16 / MCR-25 / MCR-34 / MCR-35）：
 * 完整保留 5 种形态变身分支与配置概率，仅在服务端、实体存活未移除、无 Morphlocked 且获得一次性占位锁时执行；
 * 以原生 EntityType#create + finalizeSpawn 替换全部 Brigadier /summon，精确继承命名、持久性、仇恨目标与血量，
 * 并仅在 addFreshEntity 成功后移除旧实体。
 */
@Mixin(value = MetamorphicTransformProcedure.class, remap = false)
public abstract class MetamorphicTransformProcedureMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void eebugfix$nativeMetamorphicTransform(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
            return;
        }
        if (entity instanceof LivingEntity living && living.hasEffect(EnemyexpansionModMobEffects.MORPHLOCKED.get())) {
            return;
        }
        boolean isMorphable = entity instanceof VampireEntity
                || entity instanceof VampflyerEntity
                || entity instanceof VampbiterEntity
                || entity instanceof TrollEntity
                || entity instanceof TrollenragedEntity;
        if (!isMorphable) {
            return;
        }
        if (!EeBugFixHelper.tryAcquireOneShotLock(entity)) {
            return;
        }

        try {
            double biterChance = BetterConfigConfiguration.VAMPIRETOBITER.get() / 100.0;
            if (entity instanceof VampireEntity) {
                if (serverLevel.random.nextDouble() > biterChance) {
                    eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.VAMPFLYER.get(), true, -1.0F, false);
                } else {
                    eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.VAMPBITER.get(), false, 4.0F, false);
                }
            } else if (entity instanceof VampflyerEntity) {
                if (serverLevel.random.nextDouble() > biterChance) {
                    eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.VAMPIRE.get(), true, -1.0F, false);
                } else {
                    eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.VAMPBITER.get(), false, 4.0F, false);
                }
            } else if (entity instanceof VampbiterEntity) {
                if (serverLevel.random.nextFloat() < 0.5F) {
                    eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.VAMPIRE.get(), false, -1.0F, true);
                } else {
                    eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.VAMPFLYER.get(), false, -1.0F, true);
                }
            } else if (entity instanceof TrollEntity) {
                eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.TROLLENRAGED.get(), true, -1.0F, false);
            } else if (entity instanceof TrollenragedEntity) {
                eebugfix$transformMob(serverLevel, entity, EnemyexpansionModEntities.TROLL.get(), true, -1.0F, false);
            }
        } finally {
            EeBugFixHelper.releaseOneShotLock(entity);
        }
    }

    @Unique
    private static void eebugfix$transformMob(
            ServerLevel serverLevel,
            Entity oldEntity,
            EntityType<? extends Mob> targetType,
            boolean keepOldHealth,
            float fixedHealth,
            boolean randomYaw
    ) {
        Mob newMob = targetType.create(serverLevel);
        if (newMob == null) {
            return;
        }
        float yRot = randomYaw ? serverLevel.random.nextFloat() * 360.0F : oldEntity.getYRot();
        float xRot = randomYaw ? 0.0F : oldEntity.getXRot();
        newMob.moveTo(oldEntity.getX(), oldEntity.getY(), oldEntity.getZ(), yRot, xRot);
        ForgeEventFactory.onFinalizeSpawn(newMob,
                serverLevel,
                serverLevel.getCurrentDifficultyAt(newMob.blockPosition()),
                MobSpawnType.MOB_SUMMONED,
                null,
                null
        );

        if (oldEntity.hasCustomName()) {
            newMob.setCustomName(oldEntity.getCustomName());
            newMob.setCustomNameVisible(oldEntity.isCustomNameVisible());
        }
        if (oldEntity instanceof Mob oldMob) {
            if (oldMob.isPersistenceRequired()) {
                newMob.setPersistenceRequired();
            }
            LivingEntity target = oldMob.getTarget();
            if (target != null && target.isAlive()) {
                newMob.setTarget(target);
            }
        }

        if (keepOldHealth && oldEntity instanceof LivingEntity oldLiving) {
            float hp = Math.max(1.0F, Math.min(oldLiving.getHealth(), newMob.getMaxHealth()));
            newMob.setHealth(hp);
        } else if (fixedHealth > 0.0F) {
            newMob.setHealth(Math.max(1.0F, Math.min(fixedHealth, newMob.getMaxHealth())));
        }

        serverLevel.addFreshEntity(newMob);
        if (EeBugFixHelper.hasJoinedLevel(serverLevel, newMob)) {
            oldEntity.discard();
        }
    }
}
