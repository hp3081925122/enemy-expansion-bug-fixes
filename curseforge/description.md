**Enemy Expansion Bug Fixes** is a comprehensive bug-fix, stability, spawning, compatibility, and performance patch mod for **Enemy Expansion (`2.3.1`, Minecraft 1.20.1 Forge)**.

Every fix is derived from a 100% class-by-class audit of all **237** Java classes, **86** datapack files, and **249** client assets in Enemy Expansion, combined with community issue verification — preserving vanilla gameplay and visual aesthetics while providing granular toggles in `enemyexpansionbugfix-common.toml` and `enemyexpansionbugfix-client.toml`.

## Key Fixes & Optimizations

### Core Stability, Dedicated Server & Crash Guards
- **Vampire `removeAllEffects()` Crash Fix (Neruina #219)**: Fixes `VampireAttackProcedure` calling `LivingEntity#removeAllEffects()` during effect removal, which triggered `MCR-25` `removeAttributeModifiers` callbacks to re-insert effects and crash servers with `ConcurrentModificationException` in `HashMap$HashIterator.remove`.
- **Dedicated Server Crash Guards**: Removes client-only `Minecraft.getInstance()` references from `CrawlerCollideProcedure`, `TrollHurtProcedure`, and `TrollEnragedHurtProcedure` so physical dedicated servers never crash on `NoClassDefFoundError`.
- **WorkQueue & Startup Thread Safety**: Hardens `EnemyexpansionMod.workQueue` (`tick <= 0` clamp, strict server-thread guard, `O(N)` removal, per-task exception isolation, server-stop cleanup) and adds alive/removed guards across all 17 scheduled callbacks; wraps `StarvedGUISlotMessage` network registration in `FMLCommonSetupEvent#enqueueWork`.
- **Advancements & `Silverfriends` Spam Fix**: Guards all 12 `PlayerAdvancements#getOrStartProgress(null)` NPE sites; removes `SilverfriendsStartProcedure`'s global `EntityJoinLevelEvent` `/team add Silverfriends` console-spam storm and initializes the team once via Java `Scoreboard` API on `ServerStartedEvent`.
- **Starved Container Security**: Fixes `StarvedGUIMenu#stillValid` always returning `true` when unbound and adds distance/dimension/alive checks; secures `StarvedGUISlotMessage` against forged packets, moves `slotChanged` handling back to server authority (restoring the previously unobtainable `starved_steal` advancement), caches `StarvedEntity` capability `LazyOptional` with `invalidateCaps()`, and clears slots after `dropEquipment` to prevent duplication.

### Spawning, Entities, AI & Projectiles
- **Spawning Rules & Mob Cap Recovery**: Restores vanilla light-level, Peaceful difficulty, and block checks across 13 natural-spawning mobs that previously bypassed `Monster.checkMonsterSpawnRules` (stopping bright-base and daytime over-spawning, with separate cave/surface light toggles); adds scaled hitbox clearance checks for `Intruder` and `Direwolf` so they stop suffocating on spawn; caps combat/death minion summon density (`Silverfish`, `Botfly`, `Meature`, `GoblinFear`, `Vampbiter`).
- **Entity Tracking, Categories & AI**: Clamps 29 entities down from 64-chunk (`1,024`-block) tracking ranges to vanilla-aligned ranges; corrects `MobCategory` misclassifications (`goblin_fear`, `invisicreeper`, `drone`); fixes wild `Meature` never despawning and dominating server tick time, plus tamed `Meature` attacking players/owners; fixes 4 flying mobs' attack Goal null-target crashes and underground blind pathing; prevents `Drone` friendly fire and `Tarantula` biting its own rider.
- **GeoEntity Double-XP, Hurt Order & Explosion Immunity**: Fixes all 25 `GeoEntity` subclasses dropping double XP, skipping death smoke particles, and calling `refreshDimensions()` every tick; moves all 20 entities' hurt procedures after immunity checks and `super.hurt()` (fixing `Silverqueen` fire-tick silverfish storms, `Goblin` invulnerability-frame XP farming, and `Starved` arrow-hit slot overwrites); upgrades explosion immunity on `Crawler`, `Faller`, `Intruder`, and `Troll` from `DamageTypes.EXPLOSION` to `DamageTypeTags.IS_EXPLOSION` so `DamageTypes.PLAYER_EXPLOSION` (Creepers, TNT, `Invisicreeper`) is properly blocked and `CREEPSDONTDIEEXPLODING=true` works reliably.
- **Projectiles & Launchers**: Fixes static `PROJECTILE_ITEM` singleton mutation on all 3 `AbstractArrow` projectiles (`WaspThorax`, `HealingEye`, `PhantomEye`), enforces `Pickup.DISALLOWED`, clamps `arrowCount` negative underflow, adds a 400-tick max lifetime, fixes critical-hit friendly fire, and repairs broken `0.0F` destroy speed.

### Combat, MobEffects, Procedures & TPS
- **MobEffect Expiry & Transformation Safety**: Guards all 6 `removeAttributeModifiers`-bound effects (`Bitten`, `Cardiac`, `Despawner`, `ExplosiveLaunch`, `Metamorphosis`, `Overtime`) against premature firing on renewal/milk/totem/death; prevents `Despawner` from targeting players; preserves `ExplosiveLaunch` amplifier; replaces `/summon` transformations with native entity creation preserving current HP, custom names, and persistence (stopping dead `Vampbiter` full-HP respawns and `0 HP` `Troll` ghosts).
- **Procedures & Server TPS**: Replaces per-tick `32x32x32` full-entity stream sorting in `SwiftFlightActiveProcedure` with direct target lookup; replaces Brigadier command spam (`MeatureKills` locale-comma crash & OP broadcast, `DireLeap` `/tp` spam, `SilverheadHat` null-entity broken team join, `ExplosiveLaunch` particle commands) with native Java APIs; fixes `ScorpionTailHitProcedure` consuming items from the victim's inventory, 4 offhand-eating interactions, `Faller`/`Ladybug` `CAVE_AIR` detection & per-tick `removeEffect` storms, `Phantasm` armor per-tick effect sync storms, and 3 loop-condition inline random bounds.

### Datapacks, Client Rendering & Localization
- **Datapack & Loot Repairs**: Restores missing enraged troll loot table (`trollenraged.json`), adds `looting_enchant` to `scorpion.json` and `wasp.json`, fixes broken biome tags (`#forge:is_flutterfly`, `#forge:is_eyestalker`) and startup-erroring `gladius`/`wolfsbane`/`tarantula` biome modifiers, and repairs `silver_exes.mcfunction` syntax.
- **GeckoLib & Client Rendering Optimizations**: Short-circuits `EntityAnimationFactory` 25-branch checks and prevents same-tick animation swallowing; switches 25 opaque `GeoEntityRenderer` subclasses from `entityTranslucent` to `entityCutoutNoCull`; caches `GeoModel` `ResourceLocation` allocations and guards 19 `setCustomAnimations` methods against missing `ENTITY_MODEL_DATA`; optimizes 7 glowing layers (including invisibility checks and poisoned `Troll` texture fixes); restores `Vampflyer` death rotation; caches 4 3D helmet `bakeLayer` calls and eliminates `Modelsilverhat` Z-fighting; fixes `StarvedGUIScreen` `-1px` alignment and per-frame texture allocations.
- **Complete Localization**: Localizes all 9 hardcoded English item tooltips and `Starved` container titles, bundled with a top-priority built-in client override resource pack supplying full symmetric `en_us` and `zh_cn` translations (130 keys).

Source Code: https://github.com/hp3081925122/enemy-expansion-bug-fixes

---

**Enemy Expansion Bug Fixes（敌人拓展漏洞修复）** 是面向 **Enemy Expansion（敌人拓展 `2.3.1`，Minecraft 1.20.1 Forge）** 的专项漏洞修复、刷怪修复、兼容性加固与性能优化补丁模组。

全部修复均基于对原模组全部 **237** 个 Java 类、**86** 份数据包文件与 **249** 份客户端资源的 100% 深度审计及多平台社区问题核实，在完整保留原模组玩法与视觉表现的前提下修复关键缺陷，并可通过 `enemyexpansionbugfix-common.toml` 与 `enemyexpansionbugfix-client.toml` 按模块独立开关。

## 核心修复与优化内容

### 核心稳定性、专用服务端与防崩保护
- **吸血鬼咬击 `removeAllEffects()` 崩服根治（Neruina #219）**：修复 `VampireAttackProcedure` 清除药水时触发多个 `removeAttributeModifiers` 回调反向调用 `addEffect`、直接在 `HashMap$HashIterator.remove` 抛出 `ConcurrentModificationException` 崩服的致命缺陷。
- **物理专服防崩隔离**：移除 `CrawlerCollideProcedure`、`TrollHurtProcedure` 与 `TrollEnragedHurtProcedure` 中裸引的 `Minecraft.getInstance()`，彻底杜绝专用服务端 `NoClassDefFoundError` 崩溃。
- **延迟队列与启动线程安全**：加固 `EnemyexpansionMod.workQueue`（`tick <= 0` 钳位、严格服务端线程门控、`O(N)` 移除、单任务异常隔离、停服自动清理），并为全部 17 处队列回调补齐存活/实时坐标校验；将 `StarvedGUISlotMessage` 网络包注册包裹进 `FMLCommonSetupEvent#enqueueWork`。
- **进度判空与 `Silverfriends` 刷屏清理**：为 12 处 `PlayerAdvancements#getOrStartProgress(null)` 补齐判空防崩；取消 `SilverfriendsStartProcedure` 监听全局 `EntityJoinLevelEvent` 每进一个实体执行 `/team add Silverfriends` 的控制台刷屏风暴，改为开服时通过原版 `Scoreboard` API 一次性建队。
- **饥饿者（Starved）容器安全与防刷物**：修复 `StarvedGUIMenu#stillValid` 无绑定恒返回 `true` 并补齐距离/维度/存活校验；封堵 `StarvedGUISlotMessage` 伪造包、将 `slotChanged` 逻辑迁回服务端权威触发（同时修复原版绝版的 `starved_steal` 成就）、缓存 `StarvedEntity` 能力 `LazyOptional` 并补齐 `invalidateCaps()`，掉落装备后清空槽位防止复制。

### 刷怪规则、实体 AI 与投射物
- **刷怪规则与刷怪池恢复**：为 13 种原本完全绕过 `Monster.checkMonsterSpawnRules` 的自然刷新生物恢复原版光照、和平难度与方块校验（解决明亮基地与白昼狂刷问题，支持洞穴/地表光照独立开关）；为 1.5 倍体型的 `Intruder` 与 `Direwolf` 增加缩放碰撞箱净空检测以消除刷出窒息；为受击/死亡召唤的蠹虫、蝇群等增加可配置密度上限。
- **实体追踪、分类与 AI 修复**：将 29 种实体从 64 区块（`1,024` 格）追踪半径收敛至原版对齐标准；修正 `goblin_fear`、`invisicreeper`、`drone` 生物分类错配；修复野生 `Meature` 永不消失并沦为服务器头号卡顿源、驯服后攻击主人/玩家的问题；修复 4 种飞行怪追击 Goal 空目标崩溃与盲选地下实心块、修复 `Drone` 友军互残与狼蛛边被骑乘边咬骑手。
- **GeoEntity 双倍经验、受击顺序与爆炸免疫**：修复全部 25 个 `GeoEntity` 死亡双倍经验、缺失死亡烟雾及每 tick 无意义调用 `refreshDimensions()`；将全部 20 种实体的受击过程后置至免疫判定与 `super.hurt()` 之后（根治 `Silverqueen` 着火无限刷蠹虫卡服、哥布林无敌帧刷经验、饥饿者被箭射中覆盖槽位）；将 `Crawler`、`Faller`、`Intruder`、`Troll` 的爆炸免疫从仅判 `DamageTypes.EXPLOSION` 升级为 `DamageTypeTags.IS_EXPLOSION`，修复苦力怕/TNT/`Invisicreeper`（`PLAYER_EXPLOSION`）穿透爆炸免疫与 `CREEPSDONTDIEEXPLODING=true` 失效问题。
- **投射物与发射物安全**：双端修复 3 种 `AbstractArrow` 投射物（`WaspThorax`、`HealingEye`、`PhantomEye`）的静态 `PROJECTILE_ITEM` 单例污染，统一补齐 `Pickup.DISALLOWED`、箭矢计数防负下溢、400 tick 最大飞行寿命，修复暴击反打队友与发射物破坏速度 `0.0F` 异常。

### 战斗、药水效果、过程脚本与服务端 TPS
- **药水到期守卫与变形安全**：为 6 个错挂 `removeAttributeModifiers` 的药水效果（`Bitten`、`Cardiac`、`Despawner`、`ExplosiveLaunch`、`Metamorphosis`、`Overtime`）补齐续期/喝牛奶/图腾/死亡防误触守卫；禁止 `Despawner` 清除玩家；修复 `ExplosiveLaunch` 等级恒为 0；改用原生实体生成替代 `/summon` 变形并完整继承血量/命名/持久性（根治死亡刷 0 血巨魔与吸血鬼死后满血诈尸）。
- **过程逻辑与 TPS 优化**：将 `SwiftFlightActiveProcedure` 每 tick `32×32×32` 全实体流排序改为直接读取仇恨目标；以原生 Java API 替代多处 Brigadier 命令滥用（修复 `MeatureKills` 本地化小数点逗号报错与 OP 刷屏、`DireLeap` `/tp` 刷屏、`SilverheadHat` 空实体加队失效及 `ExplosiveLaunch` 粒子指令）；修复蝎尾攻击反向扣受害者背包、4 处交互主副手错位吞副手、`Faller`/`Ladybug` 漏判 `CAVE_AIR` 与每 tick 重复 `removeEffect` 风暴、`Phantasm` 护甲每 tick 刷包风暴及 3 处循环条件内联随机失真。

### 数据包、客户端渲染与本地化
- **数据包与战利品修复**：补齐因文件名拼写错误导致 0 掉落的狂暴巨魔战利品表（`trollenraged.json`），为蝎子与黄蜂战利品表补齐抢夺附魔，修复 `#forge:is_flutterfly`/`#forge:is_eyestalker` 失效群系标签、修复 `gladius`/`wolfsbane`/`tarantula` 启动红字生物群系修饰器，并修正 `silver_exes.mcfunction` 语法报错。
- **GeckoLib 与客户端渲染优化**：优化 `EntityAnimationFactory` 25 联无短路判断与同 tick 吞动画；将 25 个不透明 `GeoEntityRenderer` 由 `entityTranslucent` 切回 `entityCutoutNoCull`；缓存 `GeoModel` 资源路径并为 19 处 `setCustomAnimations` 补齐 `ENTITY_MODEL_DATA` 判空；优化 7 个发光渲染层（含隐身跳过与中毒巨魔贴图修正）；恢复 `Vampflyer` 死亡倒地旋转；缓存 4 件 3D 头盔 `bakeLayer` 并消除银头盔重面 Z-Fighting；修复 `StarvedGUIScreen` `-1px` 错位与每帧路径分配。
- **完整双语本地化**：将全部 9 处硬编码英文物品 Tooltip 与饥饿者界面标题改为标准翻译键，并通过顶层（`Pack.Position.TOP`）内置客户端覆盖资源包补齐 130 键 100% 对等的中英文译文。

源码仓库：https://github.com/hp3081925122/enemy-expansion-bug-fixes
