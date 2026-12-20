package com.hp.enemyexpansionbugfix.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Enemy Expansion Bug Fixes 双端配置项。
 * 对所有高影响修复、刷怪规则恢复与召唤密度上限提供清晰可调开关。
 */
public final class EeBugFixConfig {

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    private static final ForgeConfigSpec.BooleanValue CORE_FIXES_ENABLED;
    private static final ForgeConfigSpec.BooleanValue SPAWN_RULES_FIXES_ENABLED;
    private static final ForgeConfigSpec.BooleanValue ENFORCE_CAVE_LIGHT_RULES;
    private static final ForgeConfigSpec.BooleanValue ENFORCE_SURFACE_HOSTILE_LIGHT_RULES;
    private static final ForgeConfigSpec.BooleanValue ENTITY_AND_AI_FIXES_ENABLED;
    private static final ForgeConfigSpec.BooleanValue COMBAT_EFFECTS_AND_PROCEDURES_ENABLED;
    private static final ForgeConfigSpec.BooleanValue WIRE_UNOBTAINABLE_ADVANCEMENTS;
    private static final ForgeConfigSpec.IntValue SUMMON_DENSITY_CAP;

    private static final ForgeConfigSpec.BooleanValue CLIENT_RENDER_OPTIMIZATION_ENABLED;
    private static final ForgeConfigSpec.BooleanValue LOCALIZE_HARDCODED_TOOLTIPS;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();

        common.comment("核心运行时、队列、专服安全、进度判空与 Starved 容器网络修复").push("core");
        CORE_FIXES_ENABLED = common
                .comment("启用全局延迟队列加固（MCR-01）、专服 Minecraft 客户端调用移除（MCR-03）、进度判空（MCR-31）、Silverfriends 队伍单次初始化（MCR-34/36）及 Starved 容器网络/距离/能力修复（MCR-05/11/13/56）")
                .define("coreFixesEnabled", true);
        WIRE_UNOBTAINABLE_ADVANCEMENTS = common
                .comment("将孤儿过程 StarvedTakenProcedure 接入 Starved 容器拿取回调，使原本绝版的 enemyexpansion:starved_steal 进度可正常达成")
                .define("wireUnobtainableAdvancements", true);
        common.pop();

        common.comment("刷怪条件与光照/和平模式/密度上限修复（MCR-15）").push("spawning");
        SPAWN_RULES_FIXES_ENABLED = common
                .comment("修复 13 个自然刷新生物的 SpawnPlacements 绕过和平难度、地面方块校验与光照判定导致的亮处/基地内刷怪失控")
                .define("spawnRulesFixesEnabled", true);
        ENFORCE_CAVE_LIGHT_RULES = common
                .comment("对 7 种洞穴敌对怪（Crawler/Faller/Intruder/Silverqueen/Troll/Vampire/Vampflyer）恢复原版 Monster.isDarkEnoughToSpawn 光照检测，防止在插满火把的地下基地刷怪")
                .define("enforceCaveLightRules", true);
        ENFORCE_SURFACE_HOSTILE_LIGHT_RULES = common
                .comment("对 3 种地表敌对怪（Equestrian/Scorpion/Starved）恢复原版 Monster.isDarkEnoughToSpawn 光照检测，防止在烈日/火把亮处异常刷怪（不影响白天活跃的 Flutterfly/Wasp 与繁茂洞穴的 Ladybug）")
                .define("enforceSurfaceHostileLightRules", true);
        SUMMON_DENSITY_CAP = common
                .comment("单次事件/受击/死亡召唤同族生物（Botfly、Silverfish、Meature、GoblinFear、Vampbiter）在周围 24 格内的数量上限，防止刷怪塔与无敌帧召唤失控")
                .defineInRange("summonDensityCap", 8, 1, 64);
        common.pop();

        common.comment("实体、投射物、追踪半径、AI 与死亡/受击顺序修复").push("entities");
        ENTITY_AND_AI_FIXES_ENABLED = common
                .comment("启用实体追踪范围收敛与分类修复（MCR-14）、飞行怪追击 NPE 与盲飞修复（MCR-17）、Meature/Drone AI 修复、25 个 GeoEntity 双倍经验与每 tick refreshDimensions 修复（MCR-20）、19 个实体 hurt 前置修复（MCR-21）、die 守卫（MCR-29）及 3 个投射物与发射物修复（MCR-18）",
                        "追踪范围、实体分类和注册属性需要重启生效，建议客户端与服务端保持一致。",
                        "Restart to apply tracking ranges, entity categories and registered attributes. Use matching settings on both sides.")
                .define("entityAndAiFixesEnabled", true);
        common.pop();

        common.comment("药水效果、战斗交互、过程性能与指令风暴修复").push("combat_and_procedures");
        COMBAT_EFFECTS_AND_PROCEDURES_ENABLED = common
                .comment("启用 6 个药水 removeAttributeModifiers 误触发修复与 ExplosiveLaunch 等级修复（MCR-25）、Despawner 排除玩家、SwiftFlight 扫描重构（MCR-32）、蝎尾反向扣物与 4 处主副手吞物修复（MCR-23）、Faller/Ladybug CAVE_AIR 与风暴修复（MCR-27）、Meature/Direwolf 指令刷屏修复（MCR-34）等全部过程修复")
                .define("combatEffectsAndProceduresEnabled", true);
        common.pop();

        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.comment("客户端渲染缓存、GeckoLib 通道与本地化修复").push("client");
        CLIENT_RENDER_OPTIMIZATION_ENABLED = client
                .comment("启用 4 件 3D 头盔 bakeLayer 缓存与 Modelsilverhat 重复面修复（MCR-37）、EntityAnimationFactory 防吞动画与 25 联 instanceof 消除、25 个 GeoRenderer 改用 entityCutoutNoCull、25 个 GeoModel 路径缓存与 19 处 ENTITY_MODEL_DATA 判空、7 个发光层优化、Vampflyer 死亡倾倒修复与 Starved GUI/隐形渲染器优化（MCR-38/39）")
                .define("clientRenderOptimizationEnabled", true);
        LOCALIZE_HARDCODED_TOOLTIPS = client
                .comment("将 9 处硬编码英文物品 Tooltip 与 Starved 界面标题替换为可本地化翻译键（MCR-43）")
                .define("localizeHardcodedTooltips", true);
        client.pop();

        CLIENT_SPEC = client.build();
    }

    private EeBugFixConfig() {
    }

    public static boolean isCoreFixesEnabled() {
        return !COMMON_SPEC.isLoaded() || CORE_FIXES_ENABLED.get();
    }

    public static boolean isWireUnobtainableAdvancementsEnabled() {
        return !COMMON_SPEC.isLoaded() || WIRE_UNOBTAINABLE_ADVANCEMENTS.get();
    }

    public static boolean isSpawnRulesFixesEnabled() {
        return !COMMON_SPEC.isLoaded() || SPAWN_RULES_FIXES_ENABLED.get();
    }

    public static boolean isEnforceCaveLightRulesEnabled() {
        return !COMMON_SPEC.isLoaded() || ENFORCE_CAVE_LIGHT_RULES.get();
    }

    public static boolean isEnforceSurfaceHostileLightRulesEnabled() {
        return !COMMON_SPEC.isLoaded() || ENFORCE_SURFACE_HOSTILE_LIGHT_RULES.get();
    }

    public static int getSummonDensityCap() {
        return COMMON_SPEC.isLoaded() ? SUMMON_DENSITY_CAP.get() : 8;
    }

    public static boolean isEntityAndAiFixesEnabled() {
        return !COMMON_SPEC.isLoaded() || ENTITY_AND_AI_FIXES_ENABLED.get();
    }

    public static boolean isCombatEffectsAndProceduresEnabled() {
        return !COMMON_SPEC.isLoaded() || COMBAT_EFFECTS_AND_PROCEDURES_ENABLED.get();
    }

    public static boolean isClientRenderOptimizationEnabled() {
        return !CLIENT_SPEC.isLoaded() || CLIENT_RENDER_OPTIMIZATION_ENABLED.get();
    }

    public static boolean isLocalizeHardcodedTooltipsEnabled() {
        return !CLIENT_SPEC.isLoaded() || LOCALIZE_HARDCODED_TOOLTIPS.get();
    }
}
