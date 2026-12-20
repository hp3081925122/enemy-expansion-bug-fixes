package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.procedures.StarvedGUIStolenFromProcedure;
import net.mcreator.enemyexpansion.world.inventory.StarvedGUIMenu;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * 修复 StarvedGUIMenu 容器漏洞（MCR-13 / MCR-56 / MCR-35）：
 * 1. stillValid 增加未绑定拦截、维度一致性与 8 格距离上限校验，杜绝千里远程交互；
 * 2. slotChanged 改为服务端权威直接触发音效并接入绝版成就 enemyexpansion:starved_steal，
 *    客户端不再本地执行或发送多余 C2S 包，彻底消除双重啃咬音效与客户端伪造绕过。
 */
@Mixin(StarvedGUIMenu.class)
public abstract class StarvedGUIMenuMixin extends AbstractContainerMenu {

    @Shadow(remap = false)
    @Final
    public Level world;

    @Shadow(remap = false)
    @Final
    public Player entity;

    @Shadow(remap = false)
    public int x;

    @Shadow(remap = false)
    public int y;

    @Shadow(remap = false)
    public int z;

    @Shadow(remap = false)
    private ContainerLevelAccess access;

    @Shadow(remap = false)
    private boolean bound;

    @Shadow(remap = false)
    private Supplier<Boolean> boundItemMatcher;

    @Shadow(remap = false)
    private Entity boundEntity;

    @Shadow(remap = false)
    private BlockEntity boundBlockEntity;

    protected StarvedGUIMenuMixin(@Nullable MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void eebugfix$validateStarvedMenuRange(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        if (!this.bound || player == null) {
            cir.setReturnValue(false);
            return;
        }
        if (this.boundItemMatcher != null) {
            cir.setReturnValue(Boolean.TRUE.equals(this.boundItemMatcher.get()));
            return;
        }
        if (this.boundBlockEntity != null) {
            cir.setReturnValue(AbstractContainerMenu.stillValid(
                    this.access, player, this.boundBlockEntity.getBlockState().getBlock()));
            return;
        }
        if (this.boundEntity != null) {
            boolean valid = this.boundEntity.isAlive()
                    && !this.boundEntity.isRemoved()
                    && this.boundEntity.level() == player.level()
                    && this.boundEntity.distanceToSqr(player) <= 64.0;
            cir.setReturnValue(valid);
            return;
        }
        cir.setReturnValue(false);
    }

    // 只有合并到已有栈的分支误传了旧物品，空槽分支保留原调用。
    @Redirect(method = "moveItemStackTo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/Slot;mayPlace(Lnet/minecraft/world/item/ItemStack;)Z", ordinal = 0))
    private boolean eebugfix$checkIncomingStack(Slot slot, ItemStack existing, ItemStack moving,
                                                int start, int end, boolean reverse) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return slot.mayPlace(existing);
        }
        return !existing.isEmpty() && slot.mayPlace(moving);
    }

    @Inject(method = "slotChanged", at = @At("HEAD"), cancellable = true, remap = false)
    private void eebugfix$serverAuthoritativeSlotChanged(int slotid, int ctype, int meta, CallbackInfo ci) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (this.world == null || this.world.isClientSide()) {
            return;
        }
        if (slotid == 0 && ctype == 1) {
            double soundX = this.boundEntity != null ? this.boundEntity.getX() : this.x;
            double soundY = this.boundEntity != null ? this.boundEntity.getY() : this.y;
            double soundZ = this.boundEntity != null ? this.boundEntity.getZ() : this.z;
            StarvedGUIStolenFromProcedure.execute(this.world, soundX, soundY, soundZ);
            if (EeBugFixConfig.isWireUnobtainableAdvancementsEnabled()) {
                EeBugFixHelper.grantAdvancementSafely(this.entity, "enemyexpansion:starved_steal");
            }
        }
    }
}
