package com.hp.enemyexpansionbugfix.mixin.common;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.init.EntityAnimationFactory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoEntity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 优化双端 EntityAnimationFactory#onEntityTick（MCR-38）：
 * 首行以 GeoEntity 与包前缀快速过滤全服无关实体，彻底消除每 tick 25 次无短路 instanceof；
 * 服务端保留至少 2 个 tick 供 ServerEntity 同步发包后再重置 "undefined"，根治单次动画被同 tick 吞掉。
 */
@Mixin(value = EntityAnimationFactory.class, remap = false)
public abstract class EntityAnimationFactoryMixin {

    @Unique
    private static final String EE_ENTITY_PREFIX = "net.mcreator.enemyexpansion.entity.";

    @Unique
    private static final MethodHandle[] EE_NO_HANDLE = new MethodHandle[0];

    @Unique
    private static final ConcurrentHashMap<Class<?>, MethodHandle[]> EE_HANDLE_CACHE = new ConcurrentHashMap<>();

    /** 记录服务端实体上次观测到的非空同步动画名，延迟 2 tick 归位防止同 tick 覆盖吞动画 */
    @Unique
    private static final Map<LivingEntity, String> EE_SERVER_LAST_ANIM = Collections.synchronizedMap(new WeakHashMap<>());

    /** 记录服务端实体首次观测到当前动画名的实体刻度 */
    @Unique
    private static final Map<LivingEntity, Integer> EE_SERVER_FIRST_TICK = Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "onEntityTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void eeBugFix$optimizeEntityAnimationTick(LivingEvent.LivingTickEvent event, CallbackInfo ci) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (event == null) {
            return;
        }
        LivingEntity entity = event.getEntity();
        // 首行快速过滤全服绝大部分非 GeoEntity 实体
        if (!(entity instanceof GeoEntity)) {
            return;
        }
        Class<?> clazz = entity.getClass();
        if (!clazz.getName().startsWith(EE_ENTITY_PREFIX)) {
            return;
        }

        MethodHandle[] handles = EE_HANDLE_CACHE.computeIfAbsent(clazz, EntityAnimationFactoryMixin::eeBugFix$resolveHandles);
        if (handles.length != 3) {
            return;
        }

        try {
            String synced = (String) handles[0].invoke(entity);
            if (synced == null || "undefined".equals(synced)) {
                if (!entity.level().isClientSide()) {
                    EE_SERVER_LAST_ANIM.remove(entity);
                    EE_SERVER_FIRST_TICK.remove(entity);
                }
                return;
            }

            if (entity.level().isClientSide()) {
                // 客户端侧直接消费动画并重置同步值，防止同一动画反复重播
                handles[1].invoke(entity, "undefined");
                handles[2].invoke(entity, synced);
            } else {
                // 服务端侧保留至少 2 个 tick 供脏数据同步发包后再归位，防止联机与单机吞动画
                int nowTick = entity.tickCount;
                String prevAnim = EE_SERVER_LAST_ANIM.get(entity);
                Integer firstTick = EE_SERVER_FIRST_TICK.get(entity);
                if (firstTick == null || !synced.equals(prevAnim)) {
                    EE_SERVER_LAST_ANIM.put(entity, synced);
                    EE_SERVER_FIRST_TICK.put(entity, nowTick);
                } else if (nowTick - firstTick >= 2) {
                    handles[1].invoke(entity, "undefined");
                    handles[2].invoke(entity, synced);
                    EE_SERVER_LAST_ANIM.remove(entity);
                    EE_SERVER_FIRST_TICK.remove(entity);
                }
            }
        } catch (Throwable ignored) {
            // 防御异常保护实体主循环
        }
    }

    @Unique
    private static MethodHandle[] eeBugFix$resolveHandles(Class<?> clazz) {
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle getSynced = lookup.findVirtual(clazz, "getSyncedAnimation", MethodType.methodType(String.class));
            MethodHandle setAnim = lookup.findVirtual(clazz, "setAnimation", MethodType.methodType(void.class, String.class));
            MethodHandle setProc = lookup.findSetter(clazz, "animationprocedure", String.class);
            return new MethodHandle[]{getSynced, setAnim, setProc};
        } catch (Throwable ignored) {
            return EE_NO_HANDLE;
        }
    }
}
