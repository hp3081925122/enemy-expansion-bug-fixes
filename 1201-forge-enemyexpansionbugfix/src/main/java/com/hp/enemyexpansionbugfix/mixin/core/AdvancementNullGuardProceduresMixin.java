package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.entity.HuntsmanEntity;
import net.mcreator.enemyexpansion.entity.SilverqueenbodilessEntity;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.TrollenragedEntity;
import net.mcreator.enemyexpansion.entity.VampbiterEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.procedures.KillMobAdvancementProcedure;
import net.mcreator.enemyexpansion.procedures.StarvedTakenProcedure;
import net.mcreator.enemyexpansion.procedures.UseThoraxProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 MCR-31：对击杀进度、饥饿巨口偷取进度与黄蜂胸腔延迟进度发放统一改为安全判空发放，
 * 避免整合包删改进度或玩家提前掉线/死亡时在主线程或延迟队列抛出 NPE 崩服。
 */
public final class AdvancementNullGuardProceduresMixin {

    private AdvancementNullGuardProceduresMixin() {
    }

    @Mixin(value = KillMobAdvancementProcedure.class, remap = false)
    public abstract static class KillMobAdvancementMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true
        )
        private static void eebugfix$safeKillAdvancements(
                @Nullable Event event, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || sourceentity == null || sourceentity.level().isClientSide()) {
                return;
            }
            if (!(sourceentity instanceof Player)) {
                return;
            }
            if (entity instanceof VampireEntity || entity instanceof VampflyerEntity || entity instanceof VampbiterEntity) {
                EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:vampire_slayer");
            }
            if (entity instanceof TrollEntity || entity instanceof TrollenragedEntity) {
                EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:troll_hunter");
            }
            if (entity instanceof SilverqueenbodilessEntity) {
                EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:regicide");
            }
            if (entity instanceof HuntsmanEntity) {
                EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:hunted");
            }
        }
    }

    @Mixin(value = StarvedTakenProcedure.class, remap = false)
    public abstract static class StarvedTakenMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeStarvedTaken(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            EeBugFixHelper.grantAdvancementSafely(entity, "enemyexpansion:starved_steal");
        }
    }

    @Mixin(value = UseThoraxProcedure.class, remap = false)
    public abstract static class UseThoraxMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeUseThorax(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCoreFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || (world != null && world.isClientSide())) {
                return;
            }
            EnemyexpansionMod.queueServerWork(40, () ->
                    EeBugFixHelper.grantAdvancementSafely(entity, "enemyexpansion:wasp_drone_summon"));
        }
    }
}
