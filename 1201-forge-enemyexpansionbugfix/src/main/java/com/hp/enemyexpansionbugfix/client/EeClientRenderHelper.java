package com.hp.enemyexpansionbugfix.client;

import com.hp.enemyexpansionbugfix.EnemyExpansionBugFixMod;
import net.mcreator.enemyexpansion.entity.layer.GoblinLayer;
import net.mcreator.enemyexpansion.entity.layer.ScorpionLayer;
import net.mcreator.enemyexpansion.entity.layer.TrollLayer;
import net.mcreator.enemyexpansion.entity.layer.TrollenragedLayer;
import net.mcreator.enemyexpansion.entity.layer.VampbiterLayer;
import net.mcreator.enemyexpansion.entity.layer.VampflyerLayer;
import net.mcreator.enemyexpansion.entity.layer.VampireLayer;
import net.mcreator.enemyexpansion.entity.model.CrawlerModel;
import net.mcreator.enemyexpansion.entity.model.DirewolfModel;
import net.mcreator.enemyexpansion.entity.model.DroneModel;
import net.mcreator.enemyexpansion.entity.model.EquestrianModel;
import net.mcreator.enemyexpansion.entity.model.FallerModel;
import net.mcreator.enemyexpansion.entity.model.FlutterflyModel;
import net.mcreator.enemyexpansion.entity.model.GoblinModel;
import net.mcreator.enemyexpansion.entity.model.HouseflyModel;
import net.mcreator.enemyexpansion.entity.model.HuntsmanModel;
import net.mcreator.enemyexpansion.entity.model.IntruderModel;
import net.mcreator.enemyexpansion.entity.model.LadybugModel;
import net.mcreator.enemyexpansion.entity.model.MeatureModel;
import net.mcreator.enemyexpansion.entity.model.ScorpionModel;
import net.mcreator.enemyexpansion.entity.model.SilverqueenattackingModel;
import net.mcreator.enemyexpansion.entity.model.SilverqueenbodilessModel;
import net.mcreator.enemyexpansion.entity.model.SluggerModel;
import net.mcreator.enemyexpansion.entity.model.SprinterModel;
import net.mcreator.enemyexpansion.entity.model.StarvedModel;
import net.mcreator.enemyexpansion.entity.model.TarantulaModel;
import net.mcreator.enemyexpansion.entity.model.TrollModel;
import net.mcreator.enemyexpansion.entity.model.TrollenragedModel;
import net.mcreator.enemyexpansion.entity.model.VampbiterModel;
import net.mcreator.enemyexpansion.entity.model.VampflyerModel;
import net.mcreator.enemyexpansion.entity.model.VampireModel;
import net.mcreator.enemyexpansion.entity.model.WaspModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端渲染辅助与静态资源路径缓存工具（位于 mixin 包之外，避免 Mixin 类加载器冲突）。
 * 统一缓存 25 个 GeoModel 的几何、动画与动态贴图 ResourceLocation，7 个发光层的 RenderType.eyes，
 * 以及隐形实体贴图、Starved 界面贴图与 Tooltip 本地化替换辅助方法。
 */
@Mod.EventBusSubscriber(modid = EnemyExpansionBugFixMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EeClientRenderHelper {

    private static int modelGeneration;

    @SubscribeEvent
    public static void registerReloadListener(RegisterClientReloadListenersEvent event) {
        // 重载只替换模型集合内部的图层，烘焙结果应在下次使用时重新生成。
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            modelGeneration++;
            EnemyExpansionBugFixMod.LOGGER.debug("Invalidated helmet models after resource reload, generation {}", modelGeneration);
        });
    }

    public static int getModelGeneration() {
        return modelGeneration;
    }

    public static final String MOD_ID = "enemyexpansion";

    /** 隐形实体渲染器复用的静态空白贴图常量（MCR-39） */
    public static final ResourceLocation NOTHING_TEXTURE = new ResourceLocation(MOD_ID, "textures/entities/nothing.png");

    /** Starved 容器界面的静态人脸整图贴图常量（MCR-39） */
    public static final ResourceLocation STARVED_GUI_FACE_TEXTURE = new ResourceLocation(MOD_ID, "textures/screens/starved_gui_face.png");

    /** 动态实体贴图路径缓存：texture 名称 -> textures/entities/<name>.png */
    private static final ConcurrentHashMap<String, ResourceLocation> ENTITY_TEXTURE_CACHE = new ConcurrentHashMap<>();

    /** 25 个 GeoModel 的静态几何模型路径表 */
    private static final Map<Class<?>, ResourceLocation> GEO_MODEL_PATHS = new HashMap<>();

    /** 25 个 GeoModel 的静态动画路径表 */
    private static final Map<Class<?>, ResourceLocation> GEO_ANIMATION_PATHS = new HashMap<>();

    /** 25 个 GeoModel 的默认兜底贴图名表，防止异常空串导致非法路径 */
    private static final Map<Class<?>, String> DEFAULT_TEXTURE_NAMES = new HashMap<>();

    /** 7 个发光渲染层对应的静态发光贴图路径表 */
    private static final Map<Class<?>, ResourceLocation> GLOW_LAYER_TEXTURES = new HashMap<>();

    /** 7 个发光渲染层延迟缓存的 RenderType.eyes 实例 */
    private static final ConcurrentHashMap<ResourceLocation, RenderType> GLOW_RENDER_TYPES = new ConcurrentHashMap<>();

    /** 实体 getTexture() 虚方法句柄缓存 */
    private static final ConcurrentHashMap<Class<?>, MethodHandle> GET_TEXTURE_HANDLES = new ConcurrentHashMap<>();

    /** 方法句柄查找失败占位常量 */
    private static final MethodHandle MISSING_HANDLE = MethodHandles.constant(String.class, "");

    /** GeoEntityRenderer.animatable 字段反射缓存 */
    private static volatile Field animatableField;
    private static volatile boolean animatableFieldResolved;

    static {
        registerModel(CrawlerModel.class, "geo/crawler.geo.json", "animations/crawler.animation.json", "crawler");
        registerModel(DirewolfModel.class, "geo/direwolf.geo.json", "animations/direwolf.animation.json", "direwolf");
        registerModel(DroneModel.class, "geo/drone.geo.json", "animations/drone.animation.json", "wasp_drone");
        registerModel(EquestrianModel.class, "geo/equestrian.geo.json", "animations/equestrian.animation.json", "equestrian");
        registerModel(FallerModel.class, "geo/faller.geo.json", "animations/faller.animation.json", "faller");
        registerModel(FlutterflyModel.class, "geo/flutterfly.geo.json", "animations/flutterfly.animation.json", "flutterfly");
        registerModel(GoblinModel.class, "geo/goblin.geo.json", "animations/goblin.animation.json", "goblin_thief");
        registerModel(HouseflyModel.class, "geo/fly.geo.json", "animations/fly.animation.json", "fly");
        registerModel(HuntsmanModel.class, "geo/huntsman.geo.json", "animations/huntsman.animation.json", "huntsman");
        registerModel(IntruderModel.class, "geo/intruder.geo.json", "animations/intruder.animation.json", "intruder");
        registerModel(LadybugModel.class, "geo/ladybug.geo.json", "animations/ladybug.animation.json", "ladybug");
        registerModel(MeatureModel.class, "geo/meature.geo.json", "animations/meature.animation.json", "meature");
        registerModel(ScorpionModel.class, "geo/scorpion.geo.json", "animations/scorpion.animation.json", "scorpion");
        registerModel(SilverqueenattackingModel.class, "geo/silverqueen.geo.json", "animations/silverqueen.animation.json", "silverqueen");
        registerModel(SilverqueenbodilessModel.class, "geo/silverqueen_bodiless.geo.json", "animations/silverqueen_bodiless.animation.json", "silverqueen");
        registerModel(SluggerModel.class, "geo/slugger.geo.json", "animations/slugger.animation.json", "slugger");
        registerModel(SprinterModel.class, "geo/sprinter.geo.json", "animations/sprinter.animation.json", "sprinter");
        registerModel(StarvedModel.class, "geo/starved.geo.json", "animations/starved.animation.json", "starved");
        registerModel(TarantulaModel.class, "geo/tarantula.geo.json", "animations/tarantula.animation.json", "tarantula");
        registerModel(TrollenragedModel.class, "geo/trollenraged.geo.json", "animations/trollenraged.animation.json", "troll_enraged");
        registerModel(TrollModel.class, "geo/troll.geo.json", "animations/troll.animation.json", "troll");
        registerModel(VampbiterModel.class, "geo/biter.geo.json", "animations/biter.animation.json", "biter");
        registerModel(VampflyerModel.class, "geo/vampflyer.geo.json", "animations/vampflyer.animation.json", "vampflyer");
        registerModel(VampireModel.class, "geo/vampire.geo.json", "animations/vampire.animation.json", "vampire");
        registerModel(WaspModel.class, "geo/wasp.geo.json", "animations/wasp.animation.json", "wasp");

        GLOW_LAYER_TEXTURES.put(GoblinLayer.class, new ResourceLocation(MOD_ID, "textures/entities/goblin_thief_glow.png"));
        GLOW_LAYER_TEXTURES.put(ScorpionLayer.class, new ResourceLocation(MOD_ID, "textures/entities/scorpion_glow.png"));
        GLOW_LAYER_TEXTURES.put(TrollenragedLayer.class, new ResourceLocation(MOD_ID, "textures/entities/troll_enraged_glow.png"));
        GLOW_LAYER_TEXTURES.put(TrollLayer.class, new ResourceLocation(MOD_ID, "textures/entities/troll_glow.png"));
        GLOW_LAYER_TEXTURES.put(VampbiterLayer.class, new ResourceLocation(MOD_ID, "textures/entities/biter_glow.png"));
        GLOW_LAYER_TEXTURES.put(VampflyerLayer.class, new ResourceLocation(MOD_ID, "textures/entities/vampflyer_glow.png"));
        GLOW_LAYER_TEXTURES.put(VampireLayer.class, new ResourceLocation(MOD_ID, "textures/entities/vampire_glow.png"));
    }

    private EeClientRenderHelper() {
    }

    private static void registerModel(Class<?> modelClass, String geoPath, String animPath, String defaultTex) {
        GEO_MODEL_PATHS.put(modelClass, new ResourceLocation(MOD_ID, geoPath));
        GEO_ANIMATION_PATHS.put(modelClass, new ResourceLocation(MOD_ID, animPath));
        DEFAULT_TEXTURE_NAMES.put(modelClass, defaultTex);
        getEntityTexture(defaultTex, defaultTex);
    }

    /**
     * 获取缓存的实体贴图路径；若动态贴图名为空或非法，则兜底回落到默认贴图名。
     */
    public static ResourceLocation getEntityTexture(@Nullable String textureName, String fallbackName) {
        String resolved = (textureName == null || textureName.isBlank()) ? fallbackName : textureName;
        if (resolved == null || resolved.isBlank()) {
            return NOTHING_TEXTURE;
        }
        return ENTITY_TEXTURE_CACHE.computeIfAbsent(resolved, name -> {
            ResourceLocation parsed = ResourceLocation.tryBuild(MOD_ID, "textures/entities/" + name + ".png");
            if (parsed != null) {
                return parsed;
            }
            if (fallbackName != null && !fallbackName.isBlank() && !fallbackName.equals(name)) {
                ResourceLocation fallback = ResourceLocation.tryBuild(MOD_ID, "textures/entities/" + fallbackName + ".png");
                if (fallback != null) {
                    return fallback;
                }
            }
            return NOTHING_TEXTURE;
        });
    }

    @Nullable
    public static ResourceLocation getCachedAnimationResource(Class<?> modelClass) {
        return GEO_ANIMATION_PATHS.get(modelClass);
    }

    @Nullable
    public static ResourceLocation getCachedModelResource(Class<?> modelClass) {
        return GEO_MODEL_PATHS.get(modelClass);
    }

    /**
     * 读取实体的动态贴图名并返回缓存的 ResourceLocation，消除每帧字符串拼接与堆分配。
     */
    @Nullable
    public static ResourceLocation getCachedTextureResource(Class<?> modelClass, @Nullable Object animatable) {
        String fallback = DEFAULT_TEXTURE_NAMES.get(modelClass);
        if (fallback == null) {
            return null;
        }
        String dynamicName = null;
        if (animatable != null) {
            MethodHandle handle = GET_TEXTURE_HANDLES.computeIfAbsent(animatable.getClass(), EeClientRenderHelper::resolveGetTextureHandle);
            if (handle != MISSING_HANDLE) {
                try {
                    dynamicName = (String) handle.invoke(animatable);
                } catch (Throwable ignored) {
                    dynamicName = null;
                }
            }
        }
        return getEntityTexture(dynamicName, fallback);
    }

    /**
     * 获取发光渲染层缓存的 RenderType.eyes 实例。
     */
    @Nullable
    public static RenderType getCachedGlowRenderType(Class<?> layerClass) {
        ResourceLocation tex = GLOW_LAYER_TEXTURES.get(layerClass);
        if (tex == null) {
            return null;
        }
        return GLOW_RENDER_TYPES.computeIfAbsent(tex, RenderType::eyes);
    }

    /**
     * 将末尾匹配的硬编码英文物品提示替换为可本地化翻译组件（MCR-43）。
     */
    public static void replaceTrailingLiteralTooltip(List<Component> tooltip, String expectedEnglish, String translationKey) {
        if (tooltip == null || tooltip.isEmpty()) {
            return;
        }
        int lastIndex = tooltip.size() - 1;
        Component last = tooltip.get(lastIndex);
        if (last != null && expectedEnglish.equals(last.getString())) {
            tooltip.set(lastIndex, Component.translatable(translationKey));
        }
    }

    /**
     * 安全写入 GeoEntityRenderer 的受保护字段 animatable，供直接调用 defaultRender 时保持上下文一致。
     */
    public static boolean setGeoAnimatableField(GeoEntityRenderer<?> renderer, Entity entity) {
        if (!animatableFieldResolved) {
            try {
                Field f = GeoEntityRenderer.class.getDeclaredField("animatable");
                f.setAccessible(true);
                animatableField = f;
            } catch (Throwable ignored) {
                animatableField = null;
            } finally {
                animatableFieldResolved = true;
            }
        }
        Field field = animatableField;
        if (field == null) {
            return false;
        }
        try {
            field.set(renderer, entity);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static MethodHandle resolveGetTextureHandle(Class<?> entityClass) {
        try {
            return MethodHandles.publicLookup().findVirtual(entityClass, "getTexture", MethodType.methodType(String.class));
        } catch (Throwable ignored) {
            return MISSING_HANDLE;
        }
    }
}
