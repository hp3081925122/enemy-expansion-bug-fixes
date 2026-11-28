package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.configuration.BetterConfigConfiguration;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.procedures.OvertimeActivateProcedure;
import net.mcreator.enemyexpansion.procedures.OvertimeForAllProcedure;
import net.mcreator.enemyexpansion.procedures.OvertimeKnockedOutProcedure;
import net.mcreator.enemyexpansion.procedures.SwiftFlightActiveProcedure;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Overtime 与 SwiftFlight 系列过程（MCR-27 / MCR-32 / MCR-35）：
 * 1. OvertimeActivateProcedure：修复未写 else if 导致首次直接跳过速度 I 升到速度 II 的逻辑缺陷；
 * 2. OvertimeForAllProcedure：仅服务端、目标非空且仅作用于 Monster 敌对生物；
 * 3. OvertimeKnockedOutProcedure：仅服务端、未取消事件且仅作用于 Monster，排除玩家与友方，同时安全移除 Speed 与 Overtime；
 * 4. SwiftFlightActiveProcedure：彻底移除每 tick 32³ Entity.class 全扫描与流排序，改为按 Mob#getTarget 垂直追踪，
 *    无目标时玩家按水平视线平飞推进并同步速度。
 */
public final class OvertimeAndSwiftFlightMixin {

    private OvertimeAndSwiftFlightMixin() {
    }

    @Mixin(value = OvertimeActivateProcedure.class, remap = false)
    public abstract static class OvertimeActivateMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$steppedOvertimeSpeed(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide() || !living.isAlive()) {
                return;
            }
            MobEffectInstance speed = living.getEffect(MobEffects.MOVEMENT_SPEED);
            if (speed == null) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0, false, false));
            } else if (speed.getAmplifier() < 3) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, speed.getAmplifier() + 1, false, false));
            }
        }
    }

    @Mixin(value = OvertimeForAllProcedure.class, remap = false)
    public abstract static class OvertimeForAllMixin {

        @Inject(method = "onEntitySetsAttackTarget", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeOvertimeForAll(LivingChangeTargetEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled() || event.getNewTarget() == null) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity instanceof Monster monster) || monster.level().isClientSide() || !monster.isAlive()) {
                return;
            }
            if (Boolean.TRUE.equals(BetterConfigConfiguration.OVERTIMEFORALL.get())
                    && !monster.hasEffect(EnemyexpansionModMobEffects.OVERTIME.get())) {
                monster.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.OVERTIME.get(), 100, 0, false, false));
            }
        }
    }

    @Mixin(value = OvertimeKnockedOutProcedure.class, remap = false)
    public abstract static class OvertimeKnockedOutMixin {

        @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeOvertimeKnockedOut(LivingAttackEvent event, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (event == null || event.isCanceled()) {
                return;
            }
            LivingEntity entity = event.getEntity();
            if (!(entity instanceof Monster monster) || monster.level().isClientSide()) {
                return;
            }
            if (Boolean.TRUE.equals(BetterConfigConfiguration.OVERTIMEFORALL.get())) {
                EeBugFixHelper.removeEffectSafely(monster, MobEffects.MOVEMENT_SPEED);
                EeBugFixHelper.removeEffectSafely(monster, EnemyexpansionModMobEffects.OVERTIME.get());
            }
        }
    }

    @Mixin(value = SwiftFlightActiveProcedure.class, remap = false)
    public abstract static class SwiftFlightActiveMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$targetDrivenSwiftFlight(
                LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof LivingEntity living) || !living.isAlive()) {
                return;
            }
            MobEffectInstance swiftFlight = living.getEffect(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get());
            int amp = swiftFlight != null ? swiftFlight.getAmplifier() : 0;
            double speed = (1 + amp) / 5.0;
            double yawRad = Math.toRadians(-living.getYRot());
            double vx = Math.sin(yawRad) * speed;
            double vz = Math.cos(yawRad) * speed;
            double division = 0.0;

            if (living instanceof Mob mob) {
                LivingEntity target = mob.getTarget();
                if (target != null && target.isAlive()) {
                    double targetY = target.getY() + 0.5;
                    if (mob.getY() > targetY + 0.1) {
                        division = -0.2;
                    } else if (mob.getY() < targetY - 0.1) {
                        division = 0.2;
                    }
                }
            }

            living.setDeltaMovement(new Vec3(vx, division, vz));
            if (living instanceof Player) {
                living.hurtMarked = true;
            }
        }
    }
}
