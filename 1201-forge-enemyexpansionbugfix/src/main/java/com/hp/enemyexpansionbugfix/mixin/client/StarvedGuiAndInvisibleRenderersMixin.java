package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.client.EeClientRenderHelper;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.mcreator.enemyexpansion.client.gui.StarvedGUIScreen;
import net.mcreator.enemyexpansion.client.renderer.GoblinFearRenderer;
import net.mcreator.enemyexpansion.client.renderer.InvisicreeperRenderer;
import net.mcreator.enemyexpansion.entity.GoblinFearEntity;
import net.mcreator.enemyexpansion.entity.InvisicreeperEntity;
import net.mcreator.enemyexpansion.world.inventory.StarvedGUIMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 Starved 容器界面每帧构造贴图路径、双重全尺寸覆盖绘制与 1px 偏移错位，
 * 并修复 GoblinFearRenderer / InvisicreeperRenderer 每帧构造 nothing.png 路径（MCR-39）。
 */
public final class StarvedGuiAndInvisibleRenderersMixin {

    private StarvedGuiAndInvisibleRenderersMixin() {
    }

    /**
     * 优化 StarvedGUIScreen 背景绘制并补全 ESC 按键空指针守卫。
     */
    @Mixin(StarvedGUIScreen.class)
    public static abstract class StarvedGuiScreenMixin extends AbstractContainerScreen<StarvedGUIMenu> {

        protected StarvedGuiScreenMixin(StarvedGUIMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
        private void eeBugFix$optimizeStarvedRenderBg(
                GuiGraphics guiGraphics,
                float partialTicks,
                int gx,
                int gy,
                CallbackInfo ci
        ) {
            if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
                return;
            }
            ci.cancel();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            // 直接绘制缓存的整图 starved_gui_face.png 并校正原 leftPos - 1 偏移，消除冗余底图绘制与 1px 灰边错位
            guiGraphics.blit(
                    EeClientRenderHelper.STARVED_GUI_FACE_TEXTURE,
                    this.leftPos,
                    this.topPos,
                    0.0F,
                    0.0F,
                    176,
                    166,
                    176,
                    166
            );
            RenderSystem.disableBlend();
        }

        @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
        private void eeBugFix$guardEscapeKeyPressed(
                int key,
                int scanCode,
                int modifiers,
                CallbackInfoReturnable<Boolean> cir
        ) {
            if (key == 256) {
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.closeContainer();
                    cir.setReturnValue(true);
                } else {
                    cir.setReturnValue(false);
                }
            }
        }
    }

    /**
     * 缓存 GoblinFearRenderer 的空白贴图常量，消除每帧 new ResourceLocation。
     */
    @Mixin(GoblinFearRenderer.class)
    public static abstract class GoblinFearRendererMixin {

        @Inject(
                method = "getTextureLocation(Lnet/mcreator/enemyexpansion/entity/GoblinFearEntity;)Lnet/minecraft/resources/ResourceLocation;",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private void eeBugFix$cacheGoblinFearTexture(
                GoblinFearEntity entity,
                CallbackInfoReturnable<ResourceLocation> cir
        ) {
            if (EeBugFixConfig.isClientRenderOptimizationEnabled()) {
                cir.setReturnValue(EeClientRenderHelper.NOTHING_TEXTURE);
            }
        }
    }

    /**
     * 缓存 InvisicreeperRenderer 的空白贴图常量，消除每帧 new ResourceLocation。
     */
    @Mixin(InvisicreeperRenderer.class)
    public static abstract class InvisicreeperRendererMixin {

        @Inject(
                method = "getTextureLocation(Lnet/mcreator/enemyexpansion/entity/InvisicreeperEntity;)Lnet/minecraft/resources/ResourceLocation;",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private void eeBugFix$cacheInvisicreeperTexture(
                InvisicreeperEntity entity,
                CallbackInfoReturnable<ResourceLocation> cir
        ) {
            if (EeBugFixConfig.isClientRenderOptimizationEnabled()) {
                cir.setReturnValue(EeClientRenderHelper.NOTHING_TEXTURE);
            }
        }
    }
}
