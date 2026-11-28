package com.hp.enemyexpansionbugfix.mixin.procedure;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hp.enemyexpansionbugfix.config.EeBugFixConfig;
import com.hp.enemyexpansionbugfix.helper.EeBugFixHelper;
import static com.hp.enemyexpansionbugfix.helper.EeProcedureHelper.*;
import net.mcreator.enemyexpansion.EnemyexpansionMod;
import net.mcreator.enemyexpansion.entity.TrollEntity;
import net.mcreator.enemyexpansion.init.EnemyexpansionModEntities;
import net.mcreator.enemyexpansion.init.EnemyexpansionModItems;
import net.mcreator.enemyexpansion.init.EnemyexpansionModSounds;
import net.mcreator.enemyexpansion.item.BottledFlutterflyItem;
import net.mcreator.enemyexpansion.item.ScorpionTailItem;
import net.mcreator.enemyexpansion.procedures.BottledFlutterflyReleasedProcedure;
import net.mcreator.enemyexpansion.procedures.BottledFlutterflySmashedProcedure;
import net.mcreator.enemyexpansion.procedures.FlutterRightClickedProcedure;
import net.mcreator.enemyexpansion.procedures.LadybugTradeProcedure;
import net.mcreator.enemyexpansion.procedures.ScorpionTailHitProcedure;
import net.mcreator.enemyexpansion.procedures.TarantulaRideProcedure;
import net.mcreator.enemyexpansion.procedures.TrollPotatoedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复物品使用与生物交互相关过程：蝎尾反向扣物、瓶装萤火虫放生卡墙与误扣、
 * 4 处主副手错位吞副手物品（MCR-23）、进度判空（MCR-31）、双端音效（MCR-35）及毒马铃薯毒云参数失误（MCR-34）。
 */
public final class ItemAndInteractProceduresMixin {

    private ItemAndInteractProceduresMixin() {
    }

    /**
     * 修复 ScorpionTailItem：改为消耗攻击者手持蝎尾（非创造模式），并缓存主手属性修饰符避免重复构建。
     */
    @Mixin(ScorpionTailItem.class)
    public static abstract class ScorpionTailItemMixin extends Item {

        @Unique
        private Multimap<Attribute, AttributeModifier> eeBugFix$cachedMainHandModifiers;

        protected ScorpionTailItemMixin(Properties properties) {
            super(properties);
        }

        @Inject(method = "getDefaultAttributeModifiers", at = @At("HEAD"), cancellable = true)
        private void eeBugFix$cacheAttributeModifiers(EquipmentSlot equipmentSlot, CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            if (equipmentSlot == EquipmentSlot.MAINHAND) {
                if (this.eeBugFix$cachedMainHandModifiers == null) {
                    ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
                    builder.putAll(super.getDefaultAttributeModifiers(equipmentSlot));
                    builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Item modifier", 1.0, AttributeModifier.Operation.ADDITION));
                    builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Item modifier", -2.4, AttributeModifier.Operation.ADDITION));
                    this.eeBugFix$cachedMainHandModifiers = builder.build();
                }
                cir.setReturnValue(this.eeBugFix$cachedMainHandModifiers);
            }
        }

        @Inject(method = "hurtEnemy", at = @At("HEAD"), cancellable = true)
        private void eeBugFix$fixHurtEnemyConsumption(ItemStack itemstack, LivingEntity target, LivingEntity attacker, CallbackInfoReturnable<Boolean> cir) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            boolean retval = super.hurtEnemy(itemstack, target, attacker);
            if (target != null && target.level() instanceof ServerLevel serverLevel) {
                if (target.isAlive()) {
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0, false, false));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false));
                }
                playServerSound(serverLevel, target.blockPosition(), SOUND_GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
                // 仅在攻击者为非创造模式玩家时扣除当前攻击使用的蝎尾物品
                if (attacker instanceof Player player && !player.getAbilities().instabuild && !itemstack.isEmpty()) {
                    itemstack.shrink(1);
                }
            }
            cir.setReturnValue(retval);
        }
    }

    /**
     * 兜底加固 ScorpionTailHitProcedure：若被外部代码直接调用，仅在服务端给目标施加药水与单次音效，绝不扣减受害者背包。
     */
    @Mixin(value = ScorpionTailHitProcedure.class, remap = false)
    public static abstract class ScorpionTailHitProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixDirectScorpionTailHit(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity target) || !target.isAlive()) {
                return;
            }
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false));
            playServerSound(serverLevel, BlockPos.containing(x, y, z), SOUND_GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /**
     * 修复 BottledFlutterflyItem#useOn：仅服务端执行，在点击面相邻安全空位放生萤火虫，
     * 生存模式扣除当前手持并返还空玻璃瓶，创造模式不扣物不塞瓶，单次服务端音效。
     */
    @Mixin(BottledFlutterflyItem.class)
    public static abstract class BottledFlutterflyItemMixin {

        @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
        private void eeBugFix$fixSafeReleaseUseOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            Level level = context.getLevel();
            ItemStack heldStack = context.getItemInHand();
            if (heldStack.isEmpty()) {
                cir.setReturnValue(InteractionResult.PASS);
                return;
            }
            if (level instanceof ServerLevel serverLevel) {
                BlockPos clickedPos = context.getClickedPos();
                BlockPos spawnPos = serverLevel.getBlockState(clickedPos).getCollisionShape(serverLevel, clickedPos).isEmpty()
                        ? clickedPos
                        : clickedPos.relative(context.getClickedFace());
                Player player = context.getPlayer();
                if (player != null && !player.getAbilities().instabuild) {
                    heldStack.shrink(1);
                    ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.GLASS_BOTTLE));
                }
                Entity spawned = EnemyexpansionModEntities.FLUTTERFLY.get().spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setDeltaMovement(0.0, 0.0, 0.0);
                }
                playServerSound(serverLevel, spawnPos, SOUND_BOTTLE_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide()));
        }
    }

    /**
     * 加固 BottledFlutterflyReleasedProcedure：防止直接调用时双端扣物、创造误扣或实体卡墙窒息。
     */
    @Mixin(value = BottledFlutterflyReleasedProcedure.class, remap = false)
    public static abstract class BottledFlutterflyReleasedProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixBottledFlutterflyReleased(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null) {
                return;
            }
            Item bottled = EnemyexpansionModItems.BOTTLED_FLUTTERFLY.get();
            if (entity instanceof Player player && !player.getAbilities().instabuild) {
                if (player.getMainHandItem().is(bottled)) {
                    player.getMainHandItem().shrink(1);
                } else if (player.getOffhandItem().is(bottled)) {
                    player.getOffhandItem().shrink(1);
                } else {
                    int removed = player.getInventory().clearOrCountMatchingItems(stack -> stack.is(bottled), 1, player.inventoryMenu.getCraftSlots());
                    if (removed <= 0) {
                        return;
                    }
                }
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.GLASS_BOTTLE));
            }
            BlockPos spawnPos = BlockPos.containing(x, y + 1.0, z);
            Entity spawned = EnemyexpansionModEntities.FLUTTERFLY.get().spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
            if (spawned != null) {
                spawned.setDeltaMovement(0.0, 0.0, 0.0);
            }
            playServerSound(serverLevel, spawnPos, SOUND_BOTTLE_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /**
     * 修复 BottledFlutterflySmashedProcedure：仅服务端执行，校验攻击者确实持有且仅在非创造模式下消耗手持物品，
     * 避免非玩家实体无限免费刷萤火虫与回血，修复破碎粒子事件端侧。
     */
    @Mixin(value = BottledFlutterflySmashedProcedure.class, remap = false)
    public static abstract class BottledFlutterflySmashedProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixBottledFlutterflySmashed(LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null) {
                return;
            }
            Item bottled = EnemyexpansionModItems.BOTTLED_FLUTTERFLY.get();
            if (sourceentity instanceof Player player) {
                if (!player.getAbilities().instabuild) {
                    if (player.getMainHandItem().is(bottled)) {
                        player.getMainHandItem().shrink(1);
                    } else if (player.getOffhandItem().is(bottled)) {
                        player.getOffhandItem().shrink(1);
                    } else {
                        return;
                    }
                }
            } else if (sourceentity instanceof LivingEntity attackerLiving && attackerLiving.getMainHandItem().is(bottled)) {
                attackerLiving.getMainHandItem().shrink(1);
            } else {
                return;
            }

            BlockPos pos = BlockPos.containing(x, y, z);
            serverLevel.levelEvent(2001, pos, Block.getId(Blocks.GLASS.defaultBlockState()));
            Entity spawned = EnemyexpansionModEntities.FLUTTERFLY.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
            if (spawned != null) {
                spawned.setDeltaMovement(0.0, 0.0, 0.0);
            }
            if (entity instanceof LivingEntity targetLiving && targetLiving.isAlive()) {
                targetLiving.addEffect(new MobEffectInstance(MobEffects.HEAL, 1, 0, false, false));
                targetLiving.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 210, 0, false, false));
            }
        }
    }

    /**
     * 修复 FlutterRightClickedProcedure：仅服务端执行，校验当前交互手玻璃瓶（MCR-23），
     * 加一次性捕捉锁防多瓶复制（MCR-16），安全授予进度（MCR-31），徒手抚摸加冷却防无限回血。
     */
    @Mixin(value = FlutterRightClickedProcedure.class, remap = false)
    public static abstract class FlutterRightClickedProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixFlutterRightClicked(
                LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, ItemStack itemstack, CallbackInfo ci
        ) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null) {
                return;
            }
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }

            // 玻璃瓶装瓶分支：严格校验当前交互手物品，防止副手物品被错误消耗
            if (itemstack != null && itemstack.is(Items.GLASS_BOTTLE)) {
                if (!EeBugFixHelper.tryAcquireOneShotLock(entity)) {
                    return;
                }
                BlockPos pos = entity.blockPosition();
                playServerSound(serverLevel, pos, SOUND_AMETHYST_CHIME, SoundSource.NEUTRAL, 1.0F, 1.0F);
                playServerSound(serverLevel, pos, SOUND_BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
                serverLevel.sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY(), entity.getZ(), 5, 0.5, 0.5, 0.5, 0.3);
                if (sourceentity instanceof LivingEntity living) {
                    EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.REGENERATION, 100, 0, false, false, 40);
                }
                if (sourceentity instanceof Player player) {
                    if (!player.getAbilities().instabuild) {
                        itemstack.shrink(1);
                    }
                    ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(EnemyexpansionModItems.BOTTLED_FLUTTERFLY.get()));
                }
                entity.discard();
                EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:flutterfly_collection");
                return;
            }

            // 徒手或非玻璃瓶交互：增加冷却防止连点无限刷回血与粒子音效
            if (!EeBugFixHelper.checkCooldownPassed(entity, serverLevel.getGameTime(), 100)) {
                return;
            }
            playServerSound(serverLevel, entity.blockPosition(), SOUND_AMETHYST_CHIME, SoundSource.NEUTRAL, 1.0F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY(), entity.getZ(), 5, 0.5, 0.5, 0.5, 0.3);
            if (sourceentity instanceof LivingEntity living) {
                EeBugFixHelper.refreshEffectIfNeeded(living, MobEffects.REGENERATION, 100, 0, false, false, 40);
            }
        }
    }

    /**
     * 修复 LadybugTradeProcedure：仅服务端执行，校验当前交互手蜘蛛眼（MCR-23），冷却期不扣物，
     * 20 tick 回调校验瓢虫存活并使用实时坐标掉落治愈之眼，安全授予进度（MCR-31）。
     */
    @Mixin(value = LadybugTradeProcedure.class, remap = false)
    public static abstract class LadybugTradeProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixLadybugTrade(
                LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, ItemStack itemstack, CallbackInfo ci
        ) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity ladybug) || !(sourceentity instanceof Player player)) {
                return;
            }
            if (!ladybug.isAlive() || ladybug.isRemoved() || ladybug.hasEffect(MobEffects.REGENERATION)) {
                return;
            }
            if (itemstack == null || !itemstack.is(Items.SPIDER_EYE)) {
                return;
            }

            if (!player.getAbilities().instabuild) {
                itemstack.shrink(1);
            }
            playServerSound(serverLevel, ladybug.blockPosition(), SOUND_GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            ladybug.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 1));

            if (serverLevel.getRandom().nextDouble() < 0.3) {
                EnemyexpansionMod.queueServerWork(20, () -> {
                    if (!ladybug.isAlive() || ladybug.isRemoved() || !(ladybug.level() instanceof ServerLevel cbLevel)) {
                        return;
                    }
                    Vec3 pos = ladybug.position();
                    playServerSound(cbLevel, ladybug.blockPosition(), SOUND_LLAMA_SPIT, SoundSource.NEUTRAL, 1.0F, 1.0F);
                    ItemEntity drop = new ItemEntity(cbLevel, pos.x, pos.y, pos.z, new ItemStack(EnemyexpansionModItems.HEALING_EYE.get()));
                    drop.setPickUpDelay(10);
                    cbLevel.addFreshEntity(drop);
                    EeBugFixHelper.grantAdvancementSafely(player, "enemyexpansion:ladybug_feeding");
                });
            } else {
                serverLevel.sendParticles(ParticleTypes.SMOKE, ladybug.getX(), ladybug.getY(), ladybug.getZ(), 8, 0.0, 0.2, 0.0, 0.1);
            }
        }
    }

    /**
     * 修复 TarantulaRideProcedure：仅服务端执行，校验当前交互手黄蜂胸（MCR-23），
     * 使用 heal(2.0F) 替代直接 setHealth，单次服务端音效，安全授予进度（MCR-31）。
     */
    @Mixin(value = TarantulaRideProcedure.class, remap = false)
    public static abstract class TarantulaRideProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTarantulaRide(
                LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, ItemStack itemstack, CallbackInfo ci
        ) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || entity == null || sourceentity == null || itemstack == null) {
                return;
            }
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            if (!itemstack.is(EnemyexpansionModItems.WASP_THORAX.get())) {
                return;
            }

            if (!(sourceentity instanceof Player player) || !player.getAbilities().instabuild) {
                itemstack.shrink(1);
            }
            playServerSound(serverLevel, entity.blockPosition(), SOUND_GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (entity instanceof LivingEntity living) {
                living.heal(2.0F);
            }

            boolean ownedBySource = entity instanceof TamableAnimal tamable
                    && sourceentity instanceof LivingEntity ownerLiving
                    && tamable.isOwnedBy(ownerLiving);
            if (serverLevel.isDay() && ownedBySource) {
                sourceentity.startRiding(entity);
            }
            if (!ownedBySource) {
                if (serverLevel.getRandom().nextDouble() < 0.2) {
                    serverLevel.sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY(), entity.getZ(), 8, 0.0, 0.2, 0.0, 0.1);
                    if (entity instanceof TamableAnimal toTame && sourceentity instanceof Player owner) {
                        toTame.tame(owner);
                    }
                } else {
                    serverLevel.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY(), entity.getZ(), 8, 0.0, 0.2, 0.0, 0.1);
                }
            }

            EeBugFixHelper.grantAdvancementSafely(sourceentity, "enemyexpansion:tarancher");
        }
    }

    /**
     * 修复 TrollPotatoedProcedure：仅服务端执行，校验当前交互手毒马铃薯（MCR-23），安全授予进度（MCR-31），
     * 52 tick 回调使用实时坐标与原生 AreaEffectCloud（修复 RadiusPerTick 5 tick 秒消失），收窄扫描类型为 LivingEntity（MCR-32）。
     */
    @Mixin(value = TrollPotatoedProcedure.class, remap = false)
    public static abstract class TrollPotatoedProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void eeBugFix$fixTrollPotatoed(
                LevelAccessor world, double x, double y, double z, Entity entity, Entity sourceentity, ItemStack itemstack, CallbackInfo ci
        ) {
            if (!EeBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living) || !(sourceentity instanceof Player player)) {
                return;
            }
            if (!living.isAlive() || living.isRemoved() || living.hasEffect(MobEffects.POISON)) {
                return;
            }
            if (itemstack == null || !itemstack.is(Items.POISONOUS_POTATO)) {
                return;
            }

            EeBugFixHelper.grantAdvancementSafely(player, "enemyexpansion:you_make_me_sick");
            if (!player.getAbilities().instabuild) {
                itemstack.shrink(1);
            }

            BlockPos pos = living.blockPosition();
            playServerSound(serverLevel, pos, SOUND_GENERIC_EAT, SoundSource.HOSTILE, 1.0F, 1.0F);
            serverLevel.playSound(null, pos, EnemyexpansionModSounds.TROLL_HURT.get(), SoundSource.HOSTILE, 1.0F, 1.0F);

            if (living instanceof TrollEntity troll) {
                troll.setAnimation("poisoned");
                troll.setTexture("troll_poisoned");
            }
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 4));
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));

            EnemyexpansionMod.queueServerWork(52, () -> {
                if (!living.isAlive() || living.isRemoved() || !(living.level() instanceof ServerLevel cbLevel)) {
                    return;
                }
                Vec3 center = living.position();
                BlockPos curPos = living.blockPosition();
                cbLevel.playSound(null, curPos, EnemyexpansionModSounds.TROLL_ROAR.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
                playServerSound(cbLevel, curPos, SOUND_PLAYER_BURP, SoundSource.HOSTILE, 2.0F, 0.5F);
                living.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 3));

                // 原生生成区域效果云，修正原命令 RadiusPerTick:-1f 导致 5 tick 消失的问题
                AreaEffectCloud cloud = new AreaEffectCloud(cbLevel, center.x, center.y, center.z);
                cloud.setOwner(living);
                cloud.setParticle(ParticleTypes.POOF);
                cloud.setRadius(5.0F);
                cloud.setRadiusPerTick(-0.04F);
                cloud.setRadiusOnUse(-0.5F);
                cloud.setDuration(100);
                cloud.setFixedColor(4878353);
                cloud.setPotion(Potions.POISON);
                cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 4));
                cbLevel.addFreshEntity(cloud);

                double vx = Math.sin(Math.toRadians(living.getYRot() + 180.0F)) * 1.6;
                double vz = Math.cos(Math.toRadians(living.getYRot())) * 1.6;
                AABB box = new AABB(center, center).inflate(5.0);
                for (LivingEntity target : cbLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        box,
                        candidate -> candidate != living
                                && !(candidate instanceof TrollEntity)
                                && candidate.isAlive()
                                && !EeBugFixHelper.isCreativeOrSpectator(candidate)
                )) {
                    target.setDeltaMovement(vx, 0.65, vz);
                    target.hurtMarked = true;
                }
            });
        }
    }
}
