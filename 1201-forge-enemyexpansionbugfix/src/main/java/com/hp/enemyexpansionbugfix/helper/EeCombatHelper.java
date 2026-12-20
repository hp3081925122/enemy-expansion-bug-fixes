package com.hp.enemyexpansionbugfix.helper;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.GoblinEntity;
import net.mcreator.enemyexpansion.entity.GoblinFearEntity;
import net.mcreator.enemyexpansion.entity.ScorpionEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.procedures.VampireIgnitionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;

import java.util.ArrayList;

import static com.hp.enemyexpansionbugfix.helper.EeProcedureHelper.*;

/** 只在服务端确认正伤害后结算命中效果，避免提前扣经验或在无敌帧内重复施加。 */
public final class EeCombatHelper {
    private EeCombatHelper() {
    }

    public static void onDamage(ServerLevel level, LivingEntity victim, Entity attacker) {
        if (!victim.isAlive() || EeBugFixHelper.isCreativeOrSpectator(victim)) {
            return;
        }
        if (attacker instanceof VampireEntity || attacker instanceof VampflyerEntity) {
            bite(level, victim, (LivingEntity) attacker);
        } else if (victim instanceof VampireEntity || victim instanceof VampflyerEntity) {
            summonFear(level, victim, victim.blockPosition().offset(-2, 0, -2));
            VampireIgnitionProcedure.execute(level, victim.getX(), victim.getY(), victim.getZ(), victim);
        }

        if (attacker instanceof GoblinEntity goblin) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 0, false, true));
            if (victim instanceof Player player) {
                player.giveExperiencePoints(-20);
                playServerSound(level, victim.blockPosition(), SOUND_XP_PICKUP, SoundSource.HOSTILE, 1.0F, 0.5F);
            }
            summonFear(level, victim, victim.blockPosition());
            goblin.setAnimation("sprint");
        }

        if (victim instanceof ScorpionEntity) {
            victim.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0));
            victim.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.SANDSTORM.get(), 120, 0));
        } else if (attacker instanceof ScorpionEntity) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
        }

        if (attacker instanceof LivingEntity wearer && wearsSilverhead(wearer)
                && victim != wearer && !wearsSilverhead(victim) && !wearer.isAlliedTo(victim)) {
            Vec3 center = victim.position();
            AABB box = new AABB(center, center).inflate(8.0);
            for (Silverfish fish : level.getEntitiesOfClass(Silverfish.class, box, Entity::isAlive)) {
                if (fish != victim && !fish.isAlliedTo(victim) && fish.canAttack(victim)) {
                    fish.setTarget(victim);
                }
            }
        }
    }

    private static void bite(ServerLevel level, LivingEntity victim, LivingEntity vampire) {
        playServerSound(level, victim.blockPosition(), SOUND_PHANTOM_BITE, SoundSource.HOSTILE, 1.0F, 1.0F);
        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, true));
        victim.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.BITTEN.get(), 200, 0, false, true));
        if (!vampire.isAlive()) {
            return;
        }
        summonFear(level, victim, victim.blockPosition().offset(-2, 0, -2));
        // 使用快照避免清除过程重入，保留变形锁。瞬间伤害按原版亡灵规则立即结算治疗。
        MobEffect morphlocked = EnemyexpansionModMobEffects.MORPHLOCKED.get();
        for (MobEffectInstance instance : new ArrayList<>(vampire.getActiveEffects())) {
            if (instance.getEffect() != morphlocked) {
                vampire.removeEffect(instance.getEffect());
            }
        }
        MobEffects.HARM.applyInstantenousEffect(null, null, vampire, 0, 1.0D);
        vampire.setDeltaMovement(new Vec3(
                Math.sin(Math.toRadians(victim.getYRot() + 180.0F)) * 1.5,
                Math.sin(Math.toRadians(-victim.getXRot())) + 0.3,
                Math.cos(Math.toRadians(victim.getYRot())) * 1.5
        ));
        vampire.hurtMarked = true;
    }

    private static void summonFear(ServerLevel level, LivingEntity victim, BlockPos pos) {
        if (EeBugFixHelper.canSummonMoreNearby(level, victim.getX(), victim.getY(), victim.getZ(), GoblinFearEntity.class)) {
            Entity fear = EnemyexpansionModEntities.GOBLIN_FEAR.get().spawn(level, pos, MobSpawnType.MOB_SUMMONED);
            if (fear != null) {
                fear.setYRot(level.getRandom().nextFloat() * 360.0F);
            }
        }
    }

    private static boolean wearsSilverhead(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(EnemyexpansionModItems.SILVERHEAD_HELMET.get());
    }

    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Silverfish && event.getNewTarget() != null
                && EeBugFixConfig.isCombatEffectsAndProceduresEnabled() && wearsSilverhead(event.getNewTarget())) {
            event.setNewTarget(null);
        }
    }

    /** 补上先被锁定、后戴帽的情况，不占用任何实体的计分板队伍。 */
    public static void protectWearer(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof Silverfish fish && wearsSilverhead(event.getEntity())) {
            event.setCanceled(true);
            if (!fish.level().isClientSide() && fish.getTarget() == event.getEntity()) {
                fish.setTarget(null);
            }
        }
    }
}
