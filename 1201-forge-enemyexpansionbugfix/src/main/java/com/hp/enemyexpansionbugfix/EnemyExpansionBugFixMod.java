package com.hp.enemyexpansionbugfix;

import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import com.hp.enemyexpansionbugfix.helper.EeCombatHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;

/**
 * Enemy Expansion Bug Fixes 主入口模组类。
 */
@Mod(EnemyExpansionBugFixMod.MOD_ID)
public final class EnemyExpansionBugFixMod {
    public static final String MOD_ID = "enemyexpansionbugfix";
    public static final Logger LOGGER = LogManager.getLogger(EnemyExpansionBugFixMod.class);

    public EnemyExpansionBugFixMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, EeBugFixConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, EeBugFixConfig.CLIENT_SPEC);

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::onAddPackFinders);

        MinecraftForge.EVENT_BUS.addListener(EeCombatHelper::onChangeTarget);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
    }

    /**
     * 注册 Pack.Position.TOP 内置客户端覆盖资源包，保证 Forge 1.20.1 下语言文件等资源稳定覆盖原模组。
     */
    private void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        var containerOpt = ModList.get().getModContainerById(MOD_ID);
        if (containerOpt.isEmpty()) {
            return;
        }
        Path packPath = containerOpt.get().getModInfo().getOwningFile().getFile()
                .findResource("resourcepacks/enemyexpansionbugfix_overrides");
        Pack pack = Pack.readMetaAndCreate(
                MOD_ID + ":client_overrides",
                Component.literal("Enemy Expansion Bug Fixes Overrides"),
                true,
                id -> new PathPackResources(id, packPath, true),
                PackType.CLIENT_RESOURCES,
                Pack.Position.TOP,
                PackSource.BUILT_IN
        );
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    /**
     * 在服务端启动完成后一次性初始化 Silverfriends 队伍，取代原模组每个实体加入世界都执行命令的风暴（MCR-34 / MCR-36）。
     */
    private void onServerStarted(ServerStartedEvent event) {
        if (!EeBugFixConfig.isCoreFixesEnabled()) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        Scoreboard scoreboard = server.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam("Silverfriends");
        if (team == null) {
            scoreboard.addPlayerTeam("Silverfriends");
        }
    }

    /**
     * 停服时清空原模组全局延迟任务队列与本补丁的运行时缓存，防止单机切档污染（MCR-01）。
     */
    private void onServerStopped(ServerStoppedEvent event) {
        if (EeBugFixConfig.isCoreFixesEnabled()) {
            Runnable cb = EeBugFixHelper.clearWorkQueueCallback;
            if (cb != null) {
                cb.run();
            }
        }
        EeBugFixHelper.clearTransientRuntimeState();
    }
}
