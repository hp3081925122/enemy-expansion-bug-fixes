package com.hp.enemyexpansionbugfix.helper;

import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 过程类 Mixin 共享常量与运行时工具方法。
 * 放在 mixin 包之外，避免内部 @Mixin 类在运行时直接引用 mixin 包下的外层包装类触发 IllegalClassLoadError。
 */
public final class EeProcedureHelper {

    public static final TagKey<EntityType<?>> TAG_DISABLED_BABY_ZOMBIES = TagKey.create(
            Registries.ENTITY_TYPE, new ResourceLocation("enemyexpansion", "disabled_baby_zombies")
    );
    public static final TagKey<EntityType<?>> TAG_VAMPIRES = TagKey.create(
            Registries.ENTITY_TYPE, new ResourceLocation("enemyexpansion", "vampires")
    );
    public static final TagKey<EntityType<?>> TAG_SPAWNS_FLIES_ON_DEATH = TagKey.create(
            Registries.ENTITY_TYPE, new ResourceLocation("enemyexpansion", "spawns_flies_on_death")
    );
    public static final TagKey<Item> TAG_STARVED_STOMACH = ItemTags.create(
            new ResourceLocation("enemyexpansion", "starved_stomach")
    );

    public static final ResourceLocation SOUND_PHANTOM_BITE = new ResourceLocation("entity.phantom.bite");
    public static final ResourceLocation SOUND_PHANTOM_AMBIENT = new ResourceLocation("entity.phantom.ambient");
    public static final ResourceLocation SOUND_PHANTOM_DEATH = new ResourceLocation("entity.phantom.death");
    public static final ResourceLocation SOUND_GENERIC_BURN = new ResourceLocation("entity.generic.burn");
    public static final ResourceLocation SOUND_WOLF_GROWL = new ResourceLocation("entity.wolf.growl");
    public static final ResourceLocation SOUND_FOX_SCREECH = new ResourceLocation("entity.fox.screech");
    public static final ResourceLocation SOUND_XP_PICKUP = new ResourceLocation("entity.experience_orb.pickup");
    public static final ResourceLocation SOUND_LAVA_EXTINGUISH = new ResourceLocation("block.lava.extinguish");
    public static final ResourceLocation SOUND_TURTLE_EGG_CRACK = new ResourceLocation("entity.turtle.egg_crack");
    public static final ResourceLocation SOUND_ZOMBIE_CONVERTED_TO_DROWNED = new ResourceLocation("entity.zombie.converted_to_drowned");
    public static final ResourceLocation SOUND_FIRE_EXTINGUISH = new ResourceLocation("block.fire.extinguish");
    public static final ResourceLocation SOUND_GENERIC_EAT = new ResourceLocation("entity.generic.eat");
    public static final ResourceLocation SOUND_BOTTLE_EMPTY = new ResourceLocation("item.bottle.empty");
    public static final ResourceLocation SOUND_BOTTLE_FILL = new ResourceLocation("item.bottle.fill");
    public static final ResourceLocation SOUND_AMETHYST_CHIME = new ResourceLocation("block.amethyst_block.chime");
    public static final ResourceLocation SOUND_LLAMA_SPIT = new ResourceLocation("entity.llama.spit");
    public static final ResourceLocation SOUND_PLAYER_BURP = new ResourceLocation("entity.player.burp");
    public static final ResourceLocation SOUND_BELL_USE = new ResourceLocation("block.bell.use");
    public static final ResourceLocation SOUND_HUSK_CONVERTED = new ResourceLocation("entity.husk.converted_to_zombie");

    private EeProcedureHelper() {
    }

    /**
     * 仅在服务端安全播放指定注册表音效，消除双端重复播放并防止空音效异常。
     */
    public static void playServerSound(ServerLevel level, BlockPos pos, ResourceLocation soundId, SoundSource source, float volume, float pitch) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (sound != null) {
            level.playSound(null, pos, sound, source, volume, pitch);
        }
    }

    public static boolean tryReleaseFlutterfly(ServerLevel level, BlockPos pos) {
        Entity spawned = EnemyexpansionModEntities.FLUTTERFLY.get().spawn(level, pos, MobSpawnType.MOB_SUMMONED);
        if (!EeBugFixHelper.hasJoinedLevel(level, spawned)) {
            return false;
        }
        spawned.setDeltaMovement(0.0, 0.0, 0.0);
        return true;
    }

    /** 只缩放本次冲量，保留目标已有的速度。 */
    public static void applyTrollKnockback(LivingEntity target, double vx, double vz) {
        double scale = getKnockbackScale(target);
        if (scale > 0.0) {
            target.push(vx * scale, 0.65 * scale, vz * scale);
            target.hurtMarked = true;
        }
    }

    /**
     * 计算实体承受自定义击飞速度时的击退抗性缩放因子（0.0 ~ 1.0）。
     */
    public static double getKnockbackScale(Entity entity) {
        if (entity instanceof LivingEntity living) {
            return 1.0 - Mth.clamp(living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
        }
        return 1.0;
    }
}
