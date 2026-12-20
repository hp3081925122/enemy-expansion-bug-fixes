package com.hp.enemyexpansionbugfix.test;

import com.hp.enemyexpansionbugfix.EnemyExpansionBugFixMod;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import com.hp.enemyexpansionbugfix.helper.EeProcedureHelper;
import io.netty.buffer.Unpooled;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.entity.CrawlerEntity;
import net.mcreator.enemyexpansion.entity.DroneEntity;
import net.mcreator.enemyexpansion.entity.FallerEntity;
import net.mcreator.enemyexpansion.entity.FlutterflyEntity;
import net.mcreator.enemyexpansion.entity.HealingEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.HouseflyEntity;
import net.mcreator.enemyexpansion.entity.IntruderEntity;
import net.mcreator.enemyexpansion.entity.MeatureEntity;
import net.mcreator.enemyexpansion.entity.PhantomEyeProjectileEntity;
import net.mcreator.enemyexpansion.entity.StarvedEntity;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.entity.VampflyerEntity;
import net.mcreator.enemyexpansion.entity.VampireEntity;
import net.mcreator.enemyexpansion.entity.WaspEntity;
import net.mcreator.enemyexpansion.entity.WaspThoraxProjectileEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.init.EnemyexpansionModMobEffects;
import net.mcreator.enemyexpansion.procedures.BittenConversionProcedure;
import net.mcreator.enemyexpansion.procedures.BottledFlutterflyReleasedProcedure;
import net.mcreator.enemyexpansion.procedures.BottledFlutterflySmashedProcedure;
import net.mcreator.enemyexpansion.procedures.CrawlerCollideProcedure;
import net.mcreator.enemyexpansion.procedures.MetamorphicTransformProcedure;
import net.mcreator.enemyexpansion.procedures.FallerTickProcedure;
import net.mcreator.enemyexpansion.procedures.SwiftFlightActiveProcedure;
import net.mcreator.enemyexpansion.world.inventory.StarvedGUIMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.RegistryObject;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Enemy Expansion Bug Fixes（1.20.1 Forge）服务端自动化 GameTest 回归验收套件。
 * 全面覆盖 Mixin 字节码审计、延迟队列加固、队伍单次初始化、药水效果到期与并发安全、
 * 刷怪光照/和平/净高判定、追踪半径与 AI 修复、投射物单例防污染、爆炸免疫、核心过程与容器安全。
 */
@GameTestHolder(EnemyExpansionBugFixMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnemyExpansionBugFixGameTests {

    private EnemyExpansionBugFixGameTests() {
    }

    /**
     * 1. 全量 Mixin 字节码强制审计，校验全部织入目标、签名与映射零异常。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void mixinEnvironmentAudit(GameTestHelper helper) {
        MixinEnvironment.getCurrentEnvironment().audit();
        helper.succeed();
    }

    /**
     * 2. 校验全局延迟任务队列在 tick<=0 时正常执行，且单任务抛出异常不会打崩后续任务（MCR-01）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void workQueueHardening(GameTestHelper helper) {
        AtomicBoolean negativeTickExecuted = new AtomicBoolean(false);
        AtomicBoolean zeroTickExecuted = new AtomicBoolean(false);
        AtomicBoolean postErrorExecuted = new AtomicBoolean(false);

        EnemyexpansionMod.queueServerWork(-1, () -> negativeTickExecuted.set(true));
        EnemyexpansionMod.queueServerWork(0, () -> {
            throw new RuntimeException("GameTest 预期异常：验证 workQueue 单任务异常隔离");
        });
        EnemyexpansionMod.queueServerWork(0, () -> zeroTickExecuted.set(true));
        EnemyexpansionMod.queueServerWork(2, () -> postErrorExecuted.set(true));

        helper.runAfterDelay(6, () -> {
            helper.assertTrue(negativeTickExecuted.get(), "workQueue 传入 tick=-1 的任务未能执行（疑似负数泄漏）");
            helper.assertTrue(zeroTickExecuted.get(), "workQueue 传入 tick=0 的任务未能执行（疑似永久泄漏）");
            helper.assertTrue(postErrorExecuted.get(), "workQueue 前置任务抛异常后阻断了后续任务执行");
            helper.succeed();
        });
    }

    /**
     * 3. 校验 Silverfriends 队伍在开服时已初始化，生成普通实体不报错且不重复建队（MCR-34 / MCR-36）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void silverfriendsTeamInitializedOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var scoreboard = level.getScoreboard();
        var teamBefore = scoreboard.getPlayerTeam("Silverfriends");
        helper.assertTrue(teamBefore != null, "开服后未自动初始化 Silverfriends 队伍");

        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));
        Zombie zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(zombie != null, "无法创建测试用僵尸实体");
        try {
            zombie.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(zombie);
            var teamAfter = scoreboard.getPlayerTeam("Silverfriends");
            helper.assertTrue(teamAfter == teamBefore, "实体加入世界后 Silverfriends 队伍实例发生异常变更");

            Player wearer = helper.makeMockSurvivalPlayer();
            var fish = EntityType.SILVERFISH.create(level);
            helper.assertTrue(fish != null, "无法创建蠹虫");
            var original = scoreboard.addPlayerTeam("ee_test_" + zombie.getId());
            try {
                scoreboard.addPlayerToTeam(wearer.getScoreboardName(), original);
                wearer.moveTo(zombie.getX(), zombie.getY(), zombie.getZ() + 1);
                fish.moveTo(zombie.getX() + 1, zombie.getY(), zombie.getZ());
                level.addFreshEntity(fish);
                fish.setTarget(wearer);
                wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EnemyexpansionModItems.SILVERHEAD_HELMET.get()));
                float health = wearer.getHealth();
                wearer.hurt(level.damageSources().mobAttack(fish), 2.0F);
                helper.assertTrue(wearer.getHealth() == health && fish.getTarget() == null, "戴帽后旧仇恨仍生效");
                fish.setTarget(wearer);
                helper.assertTrue(fish.getTarget() == null, "蠹虫仍主动锁定佩戴者");
                zombie.hurt(level.damageSources().playerAttack(wearer), 2.0F);
                helper.assertTrue(fish.getTarget() == zombie, "蠹虫未协助佩戴者攻击");
                helper.assertTrue(scoreboard.getPlayersTeam(wearer.getScoreboardName()) == original
                        && scoreboard.getPlayersTeam(fish.getScoreboardName()) == null, "头盔覆盖了原有队伍");
                wearer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                fish.setTarget(wearer);
                helper.assertTrue(fish.getTarget() == wearer, "脱帽后蠹虫仍无法选敌");
            } finally {
                fish.discard();
                scoreboard.removePlayerTeam(original);
            }
        } finally {
            zombie.discard();
        }
        helper.succeed();
    }

    /**
     * 4. 校验 6 个药水效果非自然到期清除不会误触发即死/删实体/转化变身及并发修改异常（MCR-25 / Neruina #219），
     * 并验证 Overtime 自然到期首次正确给予迅捷 I（amplifier == 0）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void mobEffectsExpiryGuardAndVampireCmeFix(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));

        // 4.1 校验玩家持有 Despawner/Cardiac 等效果并主动清除时绝不会被删除或秒杀
        ServerPlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        fakePlayer.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.DESPAWNER.get(), 40, 0));
        fakePlayer.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.CARDIAC.get(), 40, 0));
        fakePlayer.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.EXPLOSIVE_LAUNCH.get(), 40, 1));
        fakePlayer.removeAllEffects();
        helper.assertTrue(!fakePlayer.isRemoved() && fakePlayer.isAlive(),
                "玩家清除 Despawner/Cardiac 等效果后被异常删除或致死");

        // 4.2 校验可转化生物与吸血鬼同时持有 6 种效果时调用 removeAllEffects 不抛 CME 且不误触发
        Husk husk = EntityType.HUSK.create(level);
        VampireEntity vampire = EnemyexpansionModEntities.VAMPIRE.get().create(level);
        helper.assertTrue(husk != null && vampire != null, "无法创建药水回归测试实体");

        try {
            husk.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            vampire.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(husk);
            level.addFreshEntity(vampire);

            for (LivingEntity target : List.of(husk, vampire)) {
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.DESPAWNER.get(), 60, 0));
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.CARDIAC.get(), 60, 0));
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.BITTEN.get(), 60, 0));
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.METAMORPHOSIS.get(), 60, 0));
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.EXPLOSIVE_LAUNCH.get(), 60, 1));
                target.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.OVERTIME.get(), 60, 0));
                // 模拟喝牛奶或提前净化，验证不会触发并发修改异常或误引爆/误删除/误变身
                target.removeAllEffects();
                helper.assertTrue(target.isAlive() && !target.isRemoved(),
                        "提前清除药水效果误触发了即死、删除或转化：" + target.getType());
                helper.assertTrue(!target.hasEffect(MobEffects.MOVEMENT_SPEED),
                        "提前清除 Overtime 不应误发放迅捷效果：" + target.getType());
            }
        } finally {
            husk.discard();
            vampire.discard();
        }

        // 4.3 校验 Overtime 自然到期首次仅给予迅捷 I（amplifier == 0）
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        Husk overtimeTarget = EntityType.HUSK.create(level);
        helper.assertTrue(overtimeTarget != null, "无法创建 Overtime 自然到期测试实体");
        overtimeTarget.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        overtimeTarget.setNoAi(true);
        level.addFreshEntity(overtimeTarget);
        overtimeTarget.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.OVERTIME.get(), 2, 0));
        for (var effect : List.of(MobEffects.GLOWING, MobEffects.FIRE_RESISTANCE, MobEffects.NIGHT_VISION)) {
            overtimeTarget.addEffect(new MobEffectInstance(effect, 80));
        }

        helper.runAfterDelay(6, () -> {
            try {
                MobEffectInstance speed = overtimeTarget.getEffect(MobEffects.MOVEMENT_SPEED);
                helper.assertTrue(speed != null, "Overtime 自然到期后未给予迅捷效果");
                for (var effect : List.of(MobEffects.GLOWING, MobEffects.FIRE_RESISTANCE, MobEffects.NIGHT_VISION)) {
                    MobEffectInstance other = overtimeTarget.getEffect(effect);
                    helper.assertTrue(other != null && other.getDuration() == 80 - overtimeTarget.tickCount,
                            "自然到期中断了其他药水效果的计时");
                }
                helper.assertTrue(speed.getAmplifier() == 0,
                        "Overtime 首次自然到期应给予迅捷 I（amplifier=0），实际为 " + speed.getAmplifier());
            } finally {
                overtimeTarget.discard();
            }
            helper.succeed();
        });
    }

    /**
     * 5. 校验 7 种洞穴怪与 3 种地表敌对怪在高光及和平模式下均拒绝刷新，
     * 且 Intruder 拒绝在 2 格高狭小空间刷新（MCR-15 / GitHub #5）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void spawnPlacementsLightPeacefulAndIntruderClearance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();

        // 构造高亮刷怪点（底部圆石 + 贴身火把保证高块光）
        BlockPos lightFloor = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos lightSpawnPos = helper.absolutePos(new BlockPos(0, 2, 0));
        BlockPos torchPos = helper.absolutePos(new BlockPos(1, 2, 0));
        level.setBlockAndUpdate(lightFloor, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(lightFloor.east(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(lightSpawnPos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(lightSpawnPos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(torchPos, Blocks.TORCH.defaultBlockState());

        // 构造密闭全暗 2 格净高空间测试 Intruder 净空判定（地板 y=1，内部空气 y=2,3，顶盖 y=4，四壁封死确保零光照）
        BlockPos narrowCenter = helper.absolutePos(new BlockPos(4, 1, 0));
        BlockPos narrowSpawnPos = narrowCenter.above();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    BlockPos p = narrowCenter.offset(dx, dy, dz);
                    boolean isInterior = (dx == 0 && dz == 0 && (dy == 1 || dy == 2));
                    level.setBlockAndUpdate(p, isInterior ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }

        List<RegistryObject<? extends EntityType<? extends Mob>>> hostile10 = List.of(
                EnemyexpansionModEntities.CRAWLER,
                EnemyexpansionModEntities.FALLER,
                EnemyexpansionModEntities.INTRUDER,
                EnemyexpansionModEntities.SILVERQUEEN,
                EnemyexpansionModEntities.TROLL,
                EnemyexpansionModEntities.VAMPIRE,
                EnemyexpansionModEntities.VAMPFLYER,
                EnemyexpansionModEntities.EQUESTRIAN,
                EnemyexpansionModEntities.SCORPION,
                EnemyexpansionModEntities.STARVED
        );

        helper.runAfterDelay(3, () -> {
            Difficulty originalDifficulty = server.getWorldData().getDifficulty();
            try {
                // 在普通难度下校验高光位置全部拒绝刷新，以及 Intruder 在 2 格高空间拒绝刷新
                server.setDifficulty(Difficulty.NORMAL, true);
                for (RegistryObject<? extends EntityType<? extends Mob>> entry : hostile10) {
                    boolean canSpawnInLight = SpawnPlacements.checkSpawnRules(
                            entry.get(), level, MobSpawnType.NATURAL, lightSpawnPos, level.random
                    );
                    helper.assertTrue(!canSpawnInLight,
                            "敌对生物在火把高亮处未拒绝自然刷新：" + entry.getId());
                }

                boolean intruderInNarrow = SpawnPlacements.checkSpawnRules(
                        EnemyexpansionModEntities.INTRUDER.get(), level, MobSpawnType.NATURAL, narrowSpawnPos, level.random
                );
                helper.assertTrue(!intruderInNarrow,
                        "Intruder（高 2.7 格）在仅 2 格净高的狭小空间内未能拒绝刷新");

                // 在和平难度下校验全部 10 种敌对怪均拒绝刷新
                server.setDifficulty(Difficulty.PEACEFUL, true);
                for (RegistryObject<? extends EntityType<? extends Mob>> entry : hostile10) {
                    boolean canSpawnInPeaceful = SpawnPlacements.checkSpawnRules(
                            entry.get(), level, MobSpawnType.NATURAL, lightSpawnPos, level.random
                    );
                    helper.assertTrue(!canSpawnInPeaceful,
                            "敌对生物在和平模式下未拒绝自然刷新：" + entry.getId());
                }
            } finally {
                server.setDifficulty(originalDifficulty, true);
            }
            helper.succeed();
        });
    }

    /**
     * 6. 校验全部 30 个实体追踪范围收敛（<=10 区块）、关键分类、Meature 野生脱载与不锁敌主人、
     * Drone 不锁敌友方 Drone，以及 4 个飞行怪在 target==null 时安全 tick 零 NPE（MCR-14 / MCR-17）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void entityTrackingCategoriesAndAiFixes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));

        // 6.1 校验 30 个注册实体的追踪范围与分类
        int total = 0;
        List<String> oversized = new ArrayList<>();
        for (RegistryObject<EntityType<?>> entry : EnemyexpansionModEntities.REGISTRY.getEntries()) {
            total++;
            int range = entry.get().clientTrackingRange();
            if (range > 10) {
                oversized.add(entry.getId() + "=" + range);
            }
        }
        helper.assertTrue(total == 30, "期望注册实体数为 30，实际为 " + total);
        helper.assertTrue(oversized.isEmpty(), "仍有实体追踪半径超过 10 区块：" + oversized);

        helper.assertTrue(EnemyexpansionModEntities.GOBLIN_FEAR.get().getCategory() == MobCategory.MISC,
                "goblin_fear 应为 MobCategory.MISC，实际为 " + EnemyexpansionModEntities.GOBLIN_FEAR.get().getCategory());
        helper.assertTrue(EnemyexpansionModEntities.INVISICREEPER.get().getCategory() == MobCategory.MISC,
                "invisicreeper 应为 MobCategory.MISC，实际为 " + EnemyexpansionModEntities.INVISICREEPER.get().getCategory());
        helper.assertTrue(EnemyexpansionModEntities.DRONE.get().getCategory() == MobCategory.MISC,
                "drone 应为 MobCategory.MISC，实际为 " + EnemyexpansionModEntities.DRONE.get().getCategory());

        // 6.2 校验 Meature 野生可脱载且驯服后绝不锁敌主人
        MeatureEntity meature = EnemyexpansionModEntities.MEATURE.get().create(level);
        helper.assertTrue(meature != null, "无法创建 MeatureEntity");
        Player mockOwner = helper.makeMockSurvivalPlayer();
        try {
            meature.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            mockOwner.moveTo(pos.getX() + 1.0, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(meature);
            helper.assertTrue(meature.removeWhenFarAway(200.0), "野生 Meature 的 removeWhenFarAway 应返回 true");

            meature.tame(mockOwner);
            meature.setTarget(null);
            for (int i = 0; i < 6; i++) {
                meature.targetSelector.tick();
            }
            helper.assertTrue(meature.getTarget() != mockOwner, "驯服后的 Meature 仍错误锁定主人作为攻击目标");
        } finally {
            meature.discard();
        }

        // 6.3 校验 Drone 不会锁敌友方 Drone
        DroneEntity droneA = EnemyexpansionModEntities.DRONE.get().create(level);
        DroneEntity droneB = EnemyexpansionModEntities.DRONE.get().create(level);
        helper.assertTrue(droneA != null && droneB != null, "无法创建 DroneEntity");
        try {
            droneA.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            droneB.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(droneA);
            level.addFreshEntity(droneB);
            for (int i = 0; i < 6; i++) {
                droneA.targetSelector.tick();
            }
            helper.assertTrue(droneA.getTarget() != droneB, "友方 Drone 错误锁定了另一只 Drone 为敌对目标");
        } finally {
            droneA.discard();
            droneB.discard();
        }

        // 6.4 校验 4 个飞行怪在 getTarget()==null 时连续运行奇偶 tick 不抛 NPE
        FlutterflyEntity flutterfly = EnemyexpansionModEntities.FLUTTERFLY.get().create(level);
        HouseflyEntity housefly = EnemyexpansionModEntities.BOTFLY.get().create(level);
        VampflyerEntity vampflyer = EnemyexpansionModEntities.VAMPFLYER.get().create(level);
        WaspEntity wasp = EnemyexpansionModEntities.WASP.get().create(level);
        List<Mob> flyers = List.of(flutterfly, housefly, vampflyer, wasp);
        Husk dummyTarget = EntityType.HUSK.create(level);
        helper.assertTrue(dummyTarget != null, "无法创建飞行目标桩实体");
        try {
            dummyTarget.moveTo(pos.getX() + 2.0, pos.getY() + 1.0, pos.getZ() + 0.5);
            level.addFreshEntity(dummyTarget);
            for (Mob flyer : flyers) {
                helper.assertTrue(flyer != null, "飞行测试实体创建失败");
                flyer.moveTo(pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5);
                level.addFreshEntity(flyer);
                flyer.setTarget(dummyTarget);
                flyer.tick();
                // 清空目标后连续执行多轮奇偶 tick，复现原版 GoalSelector 奇数 tick 跳过 canContinueToUse 的场景
                flyer.setTarget(null);
                for (int t = 0; t < 6; t++) {
                    flyer.tick();
                }
            }
        } finally {
            dummyTarget.discard();
            for (Mob flyer : flyers) {
                if (flyer != null) {
                    flyer.discard();
                }
            }
        }
        helper.succeed();
    }

    /**
     * 7. 校验 3 个投射物发射物品挖掘速度为 1.0F、弹射物 getPickupItem 返回独立副本、
     * Pickup.DISALLOWED、HealingEye 不设暴击，且 arrowCount 不会下溢为负（MCR-18）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void projectilesAndLaunchersMcr18(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));
        BlockState dirt = Blocks.DIRT.defaultBlockState();

        // 7.1 校验 3 个发射物品挖掘速度恢复为 1.0F
        List<Item> launchers = List.of(
                EnemyexpansionModItems.HEALING_EYE.get(),
                EnemyexpansionModItems.PHANTOM_EYE.get(),
                EnemyexpansionModItems.WASP_THORAX.get()
        );
        for (Item item : launchers) {
            float speed = item.getDestroySpeed(new ItemStack(item), dirt);
            helper.assertTrue(speed == 1.0F,
                    "投射物物品 getDestroySpeed 应为 1.0F，实际为 " + speed + " (" + item + ")");
        }

        // 7.2 校验 3 个投射物实体副本隔离、禁止拾取、暴击修正与箭数非负保护
        Husk shooter = EntityType.HUSK.create(level);
        Husk victim = EntityType.HUSK.create(level);
        helper.assertTrue(shooter != null && victim != null, "无法创建投射物测试实体");
        List<AbstractArrow> arrows = new ArrayList<>();
        try {
            shooter.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            victim.moveTo(pos.getX() + 2.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(shooter);
            level.addFreshEntity(victim);

            HealingEyeProjectileEntity healing = HealingEyeProjectileEntity.shoot(level, shooter, level.random);
            PhantomEyeProjectileEntity phantom = PhantomEyeProjectileEntity.shoot(level, shooter, level.random);
            WaspThoraxProjectileEntity thorax = WaspThoraxProjectileEntity.shoot(level, shooter, level.random);
            arrows.add(healing);
            arrows.add(phantom);
            arrows.add(thorax);

            helper.assertTrue(!healing.isCritArrow(), "HealingEyeProjectileEntity 不应启用暴击标记以免反伤目标");

            Method getPickup = resolveGetPickupItemMethod();
            Method doPostHurt = resolveDoPostHurtEffectsMethod();

            for (AbstractArrow arrow : arrows) {
                helper.assertTrue(arrow.pickup == AbstractArrow.Pickup.DISALLOWED,
                        "投射物应设置为 Pickup.DISALLOWED，实际为 " + arrow.pickup + " (" + arrow.getClass().getSimpleName() + ")");

                ItemStack p1 = (ItemStack) getPickup.invoke(arrow);
                ItemStack p2 = (ItemStack) getPickup.invoke(arrow);
                helper.assertTrue(p1 != p2,
                        "getPickupItem() 未返回独立副本：" + arrow.getClass().getSimpleName());
                p1.setCount(0);

                victim.setArrowCount(0);
                doPostHurt.invoke(arrow, victim);
                helper.assertTrue(victim.getArrowCount() >= 0,
                        "doPostHurtEffects 导致目标 arrowCount 下溢为负数：" + victim.getArrowCount());
            }

            helper.assertTrue(!HealingEyeProjectileEntity.PROJECTILE_ITEM.isEmpty(), "HealingEye PROJECTILE_ITEM 静态单例被污染");
            helper.assertTrue(!PhantomEyeProjectileEntity.PROJECTILE_ITEM.isEmpty(), "PhantomEye PROJECTILE_ITEM 静态单例被污染");
            helper.assertTrue(!WaspThoraxProjectileEntity.PROJECTILE_ITEM.isEmpty(), "WaspThorax PROJECTILE_ITEM 静态单例被污染");
        } catch (ReflectiveOperationException e) {
            helper.fail("反射校验投射物保护方法失败：" + e.getMessage());
            return;
        } finally {
            shooter.discard();
            victim.discard();
            for (AbstractArrow arrow : arrows) {
                if (arrow != null && !arrow.isRemoved()) {
                    arrow.discard();
                }
            }
        }
        helper.succeed();
    }

    /**
     * 8. 校验 Crawler/Faller/Intruder/Troll 免疫 PLAYER_EXPLOSION（MCR-60），
     * Starved 被免疫箭矢命中不覆写槽位 0 战利品为沙子（MCR-21），
     * 且 GeoEntity 死亡后不触发双倍经验掉落（MCR-20）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void geoEntityNoDoubleXpAndExplosionImmunity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));
        Player attacker = helper.makeMockSurvivalPlayer();

        // 8.1 校验 4 个爆炸免疫实体免疫 PLAYER_EXPLOSION
        DamageSource playerExplosion = level.damageSources().explosion(attacker, attacker);
        CrawlerEntity crawler = EnemyexpansionModEntities.CRAWLER.get().create(level);
        FallerEntity faller = EnemyexpansionModEntities.FALLER.get().create(level);
        IntruderEntity intruder = EnemyexpansionModEntities.INTRUDER.get().create(level);
        TrollEntity troll = EnemyexpansionModEntities.TROLL.get().create(level);
        List<LivingEntity> explosionImmune = List.of(crawler, faller, intruder, troll);
        try {
            for (LivingEntity mob : explosionImmune) {
                helper.assertTrue(mob != null, "爆炸免疫测试实体创建失败");
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                level.addFreshEntity(mob);
                float hpBefore = mob.getHealth();
                boolean hurt = mob.hurt(playerExplosion, 10.0F);
                helper.assertTrue(!hurt && mob.getHealth() == hpBefore,
                        "实体未免疫 PLAYER_EXPLOSION 伤害：" + mob.getType());
            }
        } finally {
            for (LivingEntity mob : explosionImmune) {
                if (mob != null) {
                    mob.discard();
                }
            }
        }

        // 8.2 校验 Starved 被免疫箭矢命中不会把槽位 0 战利品覆盖为沙子
        StarvedEntity starved = EnemyexpansionModEntities.STARVED.get().create(level);
        Arrow arrow = EntityType.ARROW.create(level);
        helper.assertTrue(starved != null && arrow != null, "无法创建 Starved 或测试箭矢");
        try {
            starved.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(starved);
            starved.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handler -> {
                if (handler instanceof IItemHandlerModifiable mod && mod.getSlots() > 0) {
                    mod.setStackInSlot(0, new ItemStack(Items.DIAMOND));
                }
            });
            boolean hurtByArrow = starved.hurt(level.damageSources().arrow(arrow, attacker), 6.0F);
            helper.assertTrue(!hurtByArrow, "Starved 应当免疫箭矢伤害");
            ItemStack slot0 = starved.getCapability(ForgeCapabilities.ITEM_HANDLER, null)
                    .map(h -> h.getStackInSlot(0))
                    .orElse(ItemStack.EMPTY);
            helper.assertTrue(slot0.is(Items.DIAMOND),
                    "Starved 被免疫箭矢命中后槽位 0 战利品被篡改，实际为 " + slot0);
        } finally {
            starved.discard();
            arrow.discard();
        }

        // 8.3 校验 GeoEntity（Crawler，基础经验 5）走完 20 tick 死亡流程后不会掉落双倍经验
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        AABB xpArea = new AABB(pos).inflate(6.0);
        level.getEntitiesOfClass(ExperienceOrb.class, xpArea).forEach(Entity::discard);

        CrawlerEntity xpCrawler = EnemyexpansionModEntities.CRAWLER.get().create(level);
        helper.assertTrue(xpCrawler != null, "无法创建经验验证用 CrawlerEntity");
        xpCrawler.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(xpCrawler);
        xpCrawler.hurt(level.damageSources().playerAttack(attacker), 1000.0F);

        helper.runAfterDelay(25, () -> {
            int totalXp = 0;
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, xpArea)) {
                totalXp += orb.getValue();
                orb.discard();
            }
            if (!xpCrawler.isRemoved()) {
                xpCrawler.discard();
            }
            helper.assertTrue(totalXp <= 5,
                    "Crawler 死亡后掉落了异常双倍经验，期望 <= 5，实际总经验=" + totalXp);
            helper.succeed();
        });
    }

    /**
     * 9. 校验专服安全的 CrawlerCollideProcedure、FallerTickProcedure 对 CAVE_AIR 的兼容、
     * SwiftFlightActiveProcedure 无异常运行、trollenraged 战利品表加载非空，
     * 以及 #forge:is_flutterfly 与 #forge:is_eyestalker 群系标签有效加载非空（MCR-03 / MCR-32 / MCR-40 / MCR-41）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void proceduresDedicatedServerAndCaveAirAndCombat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));

        // 9.1 CrawlerCollideProcedure 在服务端安全触发且不触碰客户端类
        CrawlerEntity crawler = EnemyexpansionModEntities.CRAWLER.get().create(level);
        Player survivalPlayer = helper.makeMockSurvivalPlayer();
        helper.assertTrue(crawler != null, "无法创建 CrawlerEntity");
        try {
            crawler.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(crawler);
            CrawlerCollideProcedure.execute(crawler, survivalPlayer);
            helper.assertTrue(crawler.hasEffect(EnemyexpansionModMobEffects.EXPLOSIVE_LAUNCH.get()),
                    "CrawlerCollideProcedure 在服务端未能正常给 Crawler 施加 EXPLOSIVE_LAUNCH 效果");
        } finally {
            crawler.discard();
        }

        // 9.2 FallerTickProcedure 在 CAVE_AIR 上方不误删 SLOW_FALLING
        BlockPos caveAirPos = helper.absolutePos(new BlockPos(0, 1, 0));
        level.setBlockAndUpdate(caveAirPos, Blocks.CAVE_AIR.defaultBlockState());
        FallerEntity faller = EnemyexpansionModEntities.FALLER.get().create(level);
        helper.assertTrue(faller != null, "无法创建 FallerEntity");
        try {
            faller.moveTo(caveAirPos.getX() + 0.5, caveAirPos.getY() + 1.0, caveAirPos.getZ() + 0.5);
            level.addFreshEntity(faller);
            faller.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
            FallerTickProcedure.execute(level, faller.getX(), faller.getY(), faller.getZ(), faller);
            helper.assertTrue(faller.hasEffect(MobEffects.SLOW_FALLING),
                    "FallerTickProcedure 在 CAVE_AIR 上方误清除了缓降效果");
        } finally {
            faller.discard();
        }

        // 9.3 SwiftFlightActiveProcedure 在附近存在多实体时安全执行
        Husk holder = EntityType.HUSK.create(level);
        Husk bystander = EntityType.HUSK.create(level);
        helper.assertTrue(holder != null && bystander != null, "无法创建 SwiftFlight 测试实体");
        try {
            holder.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            bystander.moveTo(pos.getX() + 4.5, pos.getY() + 5.0, pos.getZ() + 0.5);
            level.addFreshEntity(holder);
            level.addFreshEntity(bystander);
            holder.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.SWIFT_FLIGHT.get(), 60, 0));
            SwiftFlightActiveProcedure.execute(level, holder.getX(), holder.getY(), holder.getZ(), holder);
        } finally {
            holder.discard();
            bystander.discard();
        }

        // 9.4 trollenraged 战利品表已正确加载且非空
        LootTable trollEnragedTable = server.getLootData().getLootTable(
                new ResourceLocation("enemyexpansion", "entities/trollenraged")
        );
        helper.assertTrue(trollEnragedTable != LootTable.EMPTY,
                "enemyexpansion:entities/trollenraged 战利品表加载为空");

        // 9.5 #forge:is_flutterfly 与 #forge:is_eyestalker 群系标签有效加载且非空
        var biomeRegistry = level.registryAccess().registryOrThrow(Registries.BIOME);
        TagKey<Biome> flutterflyTag = TagKey.create(Registries.BIOME, new ResourceLocation("forge", "is_flutterfly"));
        TagKey<Biome> eyestalkerTag = TagKey.create(Registries.BIOME, new ResourceLocation("forge", "is_eyestalker"));
        Optional<HolderSet.Named<Biome>> flutterflySet = biomeRegistry.getTag(flutterflyTag);
        Optional<HolderSet.Named<Biome>> eyestalkerSet = biomeRegistry.getTag(eyestalkerTag);
        helper.assertTrue(flutterflySet.isPresent() && flutterflySet.get().size() > 0,
                "群系标签 #forge:is_flutterfly 未加载或为空（飘飘蝶刷怪仍失效）");
        helper.assertTrue(eyestalkerSet.isPresent() && eyestalkerSet.get().size() > 0,
                "群系标签 #forge:is_eyestalker 未加载或为空");

        helper.succeed();
    }

    /**
     * 10. 校验 StarvedEntity 能力缓存一致性、死亡掉落后清空槽位，
     * 以及 StarvedGUIMenu#stillValid 在未绑定或超距时均返回 false（MCR-11 / MCR-13）。
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void starvedContainerSecurityAndCapCache(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));

        StarvedEntity starved = EnemyexpansionModEntities.STARVED.get().create(level);
        helper.assertTrue(starved != null, "无法创建 StarvedEntity");
        Player player = helper.makeMockSurvivalPlayer();
        try {
            starved.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            player.moveTo(pos.getX() + 1.0, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(starved);

            // 10.1 校验能力缓存返回同一 LazyOptional 实例
            LazyOptional<IItemHandler> cap1 = starved.getCapability(ForgeCapabilities.ITEM_HANDLER, null);
            LazyOptional<IItemHandler> cap2 = starved.getCapability(ForgeCapabilities.ITEM_HANDLER, null);
            helper.assertTrue(cap1.isPresent() && cap1 == cap2,
                    "StarvedEntity#getCapability 未缓存 LazyOptional 实例");

            // 10.2 校验未绑定状态的 StarvedGUIMenu#stillValid 返回 false
            StarvedGUIMenu unboundMenu = new StarvedGUIMenu(1, player.getInventory(), null);
            helper.assertTrue(!unboundMenu.stillValid(player),
                    "未绑定实体的 StarvedGUIMenu#stillValid 应返回 false");

            // 合并时专门构造一个拒绝传入栈、允许旧栈的槽位。
            var restricted = new StarvedGUIMenu(3, player.getInventory(), null) {
                boolean merge(ItemStack incoming) {
                    return moveItemStackTo(incoming, 0, 1, false);
                }
            };
            ItemStack existing = new ItemStack(Items.EMERALD, 3);
            restricted.slots.set(0, new Slot(player.getInventory(), 0, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack == existing;
                }
            });
            restricted.slots.get(0).set(existing);
            ItemStack incoming = new ItemStack(Items.EMERALD);
            helper.assertTrue(!restricted.merge(incoming) && existing.getCount() == 3 && incoming.getCount() == 1,
                    "合并分支没有校验待移动物品");

            // 10.3 校验绑定实体在近距有效、超距失效
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeBlockPos(pos);
            buf.writeByte(0);
            buf.writeVarInt(starved.getId());
            StarvedGUIMenu boundMenu = new StarvedGUIMenu(2, player.getInventory(), buf);
            helper.assertTrue(boundMenu.stillValid(player),
                    "绑定近距存活 Starved 的菜单 stillValid 应返回 true");

            starved.moveTo(pos.getX() + 64.0, pos.getY(), pos.getZ() + 64.0);
            helper.assertTrue(!boundMenu.stillValid(player),
                    "绑定超距（>8 格）Starved 的菜单 stillValid 应返回 false");

            // 10.4 校验死亡掉落后清空内部槽位 0，防止重复掉落复制物品
            starved.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            IItemHandler rawHandler = cap1.orElseThrow(() -> new AssertionError("Starved ITEM_HANDLER 不可用"));
            if (rawHandler instanceof IItemHandlerModifiable mod && mod.getSlots() > 0) {
                mod.setStackInSlot(0, new ItemStack(Items.EMERALD));
            }
            starved.hurt(level.damageSources().genericKill(), 10000.0F);
            ItemStack afterDeath = rawHandler.getStackInSlot(0);
            helper.assertTrue(afterDeath.isEmpty(),
                    "StarvedEntity 死亡掉落后槽位 0 未清空，实际残留：" + afterDeath);
        } finally {
            if (!starved.isRemoved()) {
                starved.discard();
            }
            level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6.0)).forEach(Entity::discard);
        }
        helper.succeed();
    }

    /** 只拦截本用例指定的实体，测试结束即注销。 */
    public static final class Cancellations {
        private final Player player;
        private final FlutterflyEntity flutterfly;
        private final BlockPos pos;
        private int rejected;

        Cancellations(Player player, FlutterflyEntity flutterfly, BlockPos pos) {
            this.player = player;
            this.flutterfly = flutterfly;
            this.pos = pos;
        }

        @SubscribeEvent
        public void onJoin(EntityJoinLevelEvent event) {
            Entity entity = event.getEntity();
            if (event.getLevel() == player.level() && entity.blockPosition().equals(pos)
                    && (entity.getType() == EnemyexpansionModEntities.VAMPBITER.get()
                    || entity.getType() == EnemyexpansionModEntities.TROLLENRAGED.get()
                    || entity.getType() == EnemyexpansionModEntities.FLUTTERFLY.get())) {
                rejected++;
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public void onDamage(LivingDamageEvent event) {
            if (event.getEntity() == player) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public void onDeath(LivingDeathEvent event) {
            if (event.getEntity() == flutterfly) {
                event.setCanceled(true);
            }
        }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rejectedSpawnsAndCancelledEvents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        Player player = helper.makeMockSurvivalPlayer();
        Husk husk = EntityType.HUSK.create(level);
        TrollEntity troll = EnemyexpansionModEntities.TROLL.get().create(level);
        FlutterflyEntity flutterfly = EnemyexpansionModEntities.FLUTTERFLY.get().create(level);
        var goblin = EnemyexpansionModEntities.GOBLIN.get().create(level);
        helper.assertTrue(husk != null && troll != null && flutterfly != null && goblin != null, "创建取消事件测试实体失败");
        for (LivingEntity entity : List.of(husk, troll, flutterfly, goblin, player)) {
            entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        }
        level.addFreshEntity(husk);
        level.addFreshEntity(troll);
        var cancellations = new Cancellations(player, flutterfly, pos);
        MinecraftForge.EVENT_BUS.register(cancellations);
        try {
            BittenConversionProcedure.execute(level, husk);
            MetamorphicTransformProcedure.execute(level, troll);
            helper.assertTrue(husk.isAlive() && troll.isAlive() && !EeBugFixHelper.isOneShotLocked(husk)
                    && !EeBugFixHelper.isOneShotLocked(troll), "拒绝转化后丢失原生物或未释放锁");
            ItemStack bottle = new ItemStack(EnemyexpansionModItems.BOTTLED_FLUTTERFLY.get());
            player.setItemSlot(EquipmentSlot.OFFHAND, bottle);
            BottledFlutterflyReleasedProcedure.execute(level, pos.getX(), pos.getY() - 1, pos.getZ(), player);
            BottledFlutterflySmashedProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), husk, player);
            helper.assertTrue(cancellations.rejected == 4 && bottle.getCount() == 1 && !husk.hasEffect(MobEffects.REGENERATION),
                    "生成被拒绝后仍消耗了瓶子或触发治疗，拦截次数 " + cancellations.rejected);
            player.giveExperiencePoints(60);
            player.hurt(level.damageSources().mobAttack(goblin), 2.0F);
            helper.assertTrue(player.totalExperience == 60 && !player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "取消伤害后仍然偷取经验");
            flutterfly.setHealth(0.0F);
            flutterfly.die(level.damageSources().playerAttack(player));
            helper.assertTrue(!player.hasEffect(MobEffects.REGENERATION), "取消死亡仍发放击杀奖励");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancellations);
            flutterfly.discard();
            goblin.discard();
        }
        try {
            BittenConversionProcedure.execute(level, husk);
            MetamorphicTransformProcedure.execute(level, troll);
            helper.assertTrue(husk.isRemoved() && troll.isRemoved(), "拒绝生成后不能再次转化");
        } finally {
            husk.discard();
            troll.discard();
            level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(1.0), mob ->
                    mob.getType() == EnemyexpansionModEntities.VAMPBITER.get()
                            || mob.getType() == EnemyexpansionModEntities.TROLLENRAGED.get()).forEach(Entity::discard);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void damageConfirmedEffectsAndResistance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        Player player = helper.makeMockSurvivalPlayer();
        var goblin = EnemyexpansionModEntities.GOBLIN.get().create(level);
        var vampire = EnemyexpansionModEntities.VAMPIRE.get().create(level);
        var scorpion = EnemyexpansionModEntities.SCORPION.get().create(level);
        helper.assertTrue(goblin != null && vampire != null && scorpion != null, "创建伤害测试实体失败");
        try {
            player.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
            player.giveExperiencePoints(60);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            player.startUsingItem(InteractionHand.OFF_HAND);
            for (int i = 0; i < 6; i++) {
                player.tick();
            }
            player.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
            goblin.moveTo(pos.getX(), pos.getY(), pos.getZ() + 2);
            helper.assertTrue(player.isBlocking(), "测试盾牌未进入格挡状态");
            player.hurt(level.damageSources().mobAttack(goblin), 2.0F);
            helper.assertTrue(player.totalExperience == 60, "正面格挡仍被偷取经验");
            goblin.moveTo(pos.getX(), pos.getY(), pos.getZ() - 2);
            player.hurt(level.damageSources().mobAttack(goblin), 2.0F);
            helper.assertTrue(player.totalExperience == 40, "背向举盾免除了哥布林偷取");
            player.hurt(level.damageSources().mobAttack(goblin), 2.0F);
            helper.assertTrue(player.totalExperience == 40, "无敌帧内重复偷取");
            Player bitten = helper.makeMockSurvivalPlayer();
            bitten.moveTo(pos.getX(), pos.getY(), pos.getZ());
            vampire.moveTo(pos.getX(), pos.getY(), pos.getZ() + 2);
            vampire.setHealth(vampire.getMaxHealth() - 6.0F);
            vampire.addEffect(new MobEffectInstance(EnemyexpansionModMobEffects.MORPHLOCKED.get(), 60));
            float hp = vampire.getHealth();
            bitten.hurt(level.damageSources().mobAttack(vampire), 2.0F);
            helper.assertTrue(bitten.hasEffect(EnemyexpansionModMobEffects.BITTEN.get())
                    && vampire.getHealth() == hp + 4.0F && vampire.hasEffect(EnemyexpansionModMobEffects.MORPHLOCKED.get()),
                    "咬击未按亡灵规则回血，或错误移除了变形锁");
            bitten.hurt(level.damageSources().mobAttack(scorpion), 2.0F);
            helper.assertTrue(!bitten.hasEffect(MobEffects.POISON), "无敌帧内仍会中毒");
            bitten.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
            bitten.setDeltaMovement(0.3, 0.2, -0.1);
            var velocity = bitten.getDeltaMovement();
            EeProcedureHelper.applyTrollKnockback(bitten, 1.6, 0.0);
            helper.assertTrue(velocity.equals(bitten.getDeltaMovement()), "满抗性目标的原始速度被击退覆盖");
            bitten.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
            EeProcedureHelper.applyTrollKnockback(bitten, 1.6, 0.0);
            helper.assertTrue(velocity.add(0.8, 0.325, 0.0).equals(bitten.getDeltaMovement()), "半抗性冲量错误");
        } finally {
            goblin.discard();
            vampire.discard();
            scorpion.discard();
        }
        helper.succeed();
    }

    /**
     * 兼容 Mojmap 与 SRG 名称定位 AbstractArrow#getPickupItem 保护方法。
     */
    private static Method resolveGetPickupItemMethod() throws NoSuchMethodException {
        Method method;
        try {
            method = AbstractArrow.class.getDeclaredMethod("getPickupItem");
        } catch (NoSuchMethodException ignored) {
            method = AbstractArrow.class.getDeclaredMethod("m_7941_");
        }
        method.setAccessible(true);
        return method;
    }

    /**
     * 兼容 Mojmap 与 SRG 名称定位 AbstractArrow#doPostHurtEffects 保护方法。
     */
    private static Method resolveDoPostHurtEffectsMethod() throws NoSuchMethodException {
        Method method;
        try {
            method = AbstractArrow.class.getDeclaredMethod("doPostHurtEffects", LivingEntity.class);
        } catch (NoSuchMethodException ignored) {
            method = AbstractArrow.class.getDeclaredMethod("m_7761_", LivingEntity.class);
        }
        method.setAccessible(true);
        return method;
    }
}
