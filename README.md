# Enemy Expansion Bug Fixes

A comprehensive bug-fix, stability, spawning, compatibility, and performance patch mod for **Enemy Expansion (`2.3.1`, Minecraft 1.20.1 Forge)**.

Based on a 100% class-by-class audit of all **237** top-level Java classes, **86** datapack files, and **249** client assets in Enemy Expansion, this patch ships **123 Mixins** (112 common + 11 client), **9 datapack fixes**, **10 automated GameTests**, and a **top-priority built-in client resource override pack** (130 symmetric `en_us` / `zh_cn` keys), with modular switches in `enemyexpansionbugfix-common.toml` and `enemyexpansionbugfix-client.toml`.

## Highlights
- **Core & Dedicated Server Stability**: Fixes `VampireAttackProcedure#removeAllEffects()` CME server crashes (Neruina #219), removes dedicated-server-crashing `Minecraft.getInstance()` calls from 3 combat procedures, hardens `workQueue` and all 17 scheduled callbacks, wraps `StarvedGUISlotMessage` network registration in `enqueueWork`, guards 12 `PlayerAdvancements` NPE sites, replaces per-entity `/team add Silverfriends` console spam with a single `ServerStartedEvent` `Scoreboard` initialization, and hardens `Starved` container/capability/drop security.
- **Spawning, Entities, AI & Projectiles**: Restores vanilla light/peaceful/block spawn rules across 13 mobs plus scaled hitbox clearance for `Intruder`/`Direwolf`, caps combat/death summon density, clamps 29 entity tracking ranges from 64 chunks, fixes wild `Meature` never despawning & tamed targeting, fixes 4 flying mobs' null-target Goal crashes, fixes all 25 `GeoEntity` double-XP & per-tick `refreshDimensions()`, reorders 20 entities' `hurt()` procedures, upgrades explosion immunity on 4 mobs to `DamageTypeTags.IS_EXPLOSION` (`MCR-60`), and hardens all 3 `AbstractArrow` projectiles.
- **Combat, Effects & Server TPS**: Guards all 6 `removeAttributeModifiers` MobEffects against renewal/milk/death false triggers, preserves HP/names on Troll/Vampire transformations, eliminates `SwiftFlightActiveProcedure` `32³` per-tick stream sorting, replaces Brigadier command spam with native Java APIs, fixes `ScorpionTailHit` wrong-inventory consumption, 4 offhand-eating bugs, and `Faller`/`Ladybug`/`Phantasm` per-tick effect storms.
- **Datapacks, Client Rendering & Localization**: Fixes `trollenraged.json`, `scorpion.json`, `wasp.json`, `#forge:is_flutterfly`, `#forge:is_eyestalker`, `gladius`/`wolfsbane`/`tarantula` biome modifiers, and `silver_exes.mcfunction`; optimizes `EntityAnimationFactory`, switches 25 opaque `GeoEntityRenderer` classes to `entityCutoutNoCull`, caches `GeoModel` paths & 4 3D helmet `bakeLayer` calls, fixes 19 `ENTITY_MODEL_DATA` NPEs, 7 glowing layers, `Vampflyer` death rotation, `Modelsilverhat` Z-fighting, `StarvedGUIScreen` layout, and bundles full `en_us` + `zh_cn` translations.

See [扫描与修复记录.md](扫描与修复记录.md) for the complete technical audit, 4-platform community verification matrix, and `MCR-01` ~ `MCR-60` checklist.

---

# Enemy Expansion Bug Fixes（敌人拓展漏洞修复）

面向 **Enemy Expansion（敌人拓展 `2.3.1`，Minecraft 1.20.1 Forge）** 的专项漏洞修复、刷怪修复、兼容性加固与性能优化补丁模组。

基于对原模组全部 **237** 个顶层 Java 类、**86** 份数据包与 **249** 份客户端资源的 100% 深度审计，共包含 **123 个 Mixin**（通用 112 + 客户端 11）、**9 份数据包修复**、**10 项自动化 GameTest** 与 **顶层内置客户端覆盖资源包**（130 键 100% 对等双语），提供 `enemyexpansionbugfix-common.toml` 与 `enemyexpansionbugfix-client.toml` 模块化开关。

完整扫描基线、四平台社区反馈核实矩阵、双端测试报告与 `MCR-01` ~ `MCR-60` 终审表见 [扫描与修复记录.md](扫描与修复记录.md)。
