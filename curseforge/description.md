**Enemy Expansion Bug Fixes** is a non-invasive bug-fix, spawning, and performance addon for **Enemy Expansion**, fixing crashes, broken spawn rules, combat/projectile bugs, and rendering overhead while keeping original gameplay intact.

## What It Fixes
- **Crashes & Stability**: Fixes Vampire effect-removal crashes, dedicated server client-class crashes, delayed-task leaks, missing-advancement NPEs, and team-command spam; secures the Starved container and restores its advancement.
- **Spawning, Tracking & AI**: Restores light, Peaceful, and clearance checks on 13 natural-spawning mobs, caps minion spawns, fixes wild Meature never despawning, fixes flying mob crashes/pathing, and clamps 64-chunk tracking ranges.
- **Combat, Effects & Projectiles**: Fixes double death XP and per-tick hitbox refreshes, moves hurt triggers after damage immunity, fixes explosion immunity against Creepers/TNT, guards potion expiry on renewal/cure, and hardens all 3 projectiles.
- **TPS & Datapacks**: Replaces heavy entity scans and command spam with native APIs, fixes offhand/inventory bugs, restores the Enraged Troll loot table, adds Looting to Scorpion/Wasp drops, and fixes broken biome tags/modifiers.
- **Rendering & Localization**: Optimizes GeckoLib renderers and model/helmet caches (fixing silver-hat Z-fighting), fixes glowing layers and Starved GUI alignment, and adds full `en_us` / `zh_cn` translations.

Configurable in `enemyexpansionbugfix-common.toml` and `enemyexpansionbugfix-client.toml`.  
Source Code: https://github.com/hp3081925122/enemy-expansion-bug-fixes

---

**Enemy Expansion Bug Fixes（敌人拓展漏洞修复）** 是面向 **敌人拓展（Enemy Expansion）** 的非侵入式漏洞修复与性能优化补丁模组，在保留原版玩法的前提下修复崩服、失控刷怪、战斗/投射物缺陷与渲染开销。

## 修复内容
- **崩服与服务端稳定**：根治吸血鬼清药水导致的并发崩服，消除专服崩溃、延迟队列泄漏、进度空指针与建队指令刷屏，加固饥饿者容器并恢复绝版偷窃成就。
- **刷怪规则、追踪与 AI**：为 13 种自然刷新怪物恢复光照、和平与净空校验，限制召唤物密度，修复野生 Meature 永不消失、飞行怪崩溃及 64 区块异常追踪半径。
- **战斗、药水与投射物**：修复双倍经验与每刻刷新碰撞箱，将受击逻辑后置至免疫判定后，修复爆炸免疫被苦力怕/TNT 穿透、药水续期/净化误触发，并加固 3 种投射物防刷物与泄漏。
- **TPS 与数据包修复**：以原生 API 替换高频实体扫描与命令刷屏，修复副手/背包错扣物品，补齐狂暴巨魔战利品表与蝎子/黄蜂抢夺加成，并修复报错的群系标签与修饰器。
- **渲染优化与双语汉化**：优化 GeckoLib 渲染并缓存模型与 3D 头盔（消除银头盔重面闪烁），修复发光层与饥饿者界面错位，并将硬编码提示与标题全面中英双语本地化。

可在 `enemyexpansionbugfix-common.toml` 与 `enemyexpansionbugfix-client.toml` 中独立开关。  
源码仓库：https://github.com/hp3081925122/enemy-expansion-bug-fixes
