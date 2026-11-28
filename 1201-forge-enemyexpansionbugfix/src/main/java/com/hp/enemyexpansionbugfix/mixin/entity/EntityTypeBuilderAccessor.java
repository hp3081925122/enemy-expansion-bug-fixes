package com.hp.enemyexpansionbugfix.mixin.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问器：在实体注册期安全读写 EntityType.Builder 的分类、客户端追踪区块数与远距生成标记。
 */
@Mixin(EntityType.Builder.class)
public interface EntityTypeBuilderAccessor {

    @Accessor("category")
    MobCategory ee$getCategory();

    @Mutable
    @Accessor("category")
    void ee$setCategory(MobCategory category);

    @Accessor("clientTrackingRange")
    void ee$setClientTrackingRange(int range);

    @Accessor("canSpawnFarFromPlayer")
    void ee$setCanSpawnFarFromPlayer(boolean canSpawnFarFromPlayer);
}
