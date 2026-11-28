package com.hp.enemyexpansionbugfix.mixin.procedure;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import static com.hp.enemyexpansionbugfix.helper.EeProcedureHelper.*;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.entity.CrawlerEntity;
import net.mcreator.enemyexpansion.entity.EquestrianEntity;
import net.mcreator.enemyexpansion.entity.LadybugEntity;
import net.mcreator.enemyexpansion.entity.ScorpionEntity;
import net.mcreator.enemyexpansion.entity.SluggerEntity;
import net.mcreator.enemyexpansion.entity.StarvedEntity;
import net.mcreator.enemyexpansion.entity.WaspEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.init.EnemyexpansionModSounds;
import net.mcreator.enemyexpansion.procedures.CrawlerHurtProcedure;
import net.mcreator.enemyexpansion.procedures.EquestrianHurtProcedure;
import net.mcreator.enemyexpansion.procedures.EquestrianReinforcementsProcedure;
import net.mcreator.enemyexpansion.procedures.FallerHurtProcedure;
import net.mcreator.enemyexpansion.procedures.HouseflyHurtProcedure;
import net.mcreator.enemyexpansion.procedures.HouseflyTickProcedure;
import net.mcreator.enemyexpansion.procedures.HuntsmanHurtProcedure;
import net.mcreator.enemyexpansion.procedures.IntruderHurtProcedure;
import net.mcreator.enemyexpansion.procedures.LadybugHurtProcedure;
import net.mcreator.enemyexpansion.procedures.OpenStarvedGUIProcedure;
import net.mcreator.enemyexpansion.procedures.SandstormActiveProcedure;
import net.mcreator.enemyexpansion.procedures.ScorpionHurtProcedure;
import net.mcreator.enemyexpansion.procedures.SluggerHurtProcedure;
import net.mcreator.enemyexpansion.procedures.StarvedGUIStolenFromProcedure;
import net.mcreator.enemyexpansion.procedures.StarvedHurtProcedure;
import net.mcreator.enemyexpansion.procedures.StarvedSpawnProcedure;
import net.mcreator.enemyexpansion.procedures.TarantulaHurtProcedure;
import net.mcreator.enemyexpansion.procedures.WaspHurtProcedure;
import net.mcreator.enemyexpansion.procedures.WaspTickProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITagManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复其余 19 个生物受击、每 tick 与 Starved 胃袋交互过程：
 * 统一补齐服务端端侧守卫（MCR-35）、收窄实体扫描类型（MCR-32）、延迟回调存活校验（MCR-01）、
 * 安全药水移除（MCR-27）、动画降频防风暴（MCR-38）、对称击飞与击退抗性及 Starved 危险死代码清理。
 */
public final class MobHurtAndMiscProceduresMixin {

    private MobHurtAndMiscProceduresMixin() {
    }

    /**
     * 修复 WaspHurtProcedure：仅服务端执行，收窄 16 格扫描为 WaspEntity.class（MCR-32），
     * 排除自身重复移除效果与覆写速度，延迟回调判活并修正等级随机上限截断。
     */
    @Mixin(value = WaspHurtProcedure.class, remap = false)
    public static abstract class WaspHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixWaspHurt(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            RandomSource random = serverLevel.getRandom();
            if (entity instanceof LivingEntity living) {
                EeBugFixHelper.removeEffectSafely(living, EnemyexpansionModMobEffects.SWIFT_FLIGHT.get());
            }
            entity.setDeltaMovement(new Vec3(Mth.nextDouble(random, -1.5, 1.5), 0.0, Mth.nextDouble(random, -1.5, 1.5)));
            entity.hurtMarked = true;

            if (!entity.isOnFire()) {
                Vec3 center = entity.position();
                AABB box = new AABB(center, center).inflate(16.0);
                for (WaspEntity wasp : serverLevel.getEntitiesOfClass(WaspEntity.class, box, Entity::isAlive)) {
                    if (wasp != entity) {
                        EeBugFixHelper.removeEffectSafely(wasp, EnemyexpansionModMobEffects.SWIFT_FLIGHT.get());
                        wasp.setDeltaMovement(new Vec3(Mth.nextDouble(random, -1.5, 1.5), 0.0, Mth.nextDouble(random, -1.5, 1.5)));
                        wasp.hurtMarked = true;
                    }
                    int delay = Mth.nextInt(random, 15, 25);
                    EnemyexpansionMod.queueServerWork(delay, () -> {
                        if (!wasp.isAlive() || wasp.isRemoved() || wasp.level().isClientSide()) {
                            return;
                        }
                        RandomSource cbRand = wasp.getRandom();
                        wasp.addEffect(new MobEffectInstance(
                                EnemyexpansionModMobEffects.SWIFT_FLIGHT.get(),
                                Mth.nextInt(cbRand, 40, 80),
                                Mth.nextInt(cbRand, 0, 2),
                                false,
                                false
                        ));
                        wasp.setTexture("wasp_hostile");
                    });
                }
            }
        }
    }

    /**
     * 修复 WaspTickProcedure：仅服务端执行，且仅在未处于 sprint 动画时按间隔触发，消除每 tick 同步包风暴（MCR-38）。
     */
    @Mixin(value = WaspTickProcedure.class, remap = false)
    public static abstract class WaspTickProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixWaspTick(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof WaspEntity wasp) || wasp.level().isClientSide() || !wasp.isAlive()) {
                return;
            }
            if (wasp.hasEffect(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get())
                    && wasp.tickCount % 10 == 0
                    && !"sprint".equals(wasp.getSyncedAnimation())
                    && !"sprint".equals(wasp.animationprocedure)) {
                wasp.setAnimation("sprint");
            }
        }
    }

    /**
     * 修复 EquestrianHurtProcedure：仅服务端掷骰与执行，111 tick 回调校验存活并使用实时坐标喷粒子（MCR-01 / MCR-35）。
     */
    @Mixin(value = EquestrianHurtProcedure.class, remap = false)
    public static abstract class EquestrianHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixEquestrianHurt(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (entity instanceof EquestrianEntity equestrian) {
                equestrian.setTexture("equestrian_panicked");
                equestrian.setAnimation("panicked");
            }
            if (serverLevel.getRandom().nextDouble() < 0.2) {
                EquestrianReinforcementsProcedure.execute(serverLevel, entity.getX(), entity.getY(), entity.getZ(), entity, sourceentity);
            }
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 0, false, false));
            }
            EnemyexpansionMod.queueServerWork(111, () -> {
                if (!entity.isAlive() || entity.isRemoved() || !(entity.level() instanceof ServerLevel cbLevel)) {
                    return;
                }
                if (entity instanceof LivingEntity liv && liv.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    return;
                }
                if (entity instanceof EquestrianEntity equestrian) {
                    equestrian.setTexture("equestrian");
                }
                cbLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, entity.getX(), entity.getY(), entity.getZ(), 5, 1.0, 1.0, 1.0, 0.6);
            });
        }
    }

    /**
     * 修复 EquestrianReinforcementsProcedure：仅服务端执行，将 32 立方全实体扫描收窄为 Zombie.class 并去除排序，
     * 排除自身、幼年僵尸与创造/旁观玩家（MCR-32 / MCR-35）。
     */
    @Mixin(value = EquestrianReinforcementsProcedure.class, remap = false)
    public static abstract class EquestrianReinforcementsProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixEquestrianReinforcements(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null || !entity.isAlive()) {
                return;
            }
            playServerSound(serverLevel, BlockPos.containing(x, y, z), SOUND_BELL_USE, SoundSource.HOSTILE, 2.0F, 1.0F);
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 1, false, true));
            }
            LivingEntity validTarget = (sourceentity instanceof LivingEntity liv && liv.isAlive() && !EeBugFixHelper.isCreativeOrSpectator(liv))
                    ? liv
                    : null;
            Vec3 center = new Vec3(x, y, z);
            AABB box = new AABB(center, center).inflate(16.0);
            for (Zombie zombie : serverLevel.getEntitiesOfClass(Zombie.class, box, candidate -> candidate.isAlive() && !candidate.isBaby() && candidate != entity)) {
                if (validTarget != null && validTarget != zombie) {
                    zombie.setTarget(validTarget);
                }
                zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 110, 1, false, true));
                zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 210, 0, false, true));
            }
        }
    }

    /**
     * 修复 HouseflyHurtProcedure：仅服务端执行，安全移除 SWIFT_FLIGHT，标记速度同步，20 tick 回调校验存活。
     */
    @Mixin(value = HouseflyHurtProcedure.class, remap = false)
    public static abstract class HouseflyHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixHouseflyHurt(LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || sourceentity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (entity instanceof LivingEntity living) {
                EeBugFixHelper.removeEffectSafely(living, EnemyexpansionModMobEffects.SWIFT_FLIGHT.get());
            }
            entity.setDeltaMovement(new Vec3(
                    Math.sin(Math.toRadians(sourceentity.getYRot() + 180.0F)) * 2.5,
                    -0.3,
                    Math.cos(Math.toRadians(sourceentity.getYRot())) * 2.5
            ));
            entity.hurtMarked = true;
            EnemyexpansionMod.queueServerWork(20, () -> {
                if (!entity.isAlive() || entity.isRemoved() || entity.level().isClientSide()) {
                    return;
                }
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get(), 60, 0));
                }
            });
        }
    }

    /**
     * 修复 HouseflyTickProcedure：仅服务端随机扰动速度并标记同步，消除客户端/服务端拉扯抖动（MCR-35）。
     */
    @Mixin(value = HouseflyTickProcedure.class, remap = false)
    public static abstract class HouseflyTickProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixHouseflyTick(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || entity.level().isClientSide() || !entity.isAlive()) {
                return;
            }
            if (entity instanceof LivingEntity living && living.hasEffect(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get())) {
                return;
            }
            RandomSource random = entity.level().getRandom();
            if (random.nextDouble() < 0.05) {
                entity.setDeltaMovement(new Vec3(
                        Mth.nextDouble(random, -0.5, 0.5),
                        Mth.nextDouble(random, -0.3, 0.25),
                        Mth.nextDouble(random, -0.5, 0.5)
                ));
                entity.hurtMarked = true;
            }
        }
    }

    /**
     * 修复 HuntsmanHurtProcedure：仅服务端执行，修正 X/Z 轴击飞系数不对称（统一 1.5），尊重击退抗性并同步速度。
     */
    @Mixin(value = HuntsmanHurtProcedure.class, remap = false)
    public static abstract class HuntsmanHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixHuntsmanHurt(Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || sourceentity == null || entity.level().isClientSide() || !entity.isAlive()) {
                return;
            }
            double scale = getKnockbackScale(entity);
            if (scale <= 0.0) {
                return;
            }
            entity.setDeltaMovement(new Vec3(
                    Math.sin(Math.toRadians(sourceentity.getYRot() + 180.0F)) * 1.5 * scale,
                    (Math.sin(Math.toRadians(-sourceentity.getXRot())) + 0.5) * scale,
                    Math.cos(Math.toRadians(sourceentity.getYRot())) * 1.5 * scale
            ));
            entity.hurtMarked = true;
        }
    }

    /**
     * 修复 IntruderHurtProcedure：仅服务端且确实持有迅捷效果时才安全移除（MCR-27 / MCR-35）。
     */
    @Mixin(value = IntruderHurtProcedure.class, remap = false)
    public static abstract class IntruderHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixIntruderHurt(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity instanceof LivingEntity living && !living.level().isClientSide()) {
                EeBugFixHelper.removeEffectSafely(living, MobEffects.MOVEMENT_SPEED);
            }
        }
    }

    /**
     * 修复 CrawlerHurtProcedure：仅服务端执行，受击退抗性影响并同步速度。
     */
    @Mixin(value = CrawlerHurtProcedure.class, remap = false)
    public static abstract class CrawlerHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixCrawlerHurt(Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof CrawlerEntity crawler) || sourceentity == null || crawler.level().isClientSide() || !crawler.isAlive()) {
                return;
            }
            double scale = getKnockbackScale(crawler);
            if (scale <= 0.0) {
                return;
            }
            crawler.setDeltaMovement(new Vec3(
                    Math.sin(Math.toRadians(sourceentity.getYRot() + 180.0F)) * 2.0 * scale,
                    0.3 * scale,
                    Math.cos(Math.toRadians(sourceentity.getYRot())) * 2.0 * scale
            ));
            crawler.hurtMarked = true;
        }
    }

    /**
     * 修复 FallerHurtProcedure：仅服务端执行，受击退抗性影响并同步速度。
     */
    @Mixin(value = FallerHurtProcedure.class, remap = false)
    public static abstract class FallerHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixFallerHurt(Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || sourceentity == null || entity.level().isClientSide() || !entity.isAlive()) {
                return;
            }
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
            }
            double scale = getKnockbackScale(entity);
            if (scale > 0.0) {
                entity.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(sourceentity.getYRot() + 180.0F)) * 2.0 * scale,
                        2.0 * scale,
                        Math.cos(Math.toRadians(sourceentity.getYRot())) * 2.0 * scale
                ));
                entity.hurtMarked = true;
            }
        }
    }

    /**
     * 修复 LadybugHurtProcedure：仅服务端且未取消时执行，单端掷骰，已转化为 zadybug 后不再受击无限回满血。
     */
    @Mixin(value = LadybugHurtProcedure.class, remap = false)
    public static abstract class LadybugHurtProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixLadybugHurt(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity.level() instanceof ServerLevel serverLevel) || !entity.isAlive()) {
                return;
            }
            Entity sourceentity = event.getSource() != null ? event.getSource().getEntity() : null;
            if (sourceentity == null) {
                return;
            }

            if (entity instanceof Spider && sourceentity instanceof LadybugEntity) {
                playServerSound(serverLevel, entity.blockPosition(), SOUND_GENERIC_EAT, SoundSource.HOSTILE, 1.0F, 1.0F);
            }

            if (sourceentity instanceof Zombie && entity instanceof LadybugEntity ladybug) {
                boolean alreadyZombified = "zadybug".equals(ladybug.getTexture()) || ladybug.hasEffect(MobEffects.WITHER);
                if (!alreadyZombified && serverLevel.getRandom().nextDouble() < 0.1) {
                    ladybug.setTexture("zadybug");
                    playServerSound(serverLevel, ladybug.blockPosition(), SOUND_HUSK_CONVERTED, SoundSource.HOSTILE, 1.0F, 1.0F);
                    ladybug.setHealth(ladybug.getMaxHealth());
                    ladybug.addEffect(new MobEffectInstance(MobEffects.WITHER, 50000, 0, false, false));
                    ladybug.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 50000, 0, false, false));
                    ladybug.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50000, 0, false, false));
                    ladybug.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50000, 0, false, false));
                }
            }

            if (entity instanceof LadybugEntity ladybug
                    && ladybug.hasEffect(MobEffects.WITHER)
                    && !"zadybug".equals(ladybug.getTexture())) {
                ladybug.setTexture("zadybug");
            }
        }
    }

    /**
     * 修复 SandstormActiveProcedure：仅服务端触发粒子事件，悬空跳过空气块避免无效噪音（MCR-35）。
     */
    @Mixin(value = SandstormActiveProcedure.class, remap = false)
    public static abstract class SandstormActiveProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixSandstormActive(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel)) {
                return;
            }
            if (serverLevel.getRandom().nextDouble() >= 0.1) {
                return;
            }
            BlockPos belowPos = BlockPos.containing(x, y - 1.0, z);
            BlockState belowState = serverLevel.getBlockState(belowPos);
            if (belowState.isAir()) {
                return;
            }
            serverLevel.levelEvent(2001, BlockPos.containing(x, y, z), Block.getId(belowState));
        }
    }

    /**
     * 修复 ScorpionHurtProcedure：仅服务端执行，过滤已取消事件、零伤、举盾格挡与创造/旁观玩家。
     */
    @Mixin(value = ScorpionHurtProcedure.class, remap = false)
    public static abstract class ScorpionHurtProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixScorpionHurt(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide() || !entity.isAlive()) {
                return;
            }
            Entity sourceentity = event.getSource() != null ? event.getSource().getEntity() : null;
            if (sourceentity == null) {
                return;
            }
            if (entity instanceof ScorpionEntity) {
                if (event.getAmount() <= 0.0F) {
                    return;
                }
                entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0));
                entity.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.SANDSTORM.get(), 120, 0));
            } else if (sourceentity instanceof ScorpionEntity) {
                if (EeBugFixHelper.isCreativeOrSpectator(entity)
                        || entity.isDamageSourceBlocked(event.getSource())
                        || entity.isBlocking()) {
                    return;
                }
                entity.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
            }
        }
    }

    /**
     * 修复 SluggerHurtProcedure：仅服务端执行，兼容 AbstractArrow，10 tick 延迟回调校验实体存活。
     */
    @Mixin(value = SluggerHurtProcedure.class, remap = false)
    public static abstract class SluggerHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixSluggerHurt(LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || sourceentity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (!entity.isOnFire() && (sourceentity instanceof LivingEntity || sourceentity instanceof AbstractArrow)) {
                if (EeBugFixHelper.isCreativeOrSpectator(sourceentity)) {
                    return;
                }
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 24, 6));
                }
                EnemyexpansionMod.queueServerWork(10, () -> {
                    if (entity.isAlive() && !entity.isRemoved() && entity instanceof SluggerEntity slugger) {
                        slugger.setAnimation("charge_used");
                    }
                });
            }
        }
    }

    /**
     * 修复 StarvedHurtProcedure：仅服务端执行，移除危险的 Player.getInventory().clearContent() 死代码。
     */
    @Mixin(value = StarvedHurtProcedure.class, remap = false)
    public static abstract class StarvedHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixStarvedHurt(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || entity.level().isClientSide() || entity instanceof Player || !entity.isAlive()) {
                return;
            }
            ItemStack sand = new ItemStack(Blocks.SAND, 1);
            entity.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(capability -> {
                if (capability instanceof IItemHandlerModifiable modHandler) {
                    modHandler.setStackInSlot(0, sand);
                }
            });
        }
    }

    /**
     * 修复 StarvedSpawnProcedure：仅服务端执行，复用世界随机源，避免标签为空时对 AIR 调用 setCount(1)。
     */
    @Mixin(value = StarvedSpawnProcedure.class, remap = false)
    public static abstract class StarvedSpawnProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixStarvedSpawn(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || entity.level().isClientSide()) {
                return;
            }
            Item chosen = Items.AIR;
            ITagManager<Item> tags = ForgeRegistries.ITEMS.tags();
            if (tags != null) {
                chosen = tags.getTag(TAG_STARVED_STOMACH).getRandomElement(entity.level().getRandom()).orElse(Items.AIR);
            }
            ItemStack stack = chosen == Items.AIR ? ItemStack.EMPTY : new ItemStack(chosen, 1);
            entity.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(capability -> {
                if (capability instanceof IItemHandlerModifiable modHandler) {
                    modHandler.setStackInSlot(0, stack);
                }
            });
        }
    }

    /**
     * 修复 OpenStarvedGUIProcedure：仅服务端执行并播放单次音效，删除无用的 ServerPlayer 死代码，
     * 20 tick 延迟设仇恨回调校验双方存活并排除创造/旁观玩家（MCR-01 / MCR-35）。
     */
    @Mixin(value = OpenStarvedGUIProcedure.class, remap = false)
    public static abstract class OpenStarvedGUIProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixOpenStarvedGui(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null) {
                return;
            }
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            serverLevel.playSound(null, entity.blockPosition(), EnemyexpansionModSounds.STARVED_CHOMP.get(), SoundSource.PLAYERS, 1.0F, 2.0F);
            if (entity instanceof StarvedEntity starved) {
                starved.setAnimation("opened");
            }
            EnemyexpansionMod.queueServerWork(20, () -> {
                if (!entity.isAlive() || entity.isRemoved() || !sourceentity.isAlive() || sourceentity.isRemoved()) {
                    return;
                }
                if (EeBugFixHelper.isCreativeOrSpectator(sourceentity)) {
                    return;
                }
                if (entity instanceof Mob mob && sourceentity instanceof LivingEntity targetLiving) {
                    mob.setTarget(targetLiving);
                }
            });
        }
    }

    /**
     * 修复 StarvedGUIStolenFromProcedure：仅服务端广播单次音效，消除客户端本地+服务端广播造成的双重音效（MCR-35）。
     */
    @Mixin(value = StarvedGUIStolenFromProcedure.class, remap = false)
    public static abstract class StarvedGUIStolenFromProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixStarvedStolenSound(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, BlockPos.containing(x, y, z), EnemyexpansionModSounds.STARVED_CHOMP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    /**
     * 修复 TarantulaHurtProcedure：仅服务端执行，20 tick 延迟施加缓慢 IV 回调校验存活（MCR-01 / MCR-35）。
     */
    @Mixin(value = TarantulaHurtProcedure.class, remap = false)
    public static abstract class TarantulaHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTarantulaHurt(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, 5));
            }
            if (entity.isVehicle()) {
                EnemyexpansionMod.queueServerWork(20, () -> {
                    if (!entity.isAlive() || entity.isRemoved() || entity.level().isClientSide()) {
                        return;
                    }
                    if (entity instanceof LivingEntity living) {
                        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3, false, false));
                    }
                });
            }
        }
    }
}
