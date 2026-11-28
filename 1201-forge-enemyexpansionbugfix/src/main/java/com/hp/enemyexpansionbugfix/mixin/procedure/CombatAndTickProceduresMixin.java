package com.hp.enemyexpansionbugfix.mixin.procedure;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import static com.hp.enemyexpansionbugfix.helper.EeProcedureHelper.*;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.configuration.BetterConfigConfiguration;
import net.mcreator.enemyexpansion.entity.DirewolfEntity;
import net.mcreator.enemyexpansion.entity.FallerEntity;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.GoblinEntity;
import net.mcreator.enemyexpansion.entity.GoblinFearEntity;
import net.mcreator.enemyexpansion.entity.LadybugEntity;
import net.mcreator.enemyexpansion.entity.MeatureEntity;
import net.mcreator.enemyexpansion.entity.SprinterEntity;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.TrollenragedEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.init.EnemyexpansionModSounds;
import net.mcreator.enemyexpansion.procedures.DireKillProcedure;
import net.mcreator.enemyexpansion.procedures.DireLeapProcedure;
import net.mcreator.enemyexpansion.procedures.FallerNukedProcedure;
import net.mcreator.enemyexpansion.procedures.FallerTickProcedure;
import net.mcreator.enemyexpansion.procedures.FlutterflyHurtProcedure;
import net.mcreator.enemyexpansion.procedures.FlutterflyKilledProcedure;
import net.mcreator.enemyexpansion.procedures.GoblinHurtProcedure;
import net.mcreator.enemyexpansion.procedures.GoblinStealProcedure;
import net.mcreator.enemyexpansion.procedures.LadybugTickProcedure;
import net.mcreator.enemyexpansion.procedures.MeatureKillsProcedure;
import net.mcreator.enemyexpansion.procedures.MeatureOnEntityTickUpdateProcedure;
import net.mcreator.enemyexpansion.procedures.MeatureSpawnProcedure;
import net.mcreator.enemyexpansion.procedures.PhantasmBootsSpeedProcedure;
import net.mcreator.enemyexpansion.procedures.PhantasmCapeResistanceProcedure;
import net.mcreator.enemyexpansion.procedures.PhantasmCowlVisionProcedure;
import net.mcreator.enemyexpansion.procedures.PhantasmLeggingsJumpProcedure;
import net.mcreator.enemyexpansion.procedures.SpawnSilverfishProcedure;
import net.mcreator.enemyexpansion.procedures.SprinterHurtProcedure;
import net.mcreator.enemyexpansion.procedures.TrollPetrificationProcedure;
import net.mcreator.enemyexpansion.procedures.TrollsSpawnProcedure;
import net.mcreator.enemyexpansion.procedures.VampireAttackProcedure;
import net.mcreator.enemyexpansion.procedures.VampireHurtProcedure;
import net.mcreator.enemyexpansion.procedures.VampireIgnitionProcedure;
import net.mcreator.enemyexpansion.procedures.VampireLandsProcedure;
import net.mcreator.enemyexpansion.procedures.VampireTickProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

/**
 * 修复高危战斗、每 tick 性能风暴与状态机过程：
 * 含 Neruina #219 吸血鬼攻击并发修改崩服根因、吸血鬼系列过程、Faller/Ladybug CAVE_AIR 与风暴、
 * Flutterfly 双重触发、Phantasm 4 件套同步包风暴、Meature/Direwolf 命令刷屏、Sprinter/Goblin 贴图卡死与刷经验、
 * 蠹虫无限召唤（CF #51）及巨魔生成与石化。
 */
public final class CombatAndTickProceduresMixin {

    private CombatAndTickProceduresMixin() {
    }

    /**
     * 修复 VampireAttackProcedure（Neruina #219 崩服根因）：
     * 改为安全快照逐一移除效果（排除 MORPHLOCKED）彻底消除 HashMap$HashIterator.remove ConcurrentModificationException，
     * 盾牌格挡前置到咬合音效之前，增加 GoblinFear 密度上限，修正后退速度对称性与同步标记。
     */
    @Mixin(value = VampireAttackProcedure.class, remap = false)
    public static abstract class VampireAttackProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixVampireAttack(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity target = event.getEntity();
            if (!(target.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            Entity sourceentity = event.getSource() != null ? event.getSource().getEntity() : null;
            if (sourceentity == null) {
                return;
            }
            double x = target.getX();
            double y = target.getY();
            double z = target.getZ();

            if (!(sourceentity instanceof VampireEntity) && !(sourceentity instanceof VampflyerEntity)) {
                // 吸血鬼受击分支
                if (target instanceof VampireEntity || target instanceof VampflyerEntity) {
                    if (EeBugFixHelper.canSummonMoreNearby(serverLevel, x, y, z, GoblinFearEntity.class)) {
                        Entity fear = EnemyexpansionModEntities.GOBLIN_FEAR.get().spawn(
                                serverLevel, BlockPos.containing(x - 2.0, y, z - 2.0), MobSpawnType.MOB_SUMMONED
                        );
                        if (fear != null) {
                            fear.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                        }
                    }
                    VampireIgnitionProcedure.execute(serverLevel, x, y, z, target);
                }
                return;
            }

            // 吸血鬼攻击分支：先校验盾牌格挡再播放音效与施加状态
            if (target.isDamageSourceBlocked(event.getSource()) || target.isBlocking()) {
                return;
            }

            playServerSound(serverLevel, target.blockPosition(), SOUND_PHANTOM_BITE, SoundSource.HOSTILE, 1.0F, 1.0F);
            if (target.isAlive()) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, true));
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.BITTEN.get(), 200, 0, false, true));
            }

            if (sourceentity instanceof LivingEntity vampire && vampire.isAlive()) {
                // 亡灵吸血鬼受瞬间伤害可立即回血
                vampire.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 0, false, false));

                if (EeBugFixHelper.canSummonMoreNearby(serverLevel, x, y, z, GoblinFearEntity.class)) {
                    Entity fear = EnemyexpansionModEntities.GOBLIN_FEAR.get().spawn(
                            serverLevel, BlockPos.containing(x - 2.0, y, z - 2.0), MobSpawnType.MOB_SUMMONED
                    );
                    if (fear != null) {
                        fear.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                    }
                }

                // 安全快照清除效果（排除 MORPHLOCKED），根除 removeAllEffects 内部迭代器并发修改崩溃
                MobEffect morphlocked = EnemyexpansionModMobEffects.MORPHLOCKED.get();
                for (MobEffectInstance inst : new ArrayList<>(vampire.getActiveEffects())) {
                    MobEffect effect = inst.getEffect();
                    if (effect != morphlocked) {
                        vampire.removeEffect(effect);
                    }
                }

                vampire.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(target.getYRot() + 180.0F)) * 1.5,
                        Math.sin(Math.toRadians(-target.getXRot())) + 0.3,
                        Math.cos(Math.toRadians(target.getYRot())) * 1.5
                ));
                vampire.hurtMarked = true;
            }
        }
    }

    /**
     * 修复 VampireHurtProcedure：仅服务端执行，安全移除 SWIFT_FLIGHT，
     * 20 tick 回调校验存活并使用实时坐标，避免连击重复刷新 METAMORPHOSIS。
     */
    @Mixin(value = VampireHurtProcedure.class, remap = false)
    public static abstract class VampireHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixVampireHurt(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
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
            MobEffect metamorphosis = EnemyexpansionModMobEffects.METAMORPHOSIS.get();

            if (entity instanceof VampireEntity vampire) {
                if (serverLevel.getRandom().nextDouble() < BetterConfigConfiguration.VAMPIRETOFLYER.get() / 100.0
                        && !vampire.hasEffect(metamorphosis)) {
                    vampire.addEffect(new MobEffectInstance(metamorphosis, 20, 0, false, false));
                }
            }

            if (entity instanceof VampflyerEntity flyer) {
                EeBugFixHelper.removeEffectSafely(flyer, EnemyexpansionModMobEffects.SWIFT_FLIGHT.get());
                flyer.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(sourceentity.getYRot() + 180.0F)) * 2.0,
                        -0.3,
                        Math.cos(Math.toRadians(sourceentity.getYRot())) * 2.0
                ));
                flyer.hurtMarked = true;

                EnemyexpansionMod.queueServerWork(20, () -> {
                    if (!flyer.isAlive() || flyer.isRemoved() || !(flyer.level() instanceof ServerLevel cbLevel)) {
                        return;
                    }
                    playServerSound(cbLevel, flyer.blockPosition(), SOUND_PHANTOM_AMBIENT, SoundSource.HOSTILE, 1.0F, 2.0F);
                    flyer.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get(), 60, 2, false, true));
                });

                if (serverLevel.getRandom().nextDouble() < BetterConfigConfiguration.FLYERTOVAMPIRE.get() / 100.0
                        && !flyer.hasEffect(metamorphosis)) {
                    flyer.addEffect(new MobEffectInstance(metamorphosis, 20, 0, false, false));
                }
            }
        }
    }

    /**
     * 修复 VampireIgnitionProcedure：仅服务端执行，补齐 isDay() 判定（夜晚火把旁不自爆），
     * 使用防重入标记杜绝连击排队多次 50 tick 连环爆炸。
     */
    @Mixin(value = VampireIgnitionProcedure.class, remap = false)
    public static abstract class VampireIgnitionProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixVampireIgnition(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            BlockPos pos = BlockPos.containing(x, y, z);
            if (serverLevel.isDay()
                    && serverLevel.getMaxLocalRawBrightness(pos.above()) > 13
                    && serverLevel.canSeeSkyFromBelowWater(pos)) {
                entity.setSecondsOnFire(10);
                if (EeBugFixHelper.tryMarkVampireIgnited(entity)) {
                    EnemyexpansionMod.queueServerWork(50, () -> {
                        EeBugFixHelper.clearVampireIgnited(entity);
                        if (!entity.isAlive() || entity.isRemoved() || !(entity.level() instanceof ServerLevel cbLevel)) {
                            return;
                        }
                        if (entity.isOnFire() && BetterConfigConfiguration.VAMPIRESEXPLODE.get()) {
                            Vec3 cur = entity.position();
                            BlockPos curPos = entity.blockPosition();
                            playServerSound(cbLevel, curPos, SOUND_GENERIC_BURN, SoundSource.HOSTILE, 1.0F, 2.0F);
                            playServerSound(cbLevel, curPos, SOUND_PHANTOM_DEATH, SoundSource.HOSTILE, 1.0F, 0.5F);
                            cbLevel.sendParticles(ParticleTypes.SMALL_FLAME, cur.x, cur.y, cur.z, 20, 0.3, 0.3, 0.3, 1.0);
                            cbLevel.sendParticles(ParticleTypes.SQUID_INK, cur.x, cur.y, cur.z, 20, 0.3, 0.3, 0.3, 1.0);
                            cbLevel.explode(null, cur.x, cur.y, cur.z, 2.0F, Level.ExplosionInteraction.NONE);
                            if (entity instanceof LivingEntity living) {
                                living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.TIMER.get(), 2, 1, false, false));
                                living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.DESPAWNER.get(), 3, 0, false, false));
                            }
                        }
                    });
                }
            }

            if (entity.isInWall() && entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.DESPAWNER.get(), 1, 0, false, false));
            }
        }
    }

    /**
     * 修复 VampireTickProcedure：仅服务端执行，落水时按需移除 MORPHLOCKED 且仅在未持有 METAMORPHOSIS 时施加，
     * 消除每 tick 续期引发的事件风暴与变身误触发（MCR-25 / MCR-27）。
     */
    @Mixin(value = VampireTickProcedure.class, remap = false)
    public static abstract class VampireTickProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixVampireTick(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof VampireEntity vampire) || vampire.level().isClientSide() || !vampire.isAlive()) {
                return;
            }
            if (vampire.isInWater()) {
                EeBugFixHelper.removeEffectSafely(vampire, EnemyexpansionModMobEffects.MORPHLOCKED.get());
                MobEffect metamorphosis = EnemyexpansionModMobEffects.METAMORPHOSIS.get();
                if (!vampire.hasEffect(metamorphosis)) {
                    vampire.addEffect(new MobEffectInstance(metamorphosis, 10, 0, false, false));
                }
            }
        }
    }

    /**
     * 修复 VampireLandsProcedure：限制仅服务端执行并安全移除 HEALTH_BOOST。
     */
    @Mixin(value = VampireLandsProcedure.class, remap = false)
    public static abstract class VampireLandsProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixVampireLands(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide() || !living.isAlive()) {
                return;
            }
            if (living.hasEffect(MobEffects.HEALTH_BOOST)) {
                EeBugFixHelper.removeEffectSafely(living, MobEffects.HEALTH_BOOST);
                if (living instanceof VampireEntity vampire) {
                    vampire.setAnimation("land");
                }
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 4));
            }
        }
    }

    /**
     * 修复 FallerTickProcedure：仅服务端执行，使用 isAir() 兼容 CAVE_AIR，
     * 使用 removeEffectSafely 根除每 tick 事件风暴，空中按需触发飞行动画。
     */
    @Mixin(value = FallerTickProcedure.class, remap = false)
    public static abstract class FallerTickProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixFallerTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || !entity.isAlive()) {
                return;
            }
            BlockPos below = BlockPos.containing(x, y - 1.0, z);
            if (world.getBlockState(below).isAir()) {
                if (entity instanceof FallerEntity faller
                        && !"fly".equals(faller.getSyncedAnimation())
                        && !"fly".equals(faller.animationprocedure)) {
                    faller.setAnimation("fly");
                }
            } else if (entity instanceof LivingEntity living) {
                EeBugFixHelper.removeEffectSafely(living, MobEffects.SLOW_FALLING);
            }
            if (entity.isInWaterOrBubble() && entity instanceof LivingEntity living) {
                EeBugFixHelper.removeEffectSafely(living, MobEffects.SLOW_FALLING);
            }
        }
    }

    /**
     * 修复 LadybugTickProcedure：仅服务端执行，使用 isAir() 兼容洞穴空气，
     * 缓降改用 refreshEffectIfNeeded 消除同步包风暴，空中按需触发飞行动画。
     */
    @Mixin(value = LadybugTickProcedure.class, remap = false)
    public static abstract class LadybugTickProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixLadybugTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || !entity.isAlive()) {
                return;
            }
            BlockPos below = BlockPos.containing(x, y - 2.0, z);
            if (world.getBlockState(below).isAir()) {
                if (entity instanceof LadybugEntity ladybug
                        && !"fly".equals(ladybug.getSyncedAnimation())
                        && !"fly".equals(ladybug.animationprocedure)) {
                    ladybug.setAnimation("fly");
                }
                if (entity instanceof LivingEntity living) {
                    EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.SLOW_FALLING, 30, 0, false, false, 10);
                }
            }
        }
    }

    /**
     * 修复 FallerNukedProcedure：仅服务端且未取消时执行，匹配 AbstractArrow，
     * 使用一次性占位锁防多重射击/无敌帧连环核爆，安全授予进度（MCR-31）。
     */
    @Mixin(value = FallerNukedProcedure.class, remap = false)
    public static abstract class FallerNukedProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixFallerNuked(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity instanceof FallerEntity) || !(entity.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            if (!entity.isAlive() || entity.isRemoved() || entity.onGround() || !entity.hasEffect(MobEffects.SLOW_FALLING)) {
                return;
            }
            Entity direct = event.getSource() != null ? event.getSource().getDirectEntity() : null;
            Entity attacker = event.getSource() != null ? event.getSource().getEntity() : null;
            if (!(direct instanceof AbstractArrow) || attacker == null) {
                return;
            }
            if (!EeBugFixHelper.tryAcquireOneShotLock(entity)) {
                return;
            }
            EeBugFixHelper.removeEffectSafely(entity, MobEffects.SLOW_FALLING);
            double x = entity.getX();
            double y = entity.getY();
            double z = entity.getZ();
            serverLevel.explode(null, x, y, z, 5.0F, Level.ExplosionInteraction.MOB);
            serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z, 20, 0.0, 0.0, 0.0, 0.3);
            EeBugFixHelper.grantAdvancementSafely(attacker, "enemyexpansion:tactically_nuked");
            entity.hurt(
                    new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC)),
                    999.0F
            );
        }
    }

    /**
     * 修复 FlutterflyHurtProcedure：消除 LivingAttackEvent 与 FlutterflyEntity#hurt 的双重触发，
     * 并加固受击与延迟恢复逻辑为仅服务端、安全移除效果与判活。
     */
    @Mixin(value = FlutterflyHurtProcedure.class, remap = false)
    public static abstract class FlutterflyHurtProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$deduplicateFlutterflyAttackEvent(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide() || !victim.isAlive()) {
                return;
            }
            // 受击者为萤火虫的分支已由 FlutterflyEntity#hurt 触发，此处仅保留萤火虫主动攻击目标的凋零分支
            Entity attacker = event.getSource() != null ? event.getSource().getEntity() : null;
            if (attacker instanceof FlutterflyEntity && !(victim instanceof FlutterflyEntity)) {
                EeBugFixHelper.removeEffectSafely(victim, MobEffects.REGENERATION);
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
            }
        }

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixFlutterflyHurtExecute(Event event, LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || sourceentity == null) {
                return;
            }
            if (sourceentity instanceof FlutterflyEntity) {
                if (entity instanceof LivingEntity targetLiving && targetLiving.isAlive()) {
                    EeBugFixHelper.removeEffectSafely(targetLiving, MobEffects.REGENERATION);
                    targetLiving.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
                }
            } else if (entity instanceof FlutterflyEntity flutterfly && flutterfly.isAlive() && !flutterfly.isRemoved()) {
                EeBugFixHelper.removeEffectSafely(flutterfly, EnemyexpansionModMobEffects.SWIFT_FLIGHT.get());
                flutterfly.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(sourceentity.getYRot() + 180.0F)) * 2.5,
                        -0.3,
                        Math.cos(Math.toRadians(sourceentity.getYRot())) * 2.5
                ));
                flutterfly.hurtMarked = true;
                EnemyexpansionMod.queueServerWork(20, () -> {
                    if (!flutterfly.isAlive() || flutterfly.isRemoved() || flutterfly.level().isClientSide()) {
                        return;
                    }
                    flutterfly.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get(), 100, 0));
                });
            }
        }
    }

    /**
     * 修复 FlutterflyKilledProcedure：仅服务端执行并安全移除 WITHER。
     */
    @Mixin(value = FlutterflyKilledProcedure.class, remap = false)
    public static abstract class FlutterflyKilledProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixFlutterflyKilled(Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(sourceentity instanceof Player player) || player.level().isClientSide() || !player.isAlive()) {
                return;
            }
            EeBugFixHelper.removeEffectSafely(player, MobEffects.WITHER);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0));
        }
    }

    /**
     * 修复 PhantasmBootsSpeedProcedure：前置服务端判定、单次亮度查询与按阈值续期，消除同步包风暴（MCR-27）。
     */
    @Mixin(value = PhantasmBootsSpeedProcedure.class, remap = false)
    public static abstract class PhantasmBootsSpeedProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixPhantasmBoots(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity living)) {
                return;
            }
            int light = world.getMaxLocalRawBrightness(BlockPos.containing(x, y + 1.0, z));
            if (light == 0) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.MOVEMENT_SPEED, 110, 1, false, false, 40);
            } else if (light < 8) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.MOVEMENT_SPEED, 110, 0, false, false, 40);
            }
        }
    }

    /**
     * 修复 PhantasmCapeResistanceProcedure：前置服务端判定、单次亮度查询与按阈值续期，消除同步包风暴（MCR-27）。
     */
    @Mixin(value = PhantasmCapeResistanceProcedure.class, remap = false)
    public static abstract class PhantasmCapeResistanceProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixPhantasmCape(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity living)) {
                return;
            }
            int light = world.getMaxLocalRawBrightness(BlockPos.containing(x, y + 1.0, z));
            if (light == 0) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.DAMAGE_BOOST, 110, 1, false, false, 40);
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.DAMAGE_RESISTANCE, 110, 1, false, false, 40);
            } else if (light < 8) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.DAMAGE_BOOST, 110, 0, false, false, 40);
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.DAMAGE_RESISTANCE, 110, 0, false, false, 40);
            }
        }
    }

    /**
     * 修复 PhantasmCowlVisionProcedure：仅服务端执行，剩余时长低于 220 tick 时才续期夜视，消除同步包风暴（MCR-27）。
     */
    @Mixin(value = PhantasmCowlVisionProcedure.class, remap = false)
    public static abstract class PhantasmCowlVisionProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixPhantasmCowl(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
                return;
            }
            EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.NIGHT_VISION, 300, 0, false, false, 220);
        }
    }

    /**
     * 修复 PhantasmLeggingsJumpProcedure：前置服务端判定、单次亮度查询并避免同 tick 重复覆写跳跃效果（MCR-27）。
     */
    @Mixin(value = PhantasmLeggingsJumpProcedure.class, remap = false)
    public static abstract class PhantasmLeggingsJumpProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixPhantasmLeggings(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity living)) {
                return;
            }
            int light = world.getMaxLocalRawBrightness(BlockPos.containing(x, y + 1.0, z));
            if (light < 8
                    && living.isShiftKeyDown()
                    && living.getItemBySlot(EquipmentSlot.HEAD).is(EnemyexpansionModItems.PHANTASM_HELMET.get())
                    && living.getItemBySlot(EquipmentSlot.CHEST).is(EnemyexpansionModItems.PHANTASM_CHESTPLATE.get())
                    && living.getItemBySlot(EquipmentSlot.LEGS).is(EnemyexpansionModItems.PHANTASM_LEGGINGS.get())
                    && living.getItemBySlot(EquipmentSlot.FEET).is(EnemyexpansionModItems.PHANTASM_BOOTS.get())) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.JUMP, 22, 4, false, false, 10);
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.SLOW_FALLING, 22, 0, true, false, 10);
            } else if (light == 0) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.JUMP, 110, 0, false, false, 40);
            }
        }
    }

    /**
     * 修复 MeatureKillsProcedure：用原生 AttributeInstance 替代 /attribute 命令，
     * 消除非英文 Locale 逗号语法错、OP 刷屏与外部修饰符指数膨胀，并将亡灵瞬间回血 HARM 时长修正为 1 tick。
     */
    @Mixin(value = MeatureKillsProcedure.class, remap = false)
    public static abstract class MeatureKillsProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixMeatureKills(LevelAccessor world, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || !(sourceentity instanceof LivingEntity living) || !living.isAlive()) {
                return;
            }
            AttributeInstance maxHealthAttr = living.getAttribute(Attributes.MAX_HEALTH);
            double baseMax = maxHealthAttr != null ? maxHealthAttr.getBaseValue() : living.getMaxHealth();
            // 沿用原过程 < 50.0 的基础生命上限，避免外模修饰符被反复烘焙进基础值
            if (maxHealthAttr != null && baseMax < 50.0) {
                baseMax = Math.min(50.0, baseMax + 1.0);
                maxHealthAttr.setBaseValue(baseMax);
                serverLevel.sendParticles(ParticleTypes.HEART, living.getX(), living.getY(), living.getZ(), 5, 3.0, 3.0, 3.0, 1.0);
            }

            int amplifier = baseMax < 30.0 ? 0 : 1;
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, amplifier, false, false));
            living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, amplifier, false, true));
            living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, amplifier, false, false));
            living.addEffect(new MobEffectInstance(MobEffects.HARM, 1, amplifier, false, false));
        }
    }

    /**
     * 修复 MeatureSpawnProcedure：用原生 AttributeInstance#setBaseValue 替代 2 条 Brigadier /attribute 命令（MCR-34）。
     */
    @Mixin(value = MeatureSpawnProcedure.class, remap = false)
    public static abstract class MeatureSpawnProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixMeatureSpawn(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
                return;
            }
            RandomSource random = living.getRandom();
            AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) {
                speedAttr.setBaseValue(Mth.nextDouble(random, 0.2, 0.35));
            }
            AttributeInstance healthAttr = living.getAttribute(Attributes.MAX_HEALTH);
            if (healthAttr != null) {
                healthAttr.setBaseValue(Mth.nextDouble(random, 20.0, 30.0));
            }
            living.setHealth(living.getMaxHealth());
            if (living instanceof TamableAnimal tamable && tamable.isTame() && living instanceof MeatureEntity meature) {
                meature.setTexture("meature_tamed");
            }
        }
    }

    /**
     * 修复 MeatureOnEntityTickUpdateProcedure：仅服务端执行，跳过已驯服、已命名、持久化或室内/洞穴实体。
     */
    @Mixin(value = MeatureOnEntityTickUpdateProcedure.class, remap = false)
    public static abstract class MeatureOnEntityTickUpdateProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixMeatureTickDespawn(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (!serverLevel.isDay() || entity.hasCustomName()) {
                return;
            }
            if (entity instanceof TamableAnimal tamable && tamable.isTame()) {
                return;
            }
            if (entity instanceof Mob mob && mob.isPersistenceRequired()) {
                return;
            }
            if (!serverLevel.canSeeSkyFromBelowWater(entity.blockPosition())) {
                return;
            }
            if (serverLevel.getRandom().nextDouble() < 0.01) {
                entity.discard();
            }
        }
    }

    /**
     * 修复 DireLeapProcedure：仅服务端执行，用 setPos 取代 /tp 命令（消除 OP 刷屏），
     * 统一水平飞扑随机系数并标记 hurtMarked 同步速度。
     */
    @Mixin(value = DireLeapProcedure.class, remap = false)
    public static abstract class DireLeapProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixDireLeap(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living) || !living.isAlive()) {
                return;
            }
            MobEffectInstance blind = living.getEffect(MobEffects.BLINDNESS);
            if (blind != null && blind.getDuration() == 1) {
                if (living instanceof DirewolfEntity direwolf) {
                    direwolf.setAnimation("leap");
                }
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 3, false, false));
            }

            MobEffectInstance slow = living.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slow != null && slow.getDuration() == 1 && slow.getAmplifier() >= 3 && living.onGround()) {
                living.setPos(living.getX(), living.getY() + 0.2, living.getZ());
                playServerSound(serverLevel, living.blockPosition(), SOUND_WOLF_GROWL, SoundSource.HOSTILE, 0.7F, 1.0F);
                RandomSource random = living.getRandom();
                double horiz = Mth.nextDouble(random, 1.25, 2.0);
                double vert = Mth.nextDouble(random, 0.3, 0.6);
                Vec3 look = living.getLookAngle();
                living.setDeltaMovement(new Vec3(look.x * horiz, vert, look.z * horiz));
                living.hurtMarked = true;
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, false, true));
                living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 50, 0, false, true));
            }
        }
    }

    /**
     * 修复 DireKillProcedure：仅服务端且击杀者存活时才回满血。
     */
    @Mixin(value = DireKillProcedure.class, remap = false)
    public static abstract class DireKillProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixDireKill(Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (sourceentity instanceof LivingEntity living && !living.level().isClientSide() && living.isAlive()) {
                living.setHealth(living.getMaxHealth());
            }
        }
    }

    /**
     * 修复 SprinterHurtProcedure：先校验攻击者为非创造/旁观生物再切换受击贴图（根治被创造玩家攻击后贴图永久卡死），
     * 36 tick 恢复回调补齐存活校验与实时坐标喷粒子。
     */
    @Mixin(value = SprinterHurtProcedure.class, remap = false)
    public static abstract class SprinterHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixSprinterHurt(LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel) || !(entity instanceof SprinterEntity sprinter) || !sprinter.isAlive() || sprinter.isRemoved()) {
                return;
            }
            if (!(sourceentity instanceof LivingEntity) || EeBugFixHelper.isCreativeOrSpectator(sourceentity)) {
                return;
            }
            sprinter.setTexture("sprinter_staggered");
            sprinter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
            sprinter.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 35, 1, false, true));
            sprinter.setAnimation("staggered_used");

            EnemyexpansionMod.queueServerWork(36, () -> {
                if (!sprinter.isAlive() || sprinter.isRemoved() || !(sprinter.level() instanceof ServerLevel cbLevel)) {
                    return;
                }
                if (sprinter.hasEffect(MobEffects.UNLUCK)) {
                    return;
                }
                cbLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, sprinter.getX(), sprinter.getY(), sprinter.getZ(), 5, 1.0, 1.0, 1.0, 0.6);
                sprinter.setAnimation("empty");
                sprinter.setTexture("sprinter");
            });
        }
    }

    /**
     * 修复 GoblinHurtProcedure：仅服务端执行，加 20 tick 冷却防连点 0 伤无限刷经验，
     * 限制 GoblinFear 密度上限，并在 100 tick 后恢复普通贴图修复贴图永久卡死。
     */
    @Mixin(value = GoblinHurtProcedure.class, remap = false)
    public static abstract class GoblinHurtProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixGoblinHurt(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (!EeBugFixHelper.checkCooldownPassed(entity, serverLevel.getGameTime(), 20)) {
                return;
            }
            if (entity instanceof GoblinEntity goblin) {
                goblin.setAnimation("sprint");
            }
            if (EeBugFixHelper.canSummonMoreNearby(serverLevel, x, y, z, GoblinFearEntity.class)) {
                Entity fear = EnemyexpansionModEntities.GOBLIN_FEAR.get().spawn(
                        serverLevel, BlockPos.containing(x - 2.0, y, z - 2.0), MobSpawnType.MOB_SUMMONED
                );
                if (fear != null) {
                    fear.setDeltaMovement(0.0, 0.0, 0.0);
                }
            }
            if (serverLevel.getRandom().nextDouble() < 0.2) {
                serverLevel.addFreshEntity(new ExperienceOrb(serverLevel, x, y, z, 10));
                playServerSound(serverLevel, BlockPos.containing(x, y, z), SOUND_FOX_SCREECH, SoundSource.HOSTILE, 1.0F, 1.0F);
                if (entity instanceof GoblinEntity goblin) {
                    goblin.setTexture("goblin_thief_panicked");
                    EnemyexpansionMod.queueServerWork(100, () -> {
                        if (goblin.isAlive() && !goblin.isRemoved()) {
                            goblin.setTexture("goblin_thief");
                        }
                    });
                }
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0));
                }
            }
        }
    }

    /**
     * 修复 GoblinStealProcedure：仅服务端且未取消时执行，跳过创造/旁观玩家与举盾格挡，
     * 修正非法负音高 -2.0F -> 0.5F，限制 GoblinFear 密度上限。
     */
    @Mixin(value = GoblinStealProcedure.class, remap = false)
    public static abstract class GoblinStealProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixGoblinSteal(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity victim = event.getEntity();
            if (!(victim.level() instanceof ServerLevel serverLevel) || !victim.isAlive()) {
                return;
            }
            Entity attacker = event.getSource() != null ? event.getSource().getEntity() : null;
            if (!(attacker instanceof GoblinEntity goblin)) {
                return;
            }
            if (EeBugFixHelper.isCreativeOrSpectator(victim)) {
                return;
            }
            if (victim.isDamageSourceBlocked(event.getSource()) || victim.isBlocking()) {
                return;
            }
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 0, false, true));
            if (victim instanceof Player player) {
                player.giveExperiencePoints(-20);
                playServerSound(serverLevel, victim.blockPosition(), SOUND_XP_PICKUP, SoundSource.HOSTILE, 1.0F, 0.5F);
            }
            if (EeBugFixHelper.canSummonMoreNearby(serverLevel, victim.getX(), victim.getY(), victim.getZ(), GoblinFearEntity.class)) {
                Entity fear = EnemyexpansionModEntities.GOBLIN_FEAR.get().spawn(serverLevel, victim.blockPosition(), MobSpawnType.MOB_SUMMONED);
                if (fear != null) {
                    fear.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                }
            }
            goblin.setAnimation("sprint");
        }
    }

    /**
     * 修复 SpawnSilverfishProcedure（CF Issue #51）：修复 MCR-54 循环、增加附近蠹虫密度上限（MCR-15），
     * 并直接对本次生成的每只蠹虫施加 400 tick Cardiac 效果取代 /effect give 命令（MCR-34）。
     */
    @Mixin(value = SpawnSilverfishProcedure.class, remap = false)
    public static abstract class SpawnSilverfishProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixSpawnSilverfish(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel)) {
                return;
            }
            int count = Mth.nextInt(serverLevel.getRandom(), 1, 3);
            BlockPos spawnPos = BlockPos.containing(x, y + 1.0, z);
            MobEffect cardiac = EnemyexpansionModMobEffects.CARDIAC.get();
            for (int i = 0; i < count; i++) {
                if (!EeBugFixHelper.canSummonMoreNearby(serverLevel, x, y, z, Silverfish.class)) {
                    break;
                }
                Silverfish silverfish = EntityType.SILVERFISH.spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
                if (silverfish != null) {
                    silverfish.setDeltaMovement(0.0, 0.0, 0.0);
                    silverfish.addEffect(new MobEffectInstance(cardiac, 400, 0, false, false));
                }
                serverLevel.sendParticles(ParticleTypes.POOF, x, y, z, 3, 0.0, 0.0, 0.0, 0.3);
            }
        }
    }

    /**
     * 修复 TrollsSpawnProcedure：对 SWIM_SPEED 属性实例判空避免 NPE（MCR-26）。
     */
    @Mixin(value = TrollsSpawnProcedure.class, remap = false)
    public static abstract class TrollsSpawnProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTrollsSpawn(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            AttributeInstance swim = living.getAttribute(ForgeMod.SWIM_SPEED.get());
            if (living instanceof TrollEntity) {
                if (swim != null) {
                    swim.setBaseValue(5.5);
                }
            } else if (living instanceof TrollenragedEntity) {
                if (swim != null) {
                    swim.setBaseValue(7.5);
                }
                if (!living.level().isClientSide()) {
                    living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.METAMORPHOSIS.get(), 200, 0, false, false));
                }
            }
        }
    }

    /**
     * 修复 TrollPetrificationProcedure：仅服务端执行，使用一次性占位锁防同 tick 多段伤刷双份 TROLLFACE（MCR-16），
     * 尊重 doMobLoot 规则，单次服务端音效，安全授予进度（MCR-31）。
     */
    @Mixin(value = TrollPetrificationProcedure.class, remap = false)
    public static abstract class TrollPetrificationProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTrollPetrification(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null) {
                return;
            }
            if (!BetterConfigConfiguration.TROLLSPETRIFY.get() || !serverLevel.isDay()) {
                return;
            }
            BlockPos pos = BlockPos.containing(x, y, z);
            if (serverLevel.getMaxLocalRawBrightness(pos.above()) <= 13 || !serverLevel.canSeeSkyFromBelowWater(pos)) {
                return;
            }
            if (!EeBugFixHelper.tryAcquireOneShotLock(entity)) {
                return;
            }
            if (serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(EnemyexpansionModItems.TROLLFACE.get()));
                drop.setPickUpDelay(10);
                serverLevel.addFreshEntity(drop);
            }
            entity.discard();

            playServerSound(serverLevel, pos, SOUND_LAVA_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 1.0F);
            serverLevel.playSound(null, pos, EnemyexpansionModSounds.TROLL_IDLE.get(), SoundSource.HOSTILE, 1.0F, 0.5F);
            playServerSound(serverLevel, pos, SOUND_TURTLE_EGG_CRACK, SoundSource.HOSTILE, 1.0F, 1.0F);
            serverLevel.levelEvent(2001, pos, Block.getId(Blocks.TUFF.defaultBlockState()));
            serverLevel.sendParticles(ParticleTypes.CLOUD, x, y, z, 40, 1.0, 1.0, 1.0, 0.3);
            EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:troll_petrified");
        }
    }
}
