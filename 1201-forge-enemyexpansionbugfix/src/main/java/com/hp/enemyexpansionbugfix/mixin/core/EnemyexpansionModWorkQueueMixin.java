package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.EnemyExpansionBugFixMod;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

/**
 * 修复 MCR-01：加固 EnemyexpansionMod.workQueue，钳位非正延迟、阻断非服务端与无运行服务器期间的入队、
 * 使用 O(N) 迭代移除与单任务异常隔离，并注册停服清理回调。
 */
@Mixin(value = EnemyexpansionMod.class, remap = false)
public abstract class EnemyexpansionModWorkQueueMixin {

    @Shadow
    @Final
    private static Collection<AbstractMap.SimpleEntry<Runnable, Integer>> workQueue;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void eebugfix$registerWorkQueueCleanup(CallbackInfo ci) {
        EeBugFixHelper.clearWorkQueueCallback = workQueue::clear;
    }

    @Inject(method = "queueServerWork", at = @At("HEAD"), cancellable = true)
    private static void eebugfix$safeQueueServerWork(int tick, Runnable action, CallbackInfo ci) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (action == null) {
            return;
        }
        if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER
                && ServerLifecycleHooks.getCurrentServer() != null) {
            int safeTick = tick <= 0 ? 1 : tick;
            workQueue.add(new AbstractMap.SimpleEntry<>(action, safeTick));
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void eebugfix$safeTickWorkQueue(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (workQueue.isEmpty()) {
            return;
        }
        List<Runnable> ready = new ArrayList<>();
        Iterator<AbstractMap.SimpleEntry<Runnable, Integer>> iterator = workQueue.iterator();
        while (iterator.hasNext()) {
            AbstractMap.SimpleEntry<Runnable, Integer> entry = iterator.next();
            if (entry == null || entry.getKey() == null) {
                iterator.remove();
                continue;
            }
            Integer value = entry.getValue();
            int remaining = (value == null ? 0 : value) - 1;
            if (remaining <= 0) {
                ready.add(entry.getKey());
                iterator.remove();
            } else {
                entry.setValue(remaining);
            }
        }
        for (Runnable task : ready) {
            try {
                task.run();
            } catch (Throwable t) {
                EnemyExpansionBugFixMod.LOGGER.error("Uncaught exception in EnemyexpansionMod delayed workQueue task", t);
            }
        }
    }
}
