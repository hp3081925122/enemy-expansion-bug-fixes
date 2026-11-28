package com.hp.enemyexpansionbugfix.mixin.entity;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import net.mcreator.enemyexpansion.procedures.IfBelowY50Procedure;
import net.mcreator.enemyexpansion.procedures.IfCanSeeSkyProcedure;
import net.mcreator.enemyexpansion.procedures.IfCantSeeSkyProcedure;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-15 与 GitHub #5：
 * 在 SpawnPlacements#register 统一修正 Enemy Expansion 全部 13 个绕过原版刷怪规则的生物谓词，
 * 并为 1.5 倍缩放的 Intruder 与 Direwolf 追加真实尺寸的空间碰撞箱净空校验，防止狭窄矿道刷出窒息。
 * 保留所有实体的 Type.ON_GROUND、Heightmap.Types.MOTION_BLOCKING_NO_LEAVES 以及 Wasp 的地牢刷怪笼注册。
 */
@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsFixMixin {

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static <T extends Mob> void ee$wrapEnemyExpansionSpawnPlacements(
            EntityType<T> entityType,
            SpawnPlacements.Type placementType,
            Heightmap.Types heightmapType,
            SpawnPlacements.SpawnPredicate<T> originalPredicate,
            CallbackInfo ci
    ) {
        if (Boolean.TRUE.equals(EeBugFixHelper.REWRITING_SPAWN_PLACEMENT.get()) || entityType == null || originalPredicate == null) {
            return;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entityType);
        if (key == null || !"enemyexpansion".equals(key.getNamespace())) {
            return;
        }

        SpawnPlacements.SpawnPredicate<T> wrapped = ee$createWrappedPredicate(key.getPath(), originalPredicate);
        if (wrapped == null) {
            return;
        }

        ci.cancel();
        EeBugFixHelper.REWRITING_SPAWN_PLACEMENT.set(Boolean.TRUE);
        try {
            SpawnPlacements.register(entityType, placementType, heightmapType, wrapped);
        } finally {
            EeBugFixHelper.REWRITING_SPAWN_PLACEMENT.set(Boolean.FALSE);
        }
    }

    @Unique
    private static <T extends Mob> SpawnPlacements.SpawnPredicate<T> ee$createWrappedPredicate(
            String path,
            SpawnPlacements.SpawnPredicate<T> original
    ) {
        return switch (path) {
            // 7 种洞穴敌对怪：恢复和平难度、光照与地面方块校验
            case "crawler", "faller", "silverqueen", "troll", "vampire", "vampflyer" ->
                    (type, world, reason, pos, random) -> {
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return original.test(type, world, reason, pos, random);
                        }
                        return world.getDifficulty() != Difficulty.PEACEFUL
                                && IfBelowY50Procedure.execute(pos.getY())
                                && (!EeBugFixConfig.isEnforceCaveLightRulesEnabled()
                                || Monster.isDarkEnoughToSpawn(world, pos, random))
                                && Mob.checkMobSpawnRules(type, world, reason, pos, random);
                    };

            // Intruder：除洞穴敌对规则外，额外校验 1.5 倍缩放后的 1.3 x 2.7 空间净空（GitHub #5）
            case "intruder" ->
                    (type, world, reason, pos, random) -> {
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return original.test(type, world, reason, pos, random);
                        }
                        if (world.getDifficulty() == Difficulty.PEACEFUL
                                || !IfBelowY50Procedure.execute(pos.getY())
                                || (EeBugFixConfig.isEnforceCaveLightRulesEnabled()
                                && !Monster.isDarkEnoughToSpawn(world, pos, random))
                                || !Mob.checkMobSpawnRules(type, world, reason, pos, random)) {
                            return false;
                        }
                        AABB scaledBox = new AABB(
                                pos.getX() + 0.5 - 0.65,
                                pos.getY(),
                                pos.getZ() + 0.5 - 0.65,
                                pos.getX() + 0.5 + 0.65,
                                pos.getY() + 2.7,
                                pos.getZ() + 0.5 + 0.65
                        );
                        return world.noCollision(scaledBox);
                    };

            // 3 种地表敌对怪：恢复和平难度、露天光照与地面方块校验
            case "equestrian", "scorpion", "starved" ->
                    (type, world, reason, pos, random) -> {
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return original.test(type, world, reason, pos, random);
                        }
                        return world.getDifficulty() != Difficulty.PEACEFUL
                                && IfCanSeeSkyProcedure.execute(world, pos.getX(), pos.getY(), pos.getZ())
                                && (!EeBugFixConfig.isEnforceSurfaceHostileLightRulesEnabled()
                                || Monster.isDarkEnoughToSpawn(world, pos, random))
                                && Mob.checkMobSpawnRules(type, world, reason, pos, random);
                    };

            // Wasp：保留白天室外活跃设定，恢复和平难度与地面方块校验
            case "wasp" ->
                    (type, world, reason, pos, random) -> {
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return original.test(type, world, reason, pos, random);
                        }
                        return world.getDifficulty() != Difficulty.PEACEFUL
                                && IfCanSeeSkyProcedure.execute(world, pos.getX(), pos.getY(), pos.getZ())
                                && Mob.checkMobSpawnRules(type, world, reason, pos, random);
                    };

            // Flutterfly：保留白天室外友好虫设定，恢复合法表面校验
            case "flutterfly" ->
                    (type, world, reason, pos, random) -> {
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return original.test(type, world, reason, pos, random);
                        }
                        return IfCanSeeSkyProcedure.execute(world, pos.getX(), pos.getY(), pos.getZ())
                                && Mob.checkMobSpawnRules(type, world, reason, pos, random);
                    };

            // Ladybug：保留繁茂洞穴发光浆果环境刷怪，阻止非法方块表面刷怪
            case "ladybug" ->
                    (type, world, reason, pos, random) -> {
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return original.test(type, world, reason, pos, random);
                        }
                        return IfCantSeeSkyProcedure.execute(world, pos.getX(), pos.getY(), pos.getZ())
                                && Mob.checkMobSpawnRules(type, world, reason, pos, random);
                    };

            // Direwolf：在原版暗处怪物规则基础上，额外校验 1.5 倍缩放后的 1.425 x 1.2 空间净空，防卡墙窒息
            case "direwolf" ->
                    (type, world, reason, pos, random) -> {
                        if (!original.test(type, world, reason, pos, random)) {
                            return false;
                        }
                        if (!EeBugFixConfig.isSpawnRulesFixesEnabled()) {
                            return true;
                        }
                        AABB scaledBox = new AABB(
                                pos.getX() + 0.5 - 0.7125,
                                pos.getY(),
                                pos.getZ() + 0.5 - 0.7125,
                                pos.getX() + 0.5 + 0.7125,
                                pos.getY() + 1.2,
                                pos.getZ() + 0.5 + 0.7125
                        );
                        return world.noCollision(scaledBox);
                    };

            default -> null;
        };
    }
}
