package com.hp.enemyexpansionbugfix.mixin.potion;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.procedures.CardiacActivateProcedure;
import net.mcreator.enemyexpansion.procedures.DespawnerActivatesProcedure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Cardiac 与 Despawner 药水到期过程：
 * 1. CardiacActivateProcedure：仅服务端且实体存活未移除时造成 999 点伤害，避免客户端误发事件与二次击打尸体；
 * 2. DespawnerActivatesProcedure：严禁销毁玩家实体，仅服务端且未移除时执行 discard。
 */
public final class CardiacAndDespawnerMixin {

    private CardiacAndDespawnerMixin() {
    }

    @Mixin(value = CardiacActivateProcedure.class, remap = false)
    public abstract static class CardiacActivateMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeCardiacActivate(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || !entity.isAlive() || entity.isRemoved()) {
                return;
            }
            DamageSource damageSource = new DamageSource(
                    world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC));
            entity.hurt(damageSource, 999.0F);
        }
    }

    @Mixin(value = DespawnerActivatesProcedure.class, remap = false)
    public abstract static class DespawnerActivatesMixin {

        @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
        private static void eebugfix$safeDespawnerActivate(Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || entity instanceof Player || entity.level().isClientSide() || entity.isRemoved()) {
                return;
            }
            entity.discard();
        }
    }
}
