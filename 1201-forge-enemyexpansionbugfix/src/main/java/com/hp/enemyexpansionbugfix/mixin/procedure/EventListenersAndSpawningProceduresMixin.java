package com.hp.enemyexpansionbugfix.mixin.procedure;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import static com.hp.enemyexpansionbugfix.helper.EeProcedureHelper.*;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.configuration.BetterConfigConfiguration;
import net.mcreator.enemyexpansion.entity.HouseflyEntity;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.mcreator.enemyexpansion.entity.MeatureEntity;
import net.mcreator.enemyexpansion.entity.VampbiterEntity;
import net.mcreator.enemyexpansion.entity.WaspEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.procedures.FliesFromZombiesProcedure;
import net.mcreator.enemyexpansion.procedures.HeadbiterDeathProcedure;
import net.mcreator.enemyexpansion.procedures.IntruderSpeedUpProcedure;
import net.mcreator.enemyexpansion.procedures.MeatheadDeathProcedure;
import net.mcreator.enemyexpansion.procedures.MeatureTamingProcedure;
import net.mcreator.enemyexpansion.procedures.NoBabyZombiesProcedure;
import net.mcreator.enemyexpansion.procedures.PhantomEyeDropFromPhantomProcedure;
import net.mcreator.enemyexpansion.procedures.SilverfriendsStartProcedure;
import net.mcreator.enemyexpansion.procedures.SilverheadDeathProcedure;
import net.mcreator.enemyexpansion.procedures.SilverheadHatProcedure;
import net.mcreator.enemyexpansion.procedures.SpawnsFliesOnDeathProcedure;
import net.mcreator.enemyexpansion.procedures.VampireSpawnProcedure;
import net.mcreator.enemyexpansion.procedures.WaspHostileSetProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复全局事件监听与生成类过程：消除 Silverfriends 每实体命令风暴（MCR-34/36）、
 * 禁用幼年僵尸闪现与误删幼年肉团、吸血鬼三重生成触发、苍蝇召唤上限与 MCR-54、
 * 银鱼帽加队失效与全实体扫描（MCR-32）、幻翼之眼掉落规则、驯服/死亡/切换目标判空守卫。
 */
public final class EventListenersAndSpawningProceduresMixin {

    private EventListenersAndSpawningProceduresMixin() {
    }

    /**
     * 修复 SilverfriendsStartProcedure：取消全局 EntityJoinLevelEvent 监听（队伍已在 ServerStartedEvent 一次性初始化），
     * 并将直接调用改为轻量 Scoreboard API 避免命令解析。
     */
    @Mixin(value = SilverfriendsStartProcedure.class, remap = false)
    public static abstract class SilverfriendsStartProcedureMixin {

        @Inject(method = "onEntityJoin", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$cancelPerEntityTeamCommand(EntityJoinLevelEvent event, CallbackInfo ci) {
            if (EeBugFixConfig.isCoreFixesEnabled()) {
                ci.cancel();
            }
        }

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$replaceTeamCommandWithApi(Event event, LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world instanceof ServerLevel serverLevel) {
                Scoreboard scoreboard = serverLevel.getScoreboard();
                if (scoreboard.getPlayerTeam("Silverfriends") == null) {
                    scoreboard.addPlayerTeam("Silverfriends");
                }
            }
        }
    }

    /**
     * 修复 NoBabyZombiesProcedure：仅在服务端新生实体时触发（排除 loadedFromDisk），
     * 保护玩家繁殖的幼年 Meature，其余标签内幼体直接 setBaby(false) 避免 1 tick 闪现删除。
     */
    @Mixin(value = NoBabyZombiesProcedure.class, remap = false)
    public static abstract class NoBabyZombiesProcedureMixin {

        @Inject(method = "onEntitySpawned", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixNoBabyZombies(EntityJoinLevelEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.getLevel().isClientSide() || event.loadedFromDisk()) {
                return;
            }
            Entity entity = event.getEntity();
            if (entity == null || entity instanceof MeatureEntity) {
                return;
            }
            if (entity instanceof Mob mob && mob.isBaby() && mob.getType().is(TAG_DISABLED_BABY_ZOMBIES)) {
                mob.setBaby(false);
            }
        }
    }

    /**
     * 修复 VampireSpawnProcedure：取消冗余的全局 EntityJoinLevelEvent（避免新生三重触发与区块重载重复触发），
     * 保留 3 个吸血鬼实体 finalizeSpawn 对 execute 的调用并加固为仅服务端执行。
     */
    @Mixin(value = VampireSpawnProcedure.class, remap = false)
    public static abstract class VampireSpawnProcedureMixin {

        @Inject(method = "onEntitySpawned", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$cancelRedundantJoinListener(EntityJoinLevelEvent event, CallbackInfo ci) {
            if (EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                ci.cancel();
            }
        }

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixVampireSpawnExecute(Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null) {
                return;
            }
            if (entity instanceof VampbiterEntity biter) {
                biter.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.METAMORPHOSIS.get(), 200, 0, false, false));
            }
            if (entity.getType().is(TAG_VAMPIRES)) {
                playServerSound(serverLevel, BlockPos.containing(x, y, z), SOUND_FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 1.0F);
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 20, 0.3, 0.3, 0.3, 0.2);
                serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 20, 0.1, 0.1, 0.1, 0.15);
                serverLevel.sendParticles(ParticleTypes.SMALL_FLAME, x, y, z, 20, 0.3, 0.3, 0.3, 0.3);
                if (entity instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.MORPHLOCKED.get(), 100, 0, false, false));
                }
            }
        }
    }

    /**
     * 修复 FliesFromZombiesProcedure：入口判取消与服务端，添加附近苍蝇密度上限（MCR-15）。
     */
    @Mixin(value = FliesFromZombiesProcedure.class, remap = false)
    public static abstract class FliesFromZombiesProcedureMixin {

        @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixFliesFromZombies(LivingDeathEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            if (!entity.getType().is(TAG_SPAWNS_FLIES_ON_DEATH)) {
                return;
            }
            if (serverLevel.getRandom().nextDouble() >= BetterConfigConfiguration.SPAWNFLIESONDEATH.get() / 100.0) {
                return;
            }
            double x = entity.getX();
            double y = entity.getY();
            double z = entity.getZ();
            BlockPos pos = entity.blockPosition();
            for (int i = 0; i < 5; i++) {
                if (!EeBugFixHelper.canSummonMoreNearby(serverLevel, x, y, z, HouseflyEntity.class)) {
                    break;
                }
                Entity spawned = EnemyexpansionModEntities.BOTFLY.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setDeltaMovement(0.0, 0.0, 0.0);
                }
            }
        }
    }

    /**
     * 修复 SpawnsFliesOnDeathProcedure：入口判取消与服务端，修复随机循环（MCR-54），增加附近苍蝇密度上限（MCR-15）。
     */
    @Mixin(value = SpawnsFliesOnDeathProcedure.class, remap = false)
    public static abstract class SpawnsFliesOnDeathProcedureMixin {

        @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixSpawnsFliesOnDeath(LivingDeathEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            Entity sourceentity = event.getSource() != null ? event.getSource().getEntity() : null;
            if (!(sourceentity instanceof Player)) {
                return;
            }
            if (!entity.getType().is(TAG_SPAWNS_FLIES_ON_DEATH)) {
                return;
            }
            if (serverLevel.getRandom().nextDouble() >= 0.01) {
                return;
            }
            int count = Mth.nextInt(serverLevel.getRandom(), 1, 5);
            double x = entity.getX();
            double y = entity.getY();
            double z = entity.getZ();
            BlockPos pos = entity.blockPosition();
            for (int i = 0; i < count; i++) {
                if (!EeBugFixHelper.canSummonMoreNearby(serverLevel, x, y, z, HouseflyEntity.class)) {
                    break;
                }
                Entity spawned = EnemyexpansionModEntities.BOTFLY.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                }
            }
        }
    }

    /**
     * 修复 SilverheadDeathProcedure：取消全服死亡事件上的空循环僵尸监听器。
     */
    @Mixin(value = SilverheadDeathProcedure.class, remap = false)
    public static abstract class SilverheadDeathProcedureMixin {

        @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$cancelNoopSilverheadDeath(LivingDeathEvent event, CallbackInfo ci) {
            if (EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                ci.cancel();
            }
        }
    }

    /**
     * 修复 SilverheadHatProcedure：仅服务端且未取消时执行，使用原生 Scoreboard API 取代 entity=null 失效的函数，
     * 并将范围扫描收窄为 8 格内的 Silverfish.class（消除 MCR-32 / MCR-34 / MCR-54）。
     */
    @Mixin(value = SilverheadHatProcedure.class, remap = false)
    public static abstract class SilverheadHatProcedureMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixSilverheadHat(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity victim = event.getEntity();
            if (!(victim.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            Entity attacker = event.getSource() != null ? event.getSource().getEntity() : null;
            if (attacker == null) {
                return;
            }
            Item helmetItem = EnemyexpansionModItems.SILVERHEAD_HELMET.get();

            if (victim.getItemBySlot(EquipmentSlot.HEAD).is(helmetItem)) {
                EnemyexpansionMod.queueServerWork(20, () -> {
                    if (victim.isAlive() && !victim.isRemoved() && victim.level() instanceof ServerLevel cbLevel) {
                        EeBugFixHelper.joinSilverfriendsTeam(cbLevel, victim);
                    }
                });
            } else if (attacker instanceof LivingEntity wearer && wearer.getItemBySlot(EquipmentSlot.HEAD).is(helmetItem)) {
                EeBugFixHelper.joinSilverfriendsTeam(serverLevel, wearer);
                Vec3 center = victim.position();
                AABB box = new AABB(center, center).inflate(8.0);
                for (Silverfish silverfish : serverLevel.getEntitiesOfClass(Silverfish.class, box, Entity::isAlive)) {
                    EeBugFixHelper.joinSilverfriendsTeam(serverLevel, silverfish);
                    if (victim != wearer && victim.isAlive() && !EeBugFixHelper.isCreativeOrSpectator(victim)) {
                        silverfish.setTarget(victim);
                    }
                }
            }
        }
    }

    /**
     * 修复 PhantomEyeDropFromPhantomProcedure：判事件取消、仅服务端、尊重 doMobLoot 规则并支持抢夺附魔微幅加成。
     */
    @Mixin(value = PhantomEyeDropFromPhantomProcedure.class, remap = false)
    public static abstract class PhantomEyeDropFromPhantomProcedureMixin {

        @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixPhantomEyeDrop(LivingDeathEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity instanceof Phantom) || !(entity.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            if (!serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                return;
            }
            double chance = BetterConfigConfiguration.PHANTOMEYE.get() / 100.0;
            Entity killer = event.getSource() != null ? event.getSource().getEntity() : null;
            if (killer instanceof LivingEntity livingKiller) {
                int looting = EnchantmentHelper.getMobLooting(livingKiller);
                if (looting > 0) {
                    chance = Math.min(1.0, chance + looting * 0.03);
                }
            }
            if (serverLevel.getRandom().nextDouble() < chance) {
                ItemEntity drop = new ItemEntity(
                        serverLevel,
                        entity.getX(),
                        entity.getY(),
                        entity.getZ(),
                        new ItemStack(EnemyexpansionModItems.PHANTOM_EYE.get())
                );
                drop.setPickUpDelay(10);
                serverLevel.addFreshEntity(drop);
            }
        }
    }

    /**
     * 修复 MeatureTamingProcedure：判事件取消并限制仅在服务端切换驯服贴图。
     */
    @Mixin(value = MeatureTamingProcedure.class, remap = false)
    public static abstract class MeatureTamingProcedureMixin {

        @Inject(method = "onEntityTamed", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixMeatureTaming(AnimalTameEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getAnimal() == null || event.getAnimal().level().isClientSide()) {
                return;
            }
            if (event.getAnimal() instanceof MeatureEntity meature) {
                meature.setTexture("meature_tamed");
            }
        }
    }

    /**
     * 修复 HeadbiterDeathProcedure：判事件取消、仅服务端、校验击杀者存活并消除死块检查。
     */
    @Mixin(value = HeadbiterDeathProcedure.class, remap = false)
    public static abstract class HeadbiterDeathProcedureMixin {

        @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixHeadbiterDeath(LivingDeathEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null || event.getEntity().level().isClientSide()) {
                return;
            }
            Entity killer = event.getSource() != null ? event.getSource().getEntity() : null;
            if (killer instanceof LivingEntity livingKiller
                    && livingKiller.isAlive()
                    && livingKiller.getItemBySlot(EquipmentSlot.HEAD).is(EnemyexpansionModItems.HEADBITER_HELMET.get())) {
                livingKiller.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 110, 0, false, false));
            }
        }
    }

    /**
     * 修复 MeatheadDeathProcedure：判事件取消、仅服务端、校验击杀者存活并消除死块检查。
     */
    @Mixin(value = MeatheadDeathProcedure.class, remap = false)
    public static abstract class MeatheadDeathProcedureMixin {

        @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixMeatheadDeath(LivingDeathEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null || event.getEntity().level().isClientSide()) {
                return;
            }
            Entity killer = event.getSource() != null ? event.getSource().getEntity() : null;
            if (killer instanceof LivingEntity livingKiller
                    && livingKiller.isAlive()
                    && livingKiller.getItemBySlot(EquipmentSlot.HEAD).is(EnemyexpansionModItems.MEATHEAD_HELMET.get())) {
                livingKiller.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 110, 1, false, false));
                livingKiller.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 210, 0, false, false));
                livingKiller.addEffect(new MobEffectInstance(MobEffects.HUNGER, 210, 0, false, false));
            }
        }
    }

    /**
     * 修复 IntruderSpeedUpProcedure：仅服务端且新目标非空时才施加 Overtime，脱战不再误提速。
     */
    @Mixin(value = IntruderSpeedUpProcedure.class, remap = false)
    public static abstract class IntruderSpeedUpProcedureMixin {

        @Inject(method = "onEntitySetsAttackTarget", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixIntruderSpeedUp(LivingChangeTargetEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide() || event.getNewTarget() == null || !entity.isAlive()) {
                return;
            }
            MobEffect overtime = EnemyexpansionModMobEffects.OVERTIME.get();
            if (entity instanceof IntruderEntity && !entity.hasEffect(overtime)) {
                entity.addEffect(new MobEffectInstance(overtime, 100, 0, false, false));
            }
        }
    }

    /**
     * 修复 WaspHostileSetProcedure：仅服务端且新目标非空时切换敌对贴图，脱战不再锁死敌对外观。
     */
    @Mixin(value = WaspHostileSetProcedure.class, remap = false)
    public static abstract class WaspHostileSetProcedureMixin {

        @Inject(method = "onEntitySetsAttackTarget", at = @At("HEAD"), cancellable = true, remap = false)
        private static void eeBugFix$fixWaspHostileSet(LivingChangeTargetEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getEntity() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide() || event.getNewTarget() == null) {
                return;
            }
            if (entity instanceof WaspEntity wasp) {
                wasp.setTexture("wasp_hostile");
            }
        }
    }
}
