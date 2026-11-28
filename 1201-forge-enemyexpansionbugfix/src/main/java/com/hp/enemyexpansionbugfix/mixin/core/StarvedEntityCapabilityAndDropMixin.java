package com.hp.enemyexpansionbugfix.mixin.core;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import io.netty.buffer.Unpooled;
import net.mcreator.enemyexpansion.entity.StarvedEntity;
import net.mcreator.enemyexpansion.procedures.OpenStarvedGUIProcedure;
import net.mcreator.enemyexpansion.world.inventory.StarvedGUIMenu;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import net.minecraftforge.network.NetworkHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * 修复 StarvedEntity 的三类缺陷：
 * 1. MCR-11：缓存物品栏 LazyOptional 并在 invalidateCaps / reviveCaps 时正确失效，避免每次查询重建包装对象导致泄漏；
 * 2. dropEquipment：掉落时复制 ItemStack 并清空槽位，杜绝引用共享与二次死亡复制物品；
 * 3. mobInteract：优先保留命名牌/拴绳等父类安全交互，本地化容器标题（MCR-43），并仅在服务端调用 OpenStarvedGUIProcedure 避免客户端污染队列与双重音效。
 */
@Mixin(StarvedEntity.class)
public abstract class StarvedEntityCapabilityAndDropMixin extends Monster {

    @Shadow(remap = false)
    @Final
    private ItemStackHandler inventory;

    @Shadow(remap = false)
    @Final
    private CombinedInvWrapper combined;

    @Unique
    private LazyOptional<IItemHandler> eebugfix$cachedHandler;

    protected StarvedEntityCapabilityAndDropMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void eebugfix$cachedGetCapability(Capability<T> capability, @Nullable Direction side, CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER && side == null) {
            if (this.isAlive() && !this.isRemoved()) {
                if (this.eebugfix$cachedHandler == null || !this.eebugfix$cachedHandler.isPresent()) {
                    this.eebugfix$cachedHandler = LazyOptional.of(() -> this.combined);
                }
                cir.setReturnValue(this.eebugfix$cachedHandler.cast());
            } else {
                cir.setReturnValue(super.getCapability(capability, side));
            }
        }
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (this.eebugfix$cachedHandler != null) {
            this.eebugfix$cachedHandler.invalidate();
            this.eebugfix$cachedHandler = null;
        }
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.eebugfix$cachedHandler = null;
    }

    @Inject(method = "dropEquipment", at = @At("HEAD"), cancellable = true)
    private void eebugfix$safeDropEquipment(CallbackInfo ci) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        ci.cancel();
        super.dropEquipment();
        for (int i = 0; i < this.inventory.getSlots(); i++) {
            ItemStack itemstack = this.inventory.getStackInSlot(i);
            if (!itemstack.isEmpty()) {
                if (!EnchantmentHelper.hasVanishingCurse(itemstack)) {
                    this.spawnAtLocation(itemstack.copy());
                }
                this.inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void eebugfix$safeMobInteract(Player sourceentity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        InteractionResult superResult = super.mobInteract(sourceentity, hand);
        if (superResult.consumesAction()) {
            cir.setReturnValue(superResult);
            return;
        }
        ItemStack held = sourceentity.getItemInHand(hand);
        if (held.is(Items.NAME_TAG) || held.is(Items.LEAD)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (!this.isAlive() || this.isRemoved() || sourceentity.isSpectator()) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        StarvedEntity self = (StarvedEntity) (Object) this;
        if (sourceentity instanceof ServerPlayer serverPlayer) {
            Component title = EeBugFixConfig.isLocalizeHardcodedTooltipsEnabled()
                    ? Component.translatable("entity.enemyexpansion.starved")
                    : Component.literal("Starved");
            NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return title;
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
                    FriendlyByteBuf packetBuffer = new FriendlyByteBuf(Unpooled.buffer());
                    try {
                        packetBuffer.writeBlockPos(sourceentity.blockPosition());
                        packetBuffer.writeByte(0);
                        packetBuffer.writeVarInt(self.getId());
                        return new StarvedGUIMenu(id, inv, packetBuffer);
                    } finally {
                        packetBuffer.release();
                    }
                }
            }, buf -> {
                buf.writeBlockPos(sourceentity.blockPosition());
                buf.writeByte(0);
                buf.writeVarInt(self.getId());
            });
        }
        if (!this.level().isClientSide()) {
            OpenStarvedGUIProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), self, sourceentity);
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(this.level().isClientSide()));
    }
}
