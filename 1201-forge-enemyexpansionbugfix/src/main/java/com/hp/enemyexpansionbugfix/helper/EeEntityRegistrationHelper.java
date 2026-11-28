package com.hp.enemyexpansionbugfix.helper;

import net.minecraft.world.entity.MobCategory;

import java.util.HashMap;
import java.util.Map;

/**
 * EnemyexpansionModEntities 注册期静态覆写表。
 * 独立于目标类加载，避免在目标类静态初始化中途调用 register 时读取到未初始化的静态字段。
 */
public final class EeEntityRegistrationHelper {

    private static final Map<String, Integer> TRACKING_RANGE_OVERRIDES = new HashMap<>(64);
    private static final Map<String, MobCategory> CATEGORY_OVERRIDES = new HashMap<>(16);

    static {
        // 4 区块追踪半径（5 个）：全部 3 种投射物与 2 种纯内部机制工具实体
        putTracking(4,
                "healing_eye_projectile",
                "wasp_thorax_projectile",
                "phantom_eye_projectile",
                "goblin_fear",
                "invisicreeper"
        );

        // 10 区块追踪半径（2 个）：高索敌/远距飞行怪物
        putTracking(10,
                "vampflyer",
                "faller"
        );

        // 8 区块追踪半径（23 个）：其余全部常规生物，取代原模组 64 区块（1024 格）超标配置
        putTracking(8,
                "sprinter",
                "slugger",
                "meature",
                "equestrian",
                "goblin",
                "tarantula",
                "scorpion",
                "ladybug",
                "wasp",
                "drone",
                "botfly",
                "flutterfly",
                "huntsman",
                "starved",
                "vampire",
                "vampbiter",
                "troll",
                "trollenraged",
                "silverqueen",
                "silverqueenbodiless",
                "direwolf",
                "crawler",
                "intruder"
        );

        // 分类修正（3 个）：纯内部工具实体与召唤友军改标为 MISC，避免占用 MONSTER 或 10 上限的 CREATURE 动物池
        putCategory(MobCategory.MISC,
                "goblin_fear",
                "invisicreeper",
                "drone"
        );
    }

    private EeEntityRegistrationHelper() {
    }

    private static void putTracking(int chunks, String... ids) {
        for (String id : ids) {
            TRACKING_RANGE_OVERRIDES.put(id, chunks);
        }
    }

    private static void putCategory(MobCategory category, String... ids) {
        for (String id : ids) {
            CATEGORY_OVERRIDES.put(id, category);
        }
    }

    public static Integer getTrackingRangeOverride(String registryName) {
        return TRACKING_RANGE_OVERRIDES.get(registryName);
    }

    public static MobCategory getCategoryOverride(String registryName) {
        return CATEGORY_OVERRIDES.get(registryName);
    }
}
