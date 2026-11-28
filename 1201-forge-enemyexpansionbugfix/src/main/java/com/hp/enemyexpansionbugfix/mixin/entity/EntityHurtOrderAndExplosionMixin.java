package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.CrawlerEntity;
import net.mcreator.enemyexpansion.entity.DirewolfEntity;
import net.mcreator.enemyexpansion.entity.EquestrianEntity;
import net.mcreator.enemyexpansion.entity.FallerEntity;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.GoblinEntity;
import net.mcreator.enemyexpansion.entity.HouseflyEntity;
import net.mcreator.enemyexpansion.entity.HuntsmanEntity;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.mcreator.enemyexpansion.entity.SilverqueenattackingEntity;
import net.mcreator.enemyexpansion.entity.SilverqueenbodilessEntity;
import net.mcreator.enemyexpansion.entity.SluggerEntity;
import net.mcreator.enemyexpansion.entity.SprinterEntity;
import net.mcreator.enemyexpansion.entity.StarvedEntity;
import net.mcreator.enemyexpansion.entity.TarantulaEntity;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.TrollenragedEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.entity.WaspEntity;
import net.mcreator.enemyexpansion.procedures.CrawlerHurtProcedure;
import net.mcreator.enemyexpansion.procedures.DireleapFireProcedure;
import net.mcreator.enemyexpansion.procedures.EquestrianHurtProcedure;
import net.mcreator.enemyexpansion.procedures.FallerHurtProcedure;
import net.mcreator.enemyexpansion.procedures.FlutterflyHurtProcedure;
import net.mcreator.enemyexpansion.procedures.GoblinHurtProcedure;
import net.mcreator.enemyexpansion.procedures.HouseflyHurtProcedure;
import net.mcreator.enemyexpansion.procedures.HuntsmanHurtProcedure;
import net.mcreator.enemyexpansion.procedures.IntruderHurtProcedure;
import net.mcreator.enemyexpansion.procedures.SluggerHurtProcedure;
import net.mcreator.enemyexpansion.procedures.SpawnSilverfishProcedure;
import net.mcreator.enemyexpansion.procedures.SprinterHurtProcedure;
import net.mcreator.enemyexpansion.procedures.StarvedHurtProcedure;
import net.mcreator.enemyexpansion.procedures.TarantulaHurtProcedure;
import net.mcreator.enemyexpansion.procedures.TrollEnragedHurtProcedure;
import net.mcreator.enemyexpansion.procedures.TrollHurtProcedure;
import net.mcreator.enemyexpansion.procedures.VampireHurtProcedure;
import net.mcreator.enemyexpansion.procedures.WaspHurtProcedure;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-21 与 MCR-60（覆盖全部 20 个含受击过程回调的实体类）：
 * 1. 优先放行 DamageTypeTags.BYPASSES_INVULNERABILITY，确保 /kill 与虚空伤害绝对畅通且不触发受击召怪/变身；
 * 2. 对 Crawler、Faller、Intruder、Troll 统一采用 DamageTypeTags.IS_EXPLOSION 判定爆炸免疫
 *    （同时覆盖 DamageTypes.EXPLOSION 与 DamageTypes.PLAYER_EXPLOSION，修复 MCR-60 漏洞）；
 * 3. 先完成伤害免疫判定与 super.hurt(source, amount)，仅在确实生效受伤（返回 true）后才执行对应受击过程，
 *    彻底杜绝免疫伤害、无敌帧、被取消事件及客户端调用误触发召怪、变身、清战利品或污染延迟队列。
 */
@Mixin({
        CrawlerEntity.class,
        DirewolfEntity.class,
        EquestrianEntity.class,
        FallerEntity.class,
        FlutterflyEntity.class,
        GoblinEntity.class,
        HouseflyEntity.class,
        HuntsmanEntity.class,
        IntruderEntity.class,
        SilverqueenattackingEntity.class,
        SilverqueenbodilessEntity.class,
        SluggerEntity.class,
        SprinterEntity.class,
        StarvedEntity.class,
        TarantulaEntity.class,
        TrollEntity.class,
        TrollenragedEntity.class,
        VampireEntity.class,
        VampflyerEntity.class,
        WaspEntity.class
})
public abstract class EntityHurtOrderAndExplosionMixin extends Mob {

    protected EntityHurtOrderAndExplosionMixin(EntityType<? extends Mob> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void ee$reorderHurtAndFixExplosionImmunity(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled() || source == null) {
            return;
        }
        // 穿透无敌伤害（/kill、虚空等）直接放行，不走免疫分支也不误触发受击过程
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(super.hurt(source, amount));
            return;
        }
        // 先校验各实体固有伤害免疫及 MCR-60 爆炸标签免疫
        if (this.ee$isImmuneToDamage(source)) {
            cir.setReturnValue(false);
            return;
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged) {
            this.ee$dispatchHurtProcedure(source);
        }
        cir.setReturnValue(damaged);
    }

    @Unique
    private boolean ee$isImmuneToDamage(DamageSource source) {
        Object self = this;
        if (self instanceof CrawlerEntity) {
            return source.is(DamageTypeTags.IS_EXPLOSION);
        }
        if (self instanceof FallerEntity) {
            return source.is(DamageTypes.FALL) || source.is(DamageTypeTags.IS_EXPLOSION);
        }
        if (self instanceof IntruderEntity) {
            return source.getDirectEntity() instanceof AbstractArrow || source.is(DamageTypeTags.IS_EXPLOSION);
        }
        if (self instanceof TrollEntity) {
            return source.is(DamageTypes.IN_FIRE)
                    || source.is(DamageTypes.FALL)
                    || source.is(DamageTypes.CACTUS)
                    || source.is(DamageTypes.DROWN)
                    || source.is(DamageTypeTags.IS_EXPLOSION);
        }
        if (self instanceof TrollenragedEntity) {
            return source.is(DamageTypes.IN_FIRE)
                    || source.is(DamageTypes.FALL)
                    || source.is(DamageTypes.CACTUS)
                    || source.is(DamageTypes.DROWN);
        }
        if (self instanceof StarvedEntity) {
            return source.getDirectEntity() instanceof AbstractArrow
                    || source.is(DamageTypes.CACTUS)
                    || source.is(DamageTypes.DROWN);
        }
        if (self instanceof VampireEntity || self instanceof VampflyerEntity) {
            return source.is(DamageTypes.FALL)
                    || source.is(DamageTypes.WITHER)
                    || source.is(DamageTypes.WITHER_SKULL);
        }
        return false;
    }

    @Unique
    private void ee$dispatchHurtProcedure(DamageSource source) {
        Object self = this;
        if (self instanceof CrawlerEntity) {
            CrawlerHurtProcedure.execute(this, source.getEntity());
        } else if (self instanceof DirewolfEntity) {
            DireleapFireProcedure.execute(this);
        } else if (self instanceof EquestrianEntity) {
            EquestrianHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, source.getEntity());
        } else if (self instanceof FallerEntity) {
            FallerHurtProcedure.execute(this, source.getEntity());
        } else if (self instanceof FlutterflyEntity) {
            FlutterflyHurtProcedure.execute(this.level(), this, source.getEntity());
        } else if (self instanceof GoblinEntity) {
            GoblinHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this);
        } else if (self instanceof HouseflyEntity) {
            HouseflyHurtProcedure.execute(this.level(), this, source.getEntity());
        } else if (self instanceof HuntsmanEntity) {
            HuntsmanHurtProcedure.execute(this, source.getEntity());
        } else if (self instanceof IntruderEntity) {
            IntruderHurtProcedure.execute(this);
        } else if (self instanceof SilverqueenattackingEntity || self instanceof SilverqueenbodilessEntity) {
            SpawnSilverfishProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
        } else if (self instanceof SluggerEntity) {
            SluggerHurtProcedure.execute(this.level(), this, source.getEntity());
        } else if (self instanceof SprinterEntity) {
            SprinterHurtProcedure.execute(this.level(), this, source.getEntity());
        } else if (self instanceof StarvedEntity) {
            StarvedHurtProcedure.execute(this);
        } else if (self instanceof TarantulaEntity) {
            TarantulaHurtProcedure.execute(this.level(), this);
        } else if (self instanceof TrollEntity) {
            TrollHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, source.getEntity());
        } else if (self instanceof TrollenragedEntity) {
            TrollEnragedHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, source.getEntity());
        } else if (self instanceof VampireEntity || self instanceof VampflyerEntity) {
            VampireHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, source.getEntity());
        } else if (self instanceof WaspEntity) {
            WaspHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this);
        }
    }
}
