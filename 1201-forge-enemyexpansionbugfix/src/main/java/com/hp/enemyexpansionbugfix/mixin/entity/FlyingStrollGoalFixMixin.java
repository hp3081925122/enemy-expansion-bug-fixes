package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-17②：优化 4 个飞行怪（Flutterfly、Housefly、Vampflyer、Wasp）的匿名随机漫游 Goal（$2），
 * 最多采样 10 次合法空气方块坐标，杜绝盲选地下实心岩层触发 3D FlyingPathNavigation A* 寻路卡顿。
 */
@Mixin(targets = {
        "net.mcreator.enemyexpansion.entity.FlutterflyEntity$2",
        "net.mcreator.enemyexpansion.entity.HouseflyEntity$2",
        "net.mcreator.enemyexpansion.entity.VampflyerEntity$2",
        "net.mcreator.enemyexpansion.entity.WaspEntity$2"
})
public abstract class FlyingStrollGoalFixMixin extends RandomStrollGoal {

    protected FlyingStrollGoalFixMixin(PathfinderMob mob, double speedModifier, int interval) {
        super(mob, speedModifier, interval);
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private void ee$selectValidAirPosition(CallbackInfoReturnable<Vec3> cir) {
        if (!EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return;
        }
        Level level = this.mob.level();
        RandomSource random = this.mob.getRandom();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 10; i++) {
            double dirX = this.mob.getX() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
            double dirY = this.mob.getY() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
            double dirZ = this.mob.getZ() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
            cursor.set(dirX, dirY, dirZ);
            if (level.isInWorldBounds(cursor) && level.isEmptyBlock(cursor)) {
                cir.setReturnValue(new Vec3(dirX, dirY, dirZ));
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
