package com.hp.enemyexpansionbugfix.helper;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 跨模块共享运行时工具：延迟队列停服清理回调、安全进度授予、自然到期状态传递、
 * 召唤密度上限检测、安全药水续期/移除与 Silverfriends 队伍工具。
 */
public final class EeBugFixHelper {

    /** 停服时清理 EnemyexpansionMod.workQueue 的回调 */
    public static volatile Runnable clearWorkQueueCallback;

    /** 标记当前是否正处于 LivingEntity#tickEffects 自然到期调用链中（MCR-25） */
    public static final ThreadLocal<Boolean> NATURAL_EXPIRY_CONTEXT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 记录自然到期瞬间 ExplosiveLaunch 等效果的真实 amplifier，修复原版先删 map 导致反查恒为 0 的缺陷 */
    public static final ThreadLocal<Integer> EXPIRING_EFFECT_AMPLIFIER = ThreadLocal.withInitial(() -> -1);

    /** 标记当前是否正在重写 Enemy Expansion 的刷怪谓词，避免在 SpawnPlacements.<clinit> 阶段访问尚未初始化的 Mixin 静态字段 */
    public static final ThreadLocal<Boolean> REWRITING_SPAWN_PLACEMENT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** 防止 FallerNukedProcedure / 变身 / 转化过程在同一实体上重入重复执行（MCR-16 / MCR-28） */
    private static final Set<Entity> TRANSFORMED_OR_NUKED_ENTITIES = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** 记录已经排队的吸血鬼点燃自爆实体，防止连击排队多次核爆 */
    private static final Set<Entity> IGNITED_VAMPIRES = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** 记录实体在最近一次有效 hurt 中消耗的无敌帧时间戳，避免重复或免疫受击误触发 */
    private static final Map<Entity, Long> HURT_COOLDOWN_TICK = Collections.synchronizedMap(new WeakHashMap<>());

    private EeBugFixHelper() {
    }

    public static void clearTransientRuntimeState() {
        TRANSFORMED_OR_NUKED_ENTITIES.clear();
        IGNITED_VAMPIRES.clear();
        HURT_COOLDOWN_TICK.clear();
    }

    /**
     * 安全授予玩家指定进度，完整判空避免整合包裁剪进度时抛出 NPE（MCR-31）。
     */
    public static void grantAdvancementSafely(@Nullable Entity entity, String advancementId) {
        if (!(entity instanceof ServerPlayer player) || player.server == null || !player.isAlive() || player.hasDisconnected()) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(advancementId);
        if (id == null) {
            return;
        }
        Advancement advancement = player.server.getAdvancements().getAdvancement(id);
        if (advancement == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(advancement, criterion);
            }
        }
    }

    /**
     * 仅在服务端、实体存活且未移除时执行一次性转化/引爆占位锁，防止同 tick 多段伤或连击复制实体（MCR-16）。
     */
    public static boolean tryAcquireOneShotLock(@Nullable Entity entity) {
        if (entity == null || entity.isRemoved()) {
            return false;
        }
        if (entity instanceof LivingEntity living && !living.isAlive()) {
            return false;
        }
        return TRANSFORMED_OR_NUKED_ENTITIES.add(entity);
    }

    public static boolean isOneShotLocked(@Nullable Entity entity) {
        return entity != null && TRANSFORMED_OR_NUKED_ENTITIES.contains(entity);
    }

    public static boolean tryMarkVampireIgnited(@Nullable Entity entity) {
        return entity != null && IGNITED_VAMPIRES.add(entity);
    }

    public static void clearVampireIgnited(@Nullable Entity entity) {
        if (entity != null) {
            IGNITED_VAMPIRES.remove(entity);
        }
    }

    /**
     * 判断实体当前是否处于创造或旁观模式（双端安全，彻底替代 MCR-03 中直接引用 Minecraft.getInstance() 的匿名类）。
     */
    public static boolean isCreativeOrSpectator(@Nullable Entity entity) {
        return entity instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    /**
     * 判断玩家是否处于生存或冒险模式（双端安全，等价替代 CrawlerCollideProcedure 的 checkGamemode）。
     */
    public static boolean isSurvivalOrAdventure(@Nullable Entity entity) {
        return entity instanceof Player player && !player.isCreative() && !player.isSpectator();
    }

    /**
     * 判断指定实体周围 24 格内的同类实体数量是否尚未超过配置的召唤密度上限（MCR-15）。
     */
    public static <T extends Entity> boolean canSummonMoreNearby(ServerLevel level, double x, double y, double z, Class<T> entityClass) {
        int cap = EeBugFixConfig.getSummonDensityCap();
        AABB box = new AABB(x - 24.0, y - 24.0, z - 24.0, x + 24.0, y + 24.0, z + 24.0);
        return level.getEntitiesOfClass(entityClass, box, Entity::isAlive).size() < cap;
    }

    /**
     * 安全续期药水效果：仅在服务端、缺少该效果、等级偏低或剩余时长低于阈值时才调用 addEffect，
     * 消除每 tick 无条件 addEffect 造成的 effectsDirty 同步包风暴（MCR-27）。
     */
    public static void refreshEffectIfNeeded(
            @Nullable LivingEntity entity,
            @Nullable MobEffect effect,
            int duration,
            int amplifier,
            boolean ambient,
            boolean visible,
            int refreshThreshold
    ) {
        if (entity == null || effect == null || entity.level().isClientSide() || !entity.isAlive()) {
            return;
        }
        MobEffectInstance current = entity.getEffect(effect);
        if (current == null || current.getAmplifier() < amplifier || current.getDuration() <= refreshThreshold) {
            entity.addEffect(new MobEffectInstance(effect, duration, amplifier, ambient, visible));
        }
    }

    /**
     * 安全移除药水效果：仅在服务端且确实持有该效果时才调用 removeEffect，消除空移除触发的 MobEffectEvent.Remove 风暴（MCR-27）。
     */
    public static void removeEffectSafely(@Nullable LivingEntity entity, @Nullable MobEffect effect) {
        if (entity == null || effect == null || entity.level().isClientSide()) {
            return;
        }
        if (entity.hasEffect(effect)) {
            entity.removeEffect(effect);
        }
    }

    /**
     * 直接使用 Scoreboard Java API 将实体加入 Silverfriends 队伍，取代原模组 entity=null 静默失败的 mcfunction（MCR-34）。
     */
    public static void joinSilverfriendsTeam(ServerLevel level, @Nullable Entity entity) {
        if (level == null || entity == null || !entity.isAlive()) {
            return;
        }
        Scoreboard scoreboard = level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam("Silverfriends");
        if (team == null) {
            team = scoreboard.addPlayerTeam("Silverfriends");
        }
        String entryName = entity.getScoreboardName();
        if (scoreboard.getPlayersTeam(entryName) != team) {
            scoreboard.addPlayerToTeam(entryName, team);
        }
    }

    /**
     * 简易防同 tick 重复触发门控。
     */
    public static boolean checkCooldownPassed(@Nullable Entity entity, long nowTick, int cooldownTicks) {
        if (entity == null) {
            return false;
        }
        Long prev = HURT_COOLDOWN_TICK.get(entity);
        if (prev != null && nowTick - prev < cooldownTicks) {
            return false;
        }
        HURT_COOLDOWN_TICK.put(entity, nowTick);
        return true;
    }
}
