package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.network.StarvedGUISlotMessage;
import net.mcreator.enemyexpansion.world.inventory.StarvedGUIMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-05 与 MCR-02：
 * 1. 加固 StarvedGUISlotMessage.handleSlotAction，校验服务端、打开状态、区块加载与 10 格距离，
 *    且因 StarvedGUIMenu 已在服务端权威处理槽位事件，直接拦截所有客户端伪造的远程音效包；
 * 2. 将 registerMessage 移入 FMLCommonSetupEvent#enqueueWork，消除网络消息注册并发风险。
 */
@Mixin(value = StarvedGUISlotMessage.class, remap = false)
public abstract class StarvedGUISlotMessageMixin {

    @Inject(method = "handleSlotAction", at = @At("HEAD"), cancellable = true)
    private static void eebugfix$secureHandleSlotAction(
            Player entity, int slot, int changeType, int meta, int x, int y, int z, CallbackInfo ci) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        if (!(entity.containerMenu instanceof StarvedGUIMenu)) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (!entity.level().hasChunkAt(pos)) {
            return;
        }
        if (entity.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) > 100.0) {
            return;
        }
        // StarvedGUIMenu#slotChanged 已在服务端直接权威执行音效与进度发放，此处不再响应客户端 C2S 包
    }

    @Inject(method = "registerMessage", at = @At("HEAD"), cancellable = true)
    private static void eebugfix$enqueueRegisterMessage(FMLCommonSetupEvent event, CallbackInfo ci) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (event != null) {
            event.enqueueWork(() -> EnemyexpansionMod.addNetworkMessage(
                    StarvedGUISlotMessage.class,
                    StarvedGUISlotMessage::buffer,
                    StarvedGUISlotMessage::new,
                    StarvedGUISlotMessage::handler
            ));
        }
    }
}
