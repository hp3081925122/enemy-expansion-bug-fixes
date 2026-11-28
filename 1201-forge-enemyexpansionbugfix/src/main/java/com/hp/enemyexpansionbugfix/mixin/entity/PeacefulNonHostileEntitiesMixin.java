package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import net.mcreator.enemyexpansion.entity.DroneEntity;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.LadybugEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 修复和平模式误删缺陷：Drone（友军召唤物）、Flutterfly（友好蝴蝶）与 Ladybug（交易瓢虫）
 * 虽继承自 Monster，但切和平模式时不应被原版 Monster#shouldDespawnInPeaceful 直接清除。
 */
@Mixin({
        DroneEntity.class,
        FlutterflyEntity.class,
        LadybugEntity.class
})
public abstract class PeacefulNonHostileEntitiesMixin extends Monster {

    protected PeacefulNonHostileEntitiesMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        if (EeBugFixConfig.isEntityAndAiFixesEnabled()) {
            return false;
        }
        return super.shouldDespawnInPeaceful();
    }
}
