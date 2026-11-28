package com.hp.enemyexpansionbugfix.mixin.client;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.client.model.Modelsilverhat;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 Modelsilverhat#createBodyLayer 中 silverhead 部件重复添加完全一致的立方体导致的共面闪烁（Z-Fighting）。
 */
@Mixin(value = Modelsilverhat.class, remap = false)
public abstract class ModelsilverhatFixMixin {

    @Inject(method = "createBodyLayer", at = @At("HEAD"), cancellable = true, remap = false)
    private static void eeBugFix$deduplicateSilverheadCube(CallbackInfoReturnable<LayerDefinition> cir) {
        if (!EeBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition head = partdefinition.addOrReplaceChild(
                "head",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -8.1F, -4.5F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.1F, 0.5F)
        );
        // 仅保留单个 silverhead 立方体，移除原版重复添加的共面重影立方体
        PartDefinition silverhead = head.addOrReplaceChild(
                "silverhead",
                CubeListBuilder.create()
                        .texOffs(0, 32)
                        .addBox(-6.0F, -6.0F, -4.5F, 12.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.3927F, 0.0F, 0.0F)
        );
        PartDefinition neck = silverhead.addOrReplaceChild(
                "neck",
                CubeListBuilder.create()
                        .texOffs(0, 48)
                        .addBox(-5.0F, -3.0F, -4.2F, 10.0F, 6.0F, 4.0F, new CubeDeformation(0.5F))
                        .texOffs(0, 15)
                        .addBox(-6.0F, -5.0F, 1.8F, 12.0F, 6.0F, 1.0F, new CubeDeformation(2.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -4.0F, 0.3927F, 0.0F, 0.0F)
        );
        neck.addOrReplaceChild(
                "head2",
                CubeListBuilder.create()
                        .texOffs(0, 25)
                        .addBox(-6.0F, -4.0F, 1.5F, 12.0F, 5.0F, 1.0F, new CubeDeformation(1.0F))
                        .texOffs(1, 59)
                        .addBox(-3.0F, -1.0F, -1.5F, 6.0F, 3.0F, 2.0F, new CubeDeformation(0.5F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -5.0F, 0.3927F, 0.0F, 0.0F)
        );
        PartDefinition bodyback = silverhead.addOrReplaceChild(
                "bodyback",
                CubeListBuilder.create()
                        .texOffs(32, 52)
                        .addBox(-5.0F, 0.5F, 0.5F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.5F))
                        .texOffs(0, 15)
                        .addBox(-6.0F, -1.5F, 2.5F, 12.0F, 6.0F, 1.0F, new CubeDeformation(2.0F)),
                PartPose.offsetAndRotation(0.0F, -4.5F, 4.0F, -0.3927F, 0.0F, 0.0F)
        );
        PartDefinition bodyback2 = bodyback.addOrReplaceChild(
                "bodyback2",
                CubeListBuilder.create()
                        .texOffs(40, 44)
                        .addBox(-4.0F, 0.5F, 0.5F, 8.0F, 4.0F, 4.0F, new CubeDeformation(0.5F))
                        .texOffs(0, 25)
                        .addBox(-6.0F, -1.5F, 1.5F, 12.0F, 5.0F, 1.0F, new CubeDeformation(1.0F)),
                PartPose.offsetAndRotation(0.0F, 2.0F, 7.0F, -0.3927F, 0.0F, 0.0F)
        );
        PartDefinition bodyback3 = bodyback2.addOrReplaceChild(
                "bodyback3",
                CubeListBuilder.create()
                        .texOffs(44, 38)
                        .addBox(-3.0F, 0.5F, 0.5F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.5F))
                        .texOffs(0, 25)
                        .addBox(-6.0F, -2.5F, 0.5F, 12.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 2.0F, 5.0F, -0.3927F, 0.0F, 0.0F)
        );
        bodyback3.addOrReplaceChild(
                "bodytail",
                CubeListBuilder.create()
                        .texOffs(52, 32)
                        .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.5F)),
                PartPose.offsetAndRotation(0.0F, 1.5F, 5.0F, -0.3927F, 0.0F, 0.0F)
        );
        cir.setReturnValue(LayerDefinition.create(meshdefinition, 64, 64));
    }
}
