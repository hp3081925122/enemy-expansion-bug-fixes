package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.CrawlerEntity;
import net.mcreator.enemyexpansion.entity.DirewolfEntity;
import net.mcreator.enemyexpansion.entity.DroneEntity;
import net.mcreator.enemyexpansion.entity.EquestrianEntity;
import net.mcreator.enemyexpansion.entity.FallerEntity;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.GoblinEntity;
import net.mcreator.enemyexpansion.entity.HouseflyEntity;
import net.mcreator.enemyexpansion.entity.HuntsmanEntity;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.mcreator.enemyexpansion.entity.LadybugEntity;
import net.mcreator.enemyexpansion.entity.MeatureEntity;
import net.mcreator.enemyexpansion.entity.ScorpionEntity;
import net.mcreator.enemyexpansion.entity.SilverqueenattackingEntity;
import net.mcreator.enemyexpansion.entity.SilverqueenbodilessEntity;
import net.mcreator.enemyexpansion.entity.SluggerEntity;
import net.mcreator.enemyexpansion.entity.SprinterEntity;
import net.mcreator.enemyexpansion.entity.StarvedEntity;
import net.mcreator.enemyexpansion.entity.TarantulaEntity;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.TrollenragedEntity;
import net.mcreator.enemyexpansion.entity.VampbiterEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.entity.WaspEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-20（覆盖全部 25 个 GeoEntity 实体）：
 * 1. tickDeath() 恢复原版 1.20.1 行为：移除多余的第二次 dropExperience()（消除 100% 双倍经验），
 *    补回死亡烟雾粒子广播 broadcastEntityEvent(60)，并限定仅在服务端未移除时销毁；
 * 2. baseTick() 窗口内跳过恒定体型实体每 tick 冗余触发的 refreshDimensions() 与 EntityEvent.Size 广播，
 *    同时在首次同步及姿态/幼年状态变更时仍正常刷新碰撞箱。
 */
@Mixin({
        CrawlerEntity.class,
        DirewolfEntity.class,
        DroneEntity.class,
        EquestrianEntity.class,
        FallerEntity.class,
        FlutterflyEntity.class,
        GoblinEntity.class,
        HouseflyEntity.class,
        HuntsmanEntity.class,
        IntruderEntity.class,
        LadybugEntity.class,
        MeatureEntity.class,
        ScorpionEntity.class,
        SilverqueenattackingEntity.class,
        SilverqueenbodilessEntity.class,
        SluggerEntity.class,
        SprinterEntity.class,
        StarvedEntity.class,
        TarantulaEntity.class,
        TrollEntity.class,
        TrollenragedEntity.class,
        VampbiterEntity.class,
        VampflyerEntity.class,
        VampireEntity.class,
        WaspEntity.class
})
public abstract class GeoEntityTickDeathAndRefreshMixin extends Mob {

    @Unique
    private boolean ee$inConstantBaseTick;

    @Unique
    private boolean ee$dimCached;

    @Unique
    private Pose ee$lastPose;

    @Unique
    private boolean ee$lastBaby;

    protected GeoEntityTickDeathAndRefreshMixin(EntityType<? extends Mob> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "tickDeath", at = @At("HEAD"), cancellable = true)
    private void ee$fixTickDeathBehavior(CallbackInfo ci) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        this.deathTime++;
        if (this.deathTime >= 20 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
        }
        ci.cancel();
    }

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void ee$enterConstantBaseTick(CallbackInfo ci) {
        this.ee$inConstantBaseTick = true;
    }

    @Inject(method = "baseTick", at = @At("RETURN"))
    private void ee$exitConstantBaseTick(CallbackInfo ci) {
        this.ee$inConstantBaseTick = false;
    }

    @Override
    public void refreshDimensions() {
        if (this.ee$inConstantBaseTick && EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            Pose pose = this.getPose();
            boolean baby = this.isBaby();
            if (this.ee$dimCached && this.ee$lastPose == pose && this.ee$lastBaby == baby) {
                return;
            }
            this.ee$dimCached = true;
            this.ee$lastPose = pose;
            this.ee$lastBaby = baby;
        }
        super.refreshDimensions();
    }
}
