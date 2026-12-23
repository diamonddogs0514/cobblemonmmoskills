package jp.foxhound.cobblemonmmoskills.skill;

import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.HeartyGrainsBlock;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.item.PokedexItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import jp.foxhound.cobblemonmmoskills.config.SkillConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.Container;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3f;
import jp.foxhound.cobblemonmmoskills.state.SkillPersistentState;

public final class SkillManager {
    private static final SkillManager INSTANCE = new SkillManager();
    private static final int TREE_FELLER_THRESHOLD = 1000;
    private static final String ALCHEMY_BREWED_MARKER = "cobblemonmmoskills_brewed_alchemy";
    private static final String ALCHEMY_BREWED_DIMENSION = "cobblemonmmoskills_brewed_alchemy_dimension";
    private static final String ALCHEMY_BREWED_POS = "cobblemonmmoskills_brewed_alchemy_pos";
    private static final String ALCHEMY_BREWED_SLOT = "cobblemonmmoskills_brewed_alchemy_slot";
    private static final String ALCHEMY_BREWED_TICK = "cobblemonmmoskills_brewed_alchemy_tick";
    private static final String LEGACY_ALCHEMY_BREWED_MARKER = "__legacy__";
    private final ActiveAbilityTracker activeAbilities = new ActiveAbilityTracker();
    private final Map<String, Long> ignoredBreaks = new HashMap<>();
    private final Set<String> herbalismReplants = new HashSet<>();
    private final Set<PendingRightClickHarvest> pendingRightClickHarvests = new HashSet<>();
    private final Set<PendingConfirmedBreak> pendingConfirmedBreaks = new HashSet<>();
    private final Map<UUID, CombatHit> lastCombatHitByTarget = new HashMap<>();
    private final Map<UUID, Integer> lastFishCaughtStat = new HashMap<>();
    private final Map<UUID, Long> lastAbilityUseTick = new HashMap<>();
    private final Map<ArcheryHitKey, Long> lastArcheryXpAwardTickByHit = new HashMap<>();
    private long lastPlayerPlacedCleanupTick = -200L;
    private final PerkEffects perks = new PerkEffects(this);
    /** Set while Wide Breaker / Earthmover breaks the blocks around the one the player mined. */
    private boolean breakingArea;
    /** The server the timers and per-player memory below belong to. */
    private MinecraftServer currentServer;

    public static SkillManager getInstance() {
        return INSTANCE;
    }

    public PerkEffects perks() {
        return perks;
    }

    public void onBlockBroken(Level world, Player playerEntity, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (!(world instanceof ServerLevel serverWorld) || !(playerEntity instanceof ServerPlayer player)) {
            return;
        }

        if (consumeIgnoredBreak(serverWorld, pos)) {
            return;
        }
        cleanupHerbalismReplant(serverWorld, pos);

        ItemStack tool = player.getMainHandItem();
        boolean playerPlaced = consumePlayerPlaced(serverWorld, pos);
        if (playerPlaced && isPlacementTrackedBlock(state)) {
            return;
        }

        if (isPickaxe(tool) && SkillTables.miningSkillXp(state.getBlock()) > 0) {
            handleMiningBreak(serverWorld, player, pos, state, blockEntity, tool);
        }

        if (isAxe(tool) && SkillTables.woodcuttingSkillXp(state.getBlock()) > 0) {
            handleWoodcuttingBreak(serverWorld, player, pos, state, blockEntity, tool);
        }

        if (isShovel(tool) && SkillTables.excavationSkillXp(state.getBlock()) > 0) {
            handleExcavationBreak(serverWorld, player, pos, state, blockEntity, tool);
        }

        if (SkillTables.isHerbalismHarvestTarget(state) && !SkillTables.isNativeCobblemonHarvestTarget(state)) {
            handleHerbalismBreak(serverWorld, player, pos, state, blockEntity, tool);
        }

        perks.afterBlockBroken(serverWorld, player, pos, state, blockEntity, tool);
    }

    public void onBlockPlaced(Level world, Player playerEntity, BlockPos pos, BlockState state) {
        if (!(world instanceof ServerLevel serverWorld) || !(playerEntity instanceof ServerPlayer player)) {
            return;
        }

        if (player.getAbilities().instabuild) {
            return;
        }

        if (isPlacementTrackedBlock(state)) {
            SkillPersistentState.get(player.getServer()).markPlayerPlaced(serverWorld, pos);
        }
    }

    /** Stone, basalt and the like made by lava meeting water count as placed, so a generator gives no endless XP. Obsidian uses up its lava. */
    public void onFluidFormedBlock(ServerLevel world, BlockPos pos, BlockState state) {
        if (!state.is(Blocks.OBSIDIAN) && isPlacementTrackedBlock(state)) {
            SkillPersistentState.get(world.getServer()).markPlayerPlaced(world, pos);
        }
    }

    public void onPistonBlocksMoved(Level world, List<BlockPos> movedFrom, Direction direction) {
        if (!(world instanceof ServerLevel serverWorld) || movedFrom.isEmpty()) {
            return;
        }
        SkillPersistentState.get(serverWorld.getServer()).movePlayerPlaced(serverWorld, movedFrom, direction);
    }

    public InteractionResult onAttackBlock(Player playerEntity, Level world, InteractionHand hand, BlockPos pos, Direction direction) {
        if (!(world instanceof ServerLevel serverWorld) || !(playerEntity instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        perks.tryLeafBlower(serverWorld, player, pos);
        return InteractionResult.PASS;
    }

    public InteractionResult onAttackEntity(Player playerEntity, Level world, InteractionHand hand, Entity entity, EntityHitResult hitResult) {
        if (!(playerEntity instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        return InteractionResult.PASS;
    }

    public InteractionResult onUseBlock(Player playerEntity, Level world, InteractionHand hand, BlockHitResult hitResult) {
        if (!(playerEntity instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        if (world instanceof ServerLevel serverWorld) {
            BlockPos pos = hitResult.getBlockPos();
            BlockState state = serverWorld.getBlockState(pos);
            if (SkillTables.isHerbalismHarvestTarget(state) && !SkillTables.isNativeCobblemonHarvestTarget(state)) {
                pendingRightClickHarvests.add(new PendingRightClickHarvest(
                    serverWorld.dimension().location().toString(),
                    pos.asLong(),
                    player.getUUID(),
                    state,
                    2
                ));
            }
            perks.onUseBlock(serverWorld, player, pos, state);

            if (player.isShiftKeyDown()) {
                SkillType stationSkill = stationSkill(state);
                if (stationSkill == SkillType.REPAIR && perks.trySalvage(player)) {
                    return InteractionResult.SUCCESS;
                }
                if (stationSkill != null && (stationSkill != SkillType.REPAIR || player.getMainHandItem().isEmpty())) {
                    activateSelectedAbilityFromUse(player, stationSkill);
                    return InteractionResult.PASS;
                }
            }
        }

        tryActivateAbility(player);
        return InteractionResult.PASS;
    }

    /** Skills whose ability is used by sneak-right-clicking their work block. */
    private static SkillType stationSkill(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.BREWING_STAND) {
            return SkillType.ALCHEMY;
        }
        if (block == Blocks.ENCHANTING_TABLE) {
            return SkillType.ENCHANTING;
        }
        if (state.is(net.minecraft.tags.BlockTags.ANVIL)) {
            return SkillType.REPAIR;
        }
        return null;
    }

    public InteractionResultHolder<ItemStack> onUseItem(Player playerEntity, Level world, InteractionHand hand) {
        if (!(playerEntity instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(playerEntity.getItemInHand(hand));
        }

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && held.getItem() instanceof PokedexItem) {
            int level = profile(player).getProgress(SkillType.TRAINING).level();
            AbilityType selected = selectedAbility(player, SkillType.TRAINING, level);
            if (selected != null && activeAbilities.activate(player, selected, level)) {
                return InteractionResultHolder.success(held);
            }
            return InteractionResultHolder.pass(held);
        }

        if (player.isShiftKeyDown()) {
            SkillType itemSkill = null;
            if (held.getItem() instanceof net.minecraft.world.item.FishingRodItem) {
                itemSkill = SkillType.FISHING;
            } else if (held.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) {
                itemSkill = SkillType.ARCHERY;
            } else if (held.getItem() instanceof com.cobblemon.mod.common.item.PokeBallItem) {
                itemSkill = SkillType.CAPTURE;
            }
            if (itemSkill != null) {
                activateSelectedAbilityFromUse(player, itemSkill);
                return InteractionResultHolder.pass(held);
            }
        }

        tryActivateAbility(player);
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    /**
     * Single player starts a new server for every world, with its tick counter back at 0 and other statistics. Anything
     * remembered from the last one would leave abilities active or cooling down for hours, so forget it.
     */
    private void forgetOtherServer(MinecraftServer server) {
        if (currentServer == server) {
            return;
        }
        currentServer = server;
        activeAbilities.clear();
        perks.clear();
        ignoredBreaks.clear();
        herbalismReplants.clear();
        pendingRightClickHarvests.clear();
        pendingConfirmedBreaks.clear();
        lastCombatHitByTarget.clear();
        lastFishCaughtStat.clear();
        lastAbilityUseTick.clear();
        lastArcheryXpAwardTickByHit.clear();
        lastPlayerPlacedCleanupTick = -200L;
        jp.foxhound.cobblemonmmoskills.integration.CobblemonHerbalismEvents.clear();
        jp.foxhound.cobblemonmmoskills.integration.CobblemonBreedingEvents.clear();
        jp.foxhound.cobblemonmmoskills.integration.CobblemonCaptureEvents.clear();
        jp.foxhound.cobblemonmmoskills.network.SkillTreeNetwork.clear();
    }

    public void tick(MinecraftServer server) {
        forgetOtherServer(server);
        jp.foxhound.cobblemonmmoskills.integration.BattlePlusCompat.setServer(server);
        activeAbilities.tick(server);
        perks.tick(server);
        activeAbilities.cleanupBattleAbilities(playerId -> BattleRegistry.getBattleByParticipatingPlayerId(playerId) != null);
        cleanupIgnoredBreaks(server);
        cleanupArcheryHitAwards(server);
        cleanupCombatHitAwards(server);
        cleanupStalePlayerPlacedMarkers(server);
        flushPendingConfirmedBreaks(server);
        flushPendingRightClickHarvests(server);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (activeAbilities.isActive(player, AbilityType.SUPER_BREAKER)) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 10, 10, true, false, false));
            }
            if (activeAbilities.isActive(player, AbilityType.GIGA_DRILL_BREAKER)) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 10, 10, true, false, false));
            }
            if (activeAbilities.isActive(player, AbilityType.SKULL_SPLITTER)) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 10, 1, true, false, false));
            }
            if (activeAbilities.isActive(player, AbilityType.BERSERK)) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 10, 0, true, false, false));
            }
            syncFishingProgress(player);
        }
    }

    public void scheduleConfirmedBlockBreak(Level world, Player playerEntity, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (!(world instanceof ServerLevel serverWorld) || !(playerEntity instanceof ServerPlayer player)) {
            return;
        }

        pendingConfirmedBreaks.add(new PendingConfirmedBreak(
            serverWorld.dimension().location().toString(),
            pos.asLong(),
            player.getUUID(),
            state,
            blockEntity,
            2
        ));
    }

    public void markAlchemyBrewResult(Level world, BlockPos pos, int slot, ItemStack stack) {
        if (!(world instanceof ServerLevel serverWorld) || !isBrewedPotionStack(stack)) {
            return;
        }

        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = customData.copyTag();
        tag.putString(ALCHEMY_BREWED_MARKER, UUID.randomUUID().toString());
        tag.putString(ALCHEMY_BREWED_DIMENSION, serverWorld.dimension().location().toString());
        tag.putLong(ALCHEMY_BREWED_POS, pos.asLong());
        tag.putInt(ALCHEMY_BREWED_SLOT, slot);
        tag.putLong(ALCHEMY_BREWED_TICK, serverWorld.getServer().getTickCount());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public void onAlchemyPotionTaken(Player playerEntity, ServerLevel world, BlockPos pos, int slot, ItemStack stack) {
        if (!(playerEntity instanceof ServerPlayer player) || !isBrewedPotionStack(stack)) {
            return;
        }

        // On shift-click this stack is only a copy; the marker finds the potion the player really got.
        ItemStack taken = markedStackOf(player, alchemyMarkerId(stack), stack);
        if (!consumeAlchemyBrewResult(player, world, pos, slot, stack)) {
            return;
        }

        int level = awardSkillXp(player, SkillType.ALCHEMY, SkillTables.alchemySkillXp(stack));
        perks.extendBrew(player, taken);
        if (isPassiveEquipped(player, PassiveType.ALCHEMISTS_BOUNTY)
            && chancePercent(SkillTables.alchemyPotionBountyChance(level))) {
            giveOrDrop(player, taken.copyWithCount(1));
        }
    }

    public void onRepairResultTaken(Player playerEntity, ItemStack result, ItemStack leftInput, ItemStack rightInput, int repairCost) {
        if (!(playerEntity instanceof ServerPlayer player) || repairCost <= 0) {
            return;
        }

        perks.onAnvilEnchant(player, result, leftInput, rightInput, repairCost);
        if (!isRepairAction(result, leftInput, rightInput)) {
            return;
        }

        int level = awardSkillXp(player, SkillType.REPAIR, SkillTables.repairSkillXp(result, repairCost));
        perks.afterRepair(player, result, leftInput, level);
        if (isPassiveEquipped(player, PassiveType.REPAIR_MASTERY)
            && chancePercent(SkillTables.repairMasteryChance(level))) {
            int refundLevels = SkillTables.repairMasteryRefundLevels(level, repairCost);
            if (refundLevels > 0) {
                player.giveExperienceLevels(refundLevels);
            }
        }
    }

    public void onSmeltingResultTaken(Player playerEntity, ItemStack stack) {
        if (!(playerEntity instanceof ServerPlayer player) || stack.isEmpty()) {
            return;
        }

        int level = awardSkillXp(player, SkillType.SMELTING, SkillTables.smeltingSkillXp(stack));
        perks.vanillaXpBoost(player, stack.getCount(), level);
        int bonusItems = 0;
        if (isPassiveEquipped(player, PassiveType.SECOND_SMELT)) {
            for (int i = 0; i < stack.getCount(); i++) {
                if (chancePercent(SkillTables.smeltingSecondSmeltChance(level))) {
                    bonusItems++;
                }
            }
        }

        if (bonusItems > 0) {
            ItemStack bonus = stack.copy();
            bonus.setCount(bonusItems);
            giveOrDrop(player, bonus);
        }
    }

    private void handleMiningBreak(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        int level = awardSkillXp(player, SkillType.MINING, SkillTables.miningSkillXp(state.getBlock()));
        boolean active = activeAbilities.isActive(player, AbilityType.SUPER_BREAKER);
        double doubleDropChance = isPassiveEquipped(player, PassiveType.MINING_DOUBLE_DROPS) || active
            ? mcmmoDoubleDropChance(level)
            : 0.0;
        if (active) {
            doubleDropChance = Math.min(100.0, doubleDropChance * 3.0);
        }
        boolean doubleProc = level >= 1 && chancePercent(doubleDropChance);

        if (doubleProc && shouldApplyMiningBonusDrop(player, state, tool)) {
            dropBonusCopies(world, player, pos, state, blockEntity, tool, active ? 2 : 1);
        }

        if (activeAbilities.isActive(player, AbilityType.WIDE_BREAKER)) {
            breakArea(world, player, pos, state, SkillType.MINING);
        }
    }

    /**
     * Wide Breaker / Earthmover: also breaks the 8 blocks around the mined one, on the plane the player faces.
     * Each block goes through the player's game mode so protection mods can refuse it, and is handled as mined
     * by the skill (XP, drops) without starting another 3x3.
     */
    private void breakArea(ServerLevel world, ServerPlayer player, BlockPos center, BlockState centerState, SkillType skill) {
        if (breakingArea) {
            return;
        }
        breakingArea = true;
        try {
            Direction.Axis axis = Math.abs(player.getXRot()) > 50.0F ? Direction.Axis.Y : player.getDirection().getAxis();
            float centerHardness = centerState.getDestroySpeed(world, center);
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) {
                        continue;
                    }
                    BlockPos target = switch (axis) {
                        case Y -> center.offset(a, 0, b);
                        case X -> center.offset(0, a, b);
                        case Z -> center.offset(a, b, 0);
                    };
                    BlockState targetState = world.getBlockState(target);
                    float hardness = targetState.getDestroySpeed(world, target);
                    boolean matches = skill == SkillType.MINING
                        ? SkillTables.miningSkillXp(targetState.getBlock()) > 0 || targetState.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                        : SkillTables.excavationSkillXp(targetState.getBlock()) > 0;
                    if (targetState.isAir() || !matches || hardness < 0.0F || hardness > Math.max(centerHardness, 3.0F) + 2.0F) {
                        continue;
                    }
                    ItemStack tool = player.getMainHandItem();
                    if (skill == SkillType.MINING ? !isPickaxe(tool) : !isShovel(tool)) {
                        break;
                    }
                    BlockEntity targetBlockEntity = world.getBlockEntity(target);
                    boolean playerPlaced = isPlayerPlaced(world, target);
                    ignoreNextBreak(world, target);
                    if (!player.gameMode.destroyBlock(target)) {
                        unignoreBreak(world, target);
                        continue;
                    }
                    if (playerPlaced) {
                        consumePlayerPlaced(world, target);
                        continue;
                    }
                    if (skill == SkillType.MINING) {
                        if (SkillTables.miningSkillXp(targetState.getBlock()) > 0) {
                            handleMiningBreak(world, player, target, targetState, targetBlockEntity, tool);
                        }
                        if (activeAbilities.isActive(player, AbilityType.FLUX_MINING)) {
                            perks.fluxSmelt(world, player, target, targetState);
                        }
                    } else {
                        handleExcavationBreak(world, player, target, targetState, targetBlockEntity, tool);
                    }
                }
            }
        } finally {
            breakingArea = false;
        }
    }

    private void handleWoodcuttingBreak(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        int level = awardSkillXp(player, SkillType.WOODCUTTING, SkillTables.woodcuttingSkillXp(state.getBlock()));
        boolean harvestProc = isPassiveEquipped(player, PassiveType.HARVEST_LUMBER)
            && level >= 1
            && chancePercent(mcmmoDoubleDropChance(level));

        if (harvestProc) {
            dropBonusCopies(world, player, pos, state, blockEntity, tool, 1);
        }

        if (activeAbilities.isActive(player, AbilityType.TREE_FELLER)) {
            fellConnectedTree(world, player, pos);
        }
    }

    private void handleExcavationBreak(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        int baseXp = SkillTables.excavationSkillXp(state.getBlock());
        int level = awardSkillXp(player, SkillType.EXCAVATION, baseXp);
        boolean active = activeAbilities.isActive(player, AbilityType.GIGA_DRILL_BREAKER);
        boolean archaeology = isPassiveEquipped(player, PassiveType.ARCHAEOLOGY);
        int rollCount = active ? 3 : 1;

        for (int i = 1; i < rollCount; i++) {
            awardSkillXp(player, SkillType.EXCAVATION, baseXp);
        }

        if (archaeology || active) {
            rollExcavationTreasures(world, player, pos, state.getBlock(), level, rollCount);
        }

        if (activeAbilities.isActive(player, AbilityType.EARTHMOVER)) {
            breakArea(world, player, pos, state, SkillType.EXCAVATION);
        }
    }

    private void handleHerbalismBreak(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        int level = awardSkillXp(player, SkillType.HERBALISM, SkillTables.herbalismSkillXp(state.getBlock()));
        boolean greenTerra = activeAbilities.isActive(player, AbilityType.GREEN_TERRA);
        boolean greenThumb = isPassiveEquipped(player, PassiveType.GREEN_THUMB)
            && chancePercent(SkillTables.herbalismGreenThumbChance(level));
        boolean autoReplant = canAutoReplant(state) && (greenTerra || greenThumb);
        boolean doubleDrops = greenTerra
            || (isPassiveEquipped(player, PassiveType.DOUBLE_DROPS)
                && chancePercent(SkillTables.herbalismDoubleDropsChance(level)));

        if (doubleDrops) {
            dropBonusCopies(world, player, pos, state, blockEntity, tool, 1);
        }

        boolean freeReplant = greenTerra
            || (isPassiveEquipped(player, PassiveType.GREEN_THUMB)
                && chancePercent(SkillTables.herbalismFreeReplantChance(level)));
        if (autoReplant && (freeReplant || consumeReplantItem(player, state))) {
            BlockState replantedState = SkillTables.greenThumbReplantedState(state, level, world.random);
            if (replantedState != null) {
                markHerbalismReplant(world, pos);
                world.setBlock(pos, replantedState, 3);
            }
        }
    }

    private void rollExcavationTreasures(ServerLevel world, ServerPlayer player, BlockPos pos, Block block, int level, int rollCount) {
        int archaeologyRank = SkillTables.archaeologyRank(level);

        for (int roll = 0; roll < rollCount; roll++) {
            for (SkillTables.ExcavationTreasure treasure : SkillTables.EXCAVATION_TREASURES) {
                if (!treasure.canDropFrom(block, level)) {
                    continue;
                }

                if (world.random.nextDouble() * 100.0 >= treasure.chancePercent()) {
                    continue;
                }

                Block.popResource(world, pos, new ItemStack(treasure.item(), treasure.amount()));
                awardSkillXp(player, SkillType.EXCAVATION, treasure.skillXp());

                if (archaeologyRank > 0 && world.random.nextDouble() * 100.0 < archaeologyRank * 2.0) {
                    ExperienceOrb.award(world, pos.getCenter(), archaeologyRank);
                }
            }
        }
    }

    private void fellConnectedTree(ServerLevel world, ServerPlayer player, BlockPos origin) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin);
        int processed = 0;
        int attempted = 0;

        while (!queue.isEmpty() && processed < TREE_FELLER_THRESHOLD && attempted < TREE_FELLER_THRESHOLD) {
            BlockPos current = queue.removeFirst();

            if (current.equals(origin)) {
                queueConnectedWoodNeighbors(world, current, visited, queue);
                continue;
            }

            BlockState targetState = world.getBlockState(current);
            if (SkillTables.woodcuttingSkillXp(targetState.getBlock()) <= 0 || isPlayerPlaced(world, current)) {
                continue;
            }

            attempted++;
            BlockEntity targetBlockEntity = world.getBlockEntity(current);
            ignoreNextBreak(world, current);
            // Break through the player's game mode so Fabric/NeoForge break events fire and
            // claim/protection mods can veto it. It also applies tool damage and normal drops.
            // Our own break listener skips this position via ignoreNextBreak.
            if (!player.gameMode.destroyBlock(current)) {
                unignoreBreak(world, current);
                continue;
            }
            perks.tryReplantSapling(world, player, current, targetState, true);
            int baseXp = SkillTables.woodcuttingSkillXp(targetState.getBlock());
            int reducedXp = Math.max(1, baseXp - processed * 5);
            int level = awardSkillXp(player, SkillType.WOODCUTTING, reducedXp);

            if (isPassiveEquipped(player, PassiveType.HARVEST_LUMBER)
                && level >= 1
                && chancePercent(mcmmoDoubleDropChance(level))) {
                dropBonusCopies(world, player, current, targetState, targetBlockEntity, player.getMainHandItem(), 1);
            }

            processed++;
            if (!isAxe(player.getMainHandItem())) {
                break;
            }
            queueConnectedWoodNeighbors(world, current, visited, queue);
        }
    }

    private void queueConnectedWoodNeighbors(ServerLevel world, BlockPos current, Set<BlockPos> visited, ArrayDeque<BlockPos> queue) {
        for (Direction direction : Direction.values()) {
            BlockPos next = current.relative(direction);
            if (!visited.add(next)) {
                continue;
            }

            BlockState nextState = world.getBlockState(next);
            if (SkillTables.woodcuttingSkillXp(nextState.getBlock()) <= 0 || isPlayerPlaced(world, next)) {
                continue;
            }

            queue.addLast(next);
        }
    }

    public boolean allowLivingDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) {
            return true;
        }

        if (perks.deflectsArrow(player, source)) {
            player.displayClientMessage(Messages.of("unarmed.arrow_deflect"), true);
            return false;
        }

        if (!source.is(DamageTypes.FALL)) {
            return true;
        }

        if (perks.negatesFall(player)) {
            return false;
        }

        int level = profile(player).getProgress(SkillType.ACROBATICS).level();
        double rollChance = SkillTables.acrobaticsRollChance(level) * perks.rollChanceMultiplier(player);
        if (!isPassiveEquipped(player, PassiveType.ROLL) || !chancePercent(rollChance)) {
            return true;
        }

        awardSkillXp(player, SkillType.ACROBATICS, Math.max(40.0, amount * 100.0));
        player.sendSystemMessage(Messages.of("acrobatics.roll"));
        return false;
    }

    public float modifyIncomingDamage(LivingEntity entity, DamageSource source, float amount) {
        if (amount <= 0.0F) {
            return amount;
        }

        if (entity instanceof ServerPlayer defender) {
            amount = perks.modifyDefenderDamage(defender, source, amount);
        }
        // Thorns names its wearer as the source, but it is not a hit of theirs.
        boolean thorns = source.is(DamageTypes.THORNS);
        if (!thorns) {
            amount = perks.modifyAttackDamage(entity, source, amount);
        }
        if (perks.isApplyingExtraDamage()) {
            return amount;
        }

        if (entity instanceof ServerPlayer defender
            && defender.getMainHandItem().isEmpty()
            && activeAbilities.isActive(defender, AbilityType.IRON_GUARD)) {
            return amount * 0.2F;
        }

        if (thorns || !(source.getEntity() instanceof ServerPlayer player)
            || source.getDirectEntity() != player
            || !player.getMainHandItem().isEmpty()) {
            return amount;
        }

        int level = profile(player).getProgress(SkillType.UNARMED).level();
        boolean forcedBlackFlash = activeAbilities.consumeActive(player, AbilityType.BLACK_FLASH);
        boolean randomBlackFlash = !forcedBlackFlash
            && isPassiveEquipped(player, PassiveType.FLASH_INSIGHT)
            && chancePercent(SkillTables.unarmedBlackFlashChance(level));
        if (forcedBlackFlash || randomBlackFlash) {
            spawnBlackFlashEffects(player, entity);
            return 100.0F;
        }

        return amount + (isPassiveEquipped(player, PassiveType.HEAVY_HANDS) ? (float) SkillTables.unarmedBaseDamageBonus(level) : 0.0F);
    }

    public void onLivingAfterDamage(LivingEntity entity, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked) {
        if (entity instanceof ServerPlayer player && source.is(DamageTypes.FALL) && damageTaken > 0.0F) {
            awardSkillXp(player, SkillType.ACROBATICS, SkillTables.acrobaticsSkillXp(damageTaken));
            return;
        }

        if (!(entity instanceof LivingEntity target)) {
            return;
        }

        perks.afterDamage(target, source, damageTaken, blocked);

        if (blocked || damageTaken <= 0.0F) {
            return;
        }

        if (source.getDirectEntity() instanceof AbstractArrow arrow && source.getEntity() instanceof ServerPlayer shooter) {
            if (!isCombatXpTarget(target)) {
                lastCombatHitByTarget.remove(target.getUUID());
                return;
            }
            if (!wasArcheryXpAwardedThisTick(target, shooter, arrow)) {
                handleArcheryHit(shooter, target, damageTaken, arrow);
            }
            return;
        }

        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player || !isCombatXpTarget(target)) {
            return;
        }

        SkillType combatSkill = combatSkillForHeld(player.getMainHandItem());
        if (combatSkill != null) {
            handleCombatHit(player, target, damageTaken, false, combatSkill);
            rememberCombatHit(player, target, combatSkill);
        }
    }

    public void onKilledOtherEntity(ServerLevel world, Entity entity, LivingEntity killedEntity) {
        perks.onKilled(killedEntity);
        if (!isCombatXpTarget(killedEntity)) {
            lastCombatHitByTarget.remove(killedEntity.getUUID());
            return;
        }

        DamageSource lastDamageSource = killedEntity.getLastDamageSource();
        if (lastDamageSource != null
            && lastDamageSource.getDirectEntity() instanceof AbstractArrow arrow
            && lastDamageSource.getEntity() instanceof ServerPlayer shooter) {
            lastCombatHitByTarget.remove(killedEntity.getUUID());
            if (!wasArcheryXpAwardedThisTick(killedEntity, shooter, arrow)) {
                handleArcheryHit(shooter, killedEntity, Math.max(1.0F, killedEntity.getMaxHealth() * 0.25F), arrow);
            }
            return;
        }

        if (!(entity instanceof ServerPlayer player)) {
            lastCombatHitByTarget.remove(killedEntity.getUUID());
            return;
        }

        CombatHit combatHit = lastCombatHitByTarget.remove(killedEntity.getUUID());
        SkillType combatSkill = null;
        if (combatHit != null
            && combatHit.playerId().equals(player.getUUID())
            && player.getServer() != null
            && player.getServer().getTickCount() - combatHit.tick() <= 200L) {
            combatSkill = combatHit.skillType();
        }
        if (combatSkill == null && lastDamageSource != null && lastDamageSource.getDirectEntity() == player) {
            combatSkill = combatSkillForHeld(player.getMainHandItem());
        }
        if (combatSkill != null) {
            handleCombatHit(player, killedEntity, Math.max(1.0F, killedEntity.getMaxHealth() * 0.25F), true, combatSkill);
        }
    }

    private void tryActivateAbility(ServerPlayer player) {
        ItemStack tool = player.getMainHandItem();

        if (isPickaxe(tool)) {
            activateSelectedAbilityFromUse(player, player.isShiftKeyDown() ? SkillType.SMELTING : SkillType.MINING);
            return;
        }

        if (isAxe(tool)) {
            activateSelectedAbilityFromUse(player, player.isShiftKeyDown() ? SkillType.AXES : SkillType.WOODCUTTING);
            return;
        }

        if (isShovel(tool)) {
            activateSelectedAbilityFromUse(player, SkillType.EXCAVATION);
            return;
        }

        if (isSword(tool)) {
            activateSelectedAbilityFromUse(player, SkillType.SWORDS);
            return;
        }

        if (tool.isEmpty()) {
            activateSelectedAbilityFromUse(player, player.isShiftKeyDown() ? SkillType.ACROBATICS : SkillType.UNARMED);
            return;
        }

        if (isHoe(tool)) {
            activateSelectedAbilityFromUse(player, SkillType.HERBALISM);
        }
    }

    private boolean activateSelectedAbilityFromUse(ServerPlayer player, SkillType skillType) {
        int level = profile(player).getProgress(skillType).level();
        AbilityType selected = selectedAbility(player, skillType, level);
        if (selected == null) {
            return false;
        }
        if (consumeDuplicateAbilityUse(player)) {
            return true;
        }
        if (activeAbilities.activate(player, selected, level)) {
            onAbilityActivated(player, selected, level);
        }
        return true;
    }

    /** Immediate effects of an ability that was just activated. */
    private void onAbilityActivated(ServerPlayer player, AbilityType ability, int level) {
        if (ability == AbilityType.GROWTH_PULSE) {
            activateGrowthPulse(player, level);
            return;
        }
        perks.onAbilityActivated(player, ability, level);
    }

    private boolean consumeDuplicateAbilityUse(ServerPlayer player) {
        long tick = player.getServer() == null ? 0L : player.getServer().getTickCount();
        Long previousTick = lastAbilityUseTick.put(player.getUUID(), tick);
        return previousTick != null && tick - previousTick <= 2L;
    }

    /** Tells the player when the server has turned the skill off. */
    private static boolean refuseDisabled(ServerPlayer player, SkillType skillType) {
        if (SkillConfig.isEnabled(skillType)) {
            return false;
        }
        player.sendSystemMessage(Messages.of("skill.disabled", Messages.skill(skillType)));
        return true;
    }

    public boolean selectActiveAbility(ServerPlayer player, AbilityType ability) {
        if (refuseDisabled(player, ability.skillType())) {
            return false;
        }
        PlayerSkillProfile playerProfile = profile(player);
        if (!playerProfile.isUnlocked(ability)) {
            player.sendSystemMessage(Messages.of("locked", ability.displayName()));
            return false;
        }
        playerProfile.setSelectedAbility(ability);
        save(player, playerProfile);
        player.sendSystemMessage(Messages.of("ability.selected", ability.displayName()));
        return true;
    }

    public void clearActiveAbility(ServerPlayer player, SkillType skillType) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.clearSelectedAbility(skillType);
        save(player, playerProfile);
        player.sendSystemMessage(Messages.of("ability.unequipped", Messages.skill(skillType)));
    }

    public boolean selectPassiveAbility(ServerPlayer player, PassiveType passive) {
        if (refuseDisabled(player, passive.skillType())) {
            return false;
        }
        PlayerSkillProfile playerProfile = profile(player);
        if (!playerProfile.isUnlocked(passive)) {
            player.sendSystemMessage(Messages.of("locked", passive.displayName()));
            return false;
        }

        playerProfile.setSelectedPassive(passive);
        save(player, playerProfile);
        player.sendSystemMessage(Messages.of("passive.equipped", passive.displayName()));
        return true;
    }

    /** Unequips one passive, keeping any other equipped passive of the skill. */
    public void unequipPassive(ServerPlayer player, PassiveType passive) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.unselectPassive(passive);
        save(player, playerProfile);
        player.sendSystemMessage(Messages.of("passive.unequipped", passive.displayName()));
    }

    public int passiveSlots(ServerPlayer player, SkillType skillType) {
        return profile(player).passiveSlots(skillType);
    }

    public void clearPassiveAbility(ServerPlayer player, SkillType skillType) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.clearSelectedPassive(skillType);
        save(player, playerProfile);
        player.sendSystemMessage(Messages.of("passive.unequipped", Messages.skill(skillType)));
    }

    public boolean activateSelectedAbility(ServerPlayer player, SkillType skillType) {
        int level = profile(player).getProgress(skillType).level();
        AbilityType selected = selectedAbility(player, skillType, level);
        if (selected == null || !activeAbilities.activate(player, selected, level)) {
            return false;
        }
        onAbilityActivated(player, selected, level);
        return true;
    }

    /** Personal setting: whether a level-up shows the big title. The chat message and sound stay. */
    public void setLevelUpTitle(ServerPlayer player, boolean shown) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.setLevelUpTitle(shown);
        save(player, playerProfile);
    }

    /** Type Specialist: the Pokémon type whose wins give the bonus (a Showdown id such as "fire"), or null to clear. */
    public void setTypeSpecialist(ServerPlayer player, String type) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.setTypeSpecialist(type);
        save(player, playerProfile);
    }

    private AbilityType selectedAbility(ServerPlayer player, SkillType skillType, int level) {
        if (!SkillConfig.isEnabled(skillType)) {
            return null;
        }
        PlayerSkillProfile playerProfile = profile(player);
        AbilityType saved = playerProfile.getSelectedAbility(skillType);
        return saved != null && saved.skillType() == skillType && playerProfile.isUnlocked(saved) ? saved : null;
    }

    private void activateGrowthPulse(ServerPlayer player, int level) {
        ServerLevel world = player.serverLevel();
        BlockPos center = player.blockPosition();
        int radius = SkillTables.growthPulseRadius(level);
        int maximumTargets = SkillTables.growthPulseMaxTargets(level);
        int grown = 0;

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
            if (grown >= maximumTargets) {
                break;
            }
            BlockPos target = pos.immutable();
            BlockState state = world.getBlockState(target);
            if (SkillTables.herbalismSkillXp(state.getBlock()) <= 0 || SkillTables.isHerbalismHarvestTarget(state)) {
                continue;
            }

            if (state.getBlock() instanceof BerryBlock berryBlock) {
                int attempts = 0;
                while (!SkillTables.isHerbalismHarvestTarget(world.getBlockState(target)) && attempts++ < 8) {
                    berryBlock.growHelper(world, world.random, target, world.getBlockState(target), false);
                }
                if (SkillTables.isHerbalismHarvestTarget(world.getBlockState(target))) {
                    grown++;
                }
                continue;
            }

            if (state.getBlock() instanceof HeartyGrainsBlock heartyGrains) {
                heartyGrains.grow(world, target, state, 16);
                if (SkillTables.isHerbalismHarvestTarget(world.getBlockState(target))) {
                    grown++;
                }
                continue;
            }

            BlockState mature = SkillTables.growthPulseMaturedState(state);
            if (mature != null) {
                world.setBlock(target, mature, Block.UPDATE_ALL);
                grown++;
            }
        }

        player.sendSystemMessage(Messages.of("growth_pulse", grown));
    }

    public int awardSkillXp(ServerPlayer player, SkillType skillType, double xp) {
        PlayerSkillProfile profile = profile(player);
        SkillProgress progress = profile.getProgress(skillType);
        if (!SkillConfig.isEnabled(skillType) || xp <= 0.0) {
            return progress.level();
        }
        boolean alreadyMaxLevel = progress.level() >= SkillProgress.MAX_LEVEL;
        xp *= profile.xpMultiplier(skillType);
        boolean couldPrestige = profile.canPrestige(skillType);
        int levelsGained = progress.addXp(xp);
        save(player, profile);

        if (alreadyMaxLevel && levelsGained == 0) {
            return progress.level();
        }

        sendXpProgress(player, skillType, xp, progress);

        if (levelsGained > 0) {
            playLevelUpSound(player, levelsGained);
            if (profile.showsLevelUpTitle()) {
                showLevelUpTitle(player, skillType, progress.level());
            }
            player.sendSystemMessage(Messages.of("level_up.chat", Messages.skill(skillType), progress.level()));
            if (!couldPrestige && profile.canPrestige(skillType)) {
                player.sendSystemMessage(Messages.of("prestige.available", Messages.skill(skillType)));
            }
        }

        return progress.level();
    }

    public PlayerSkillProfile getProfile(ServerPlayer player) {
        return profile(player);
    }

    public PlayerSkillProfile getProfile(MinecraftServer server, UUID playerId) {
        return SkillPersistentState.get(server).getOrCreate(playerId);
    }

    public ActiveAbilityTracker getActiveAbilities() {
        return activeAbilities;
    }

    public AbilityType getSelectedAbility(ServerPlayer player, SkillType skillType) {
        int level = profile(player).getProgress(skillType).level();
        return selectedAbility(player, skillType, level);
    }

    /** The first equipped (and unlocked) passive of the skill, or null. */
    public PassiveType getSelectedPassive(ServerPlayer player, SkillType skillType) {
        List<PassiveType> equipped = getSelectedPassives(player, skillType);
        return equipped.isEmpty() ? null : equipped.get(0);
    }

    /** Every equipped (and unlocked) passive of the skill, oldest first. */
    public List<PassiveType> getSelectedPassives(ServerPlayer player, SkillType skillType) {
        if (!SkillConfig.isEnabled(skillType)) {
            return List.of();
        }
        PlayerSkillProfile playerProfile = profile(player);
        List<PassiveType> equipped = new ArrayList<>();
        for (PassiveType passive : playerProfile.getSelectedPassives(skillType)) {
            if (playerProfile.isUnlocked(passive)) {
                equipped.add(passive);
            }
        }
        return equipped;
    }

    public boolean isPassiveEquipped(ServerPlayer player, PassiveType passive) {
        PlayerSkillProfile playerProfile = profile(player);
        return SkillConfig.isEnabled(passive.skillType()) && playerProfile.isPassiveSelected(passive) && playerProfile.isUnlocked(passive);
    }

    public boolean isUnlocked(ServerPlayer player, SkillPerk perk) {
        return profile(player).isUnlocked(perk);
    }

    /**
     * Prestiges the skill: needs Lv.100 and fewer than 20 stars. The level and its XP go back to 0, the skill gains a
     * star, and the player gets one lottery ticket for the skill while it still has locked passives or abilities
     * (no more tickets than there are perks left to draw).
     *
     * @return the result, or null when the skill cannot be prestiged
     */
    public PrestigeResult prestige(ServerPlayer player, SkillType skillType) {
        PlayerSkillProfile playerProfile = profile(player);
        if (!SkillConfig.isEnabled(skillType) || !playerProfile.canPrestige(skillType)) {
            return null;
        }

        int locked = playerProfile.lockedPerks(skillType).size();
        boolean ticket = playerProfile.getTickets(skillType) < locked;
        if (ticket) {
            playerProfile.setTickets(skillType, playerProfile.getTickets(skillType) + 1);
        }
        int stars = playerProfile.getPrestige(skillType) + 1;
        playerProfile.setPrestige(skillType, stars);
        playerProfile.getProgress(skillType).setLevel(0);
        save(player, playerProfile);

        PrestigeResult result = new PrestigeResult(skillType, stars, ticket, playerProfile.getTickets(skillType));
        PrestigeEffects.play(player, result);
        return result;
    }

    /**
     * Uses one lottery ticket of the skill: unlocks one of its still-locked passives or abilities at random.
     *
     * @return the perk unlocked, or null when there is no ticket or nothing left to unlock
     */
    public SkillPerk drawLottery(ServerPlayer player, SkillType skillType) {
        PlayerSkillProfile playerProfile = profile(player);
        int tickets = playerProfile.getTickets(skillType);
        if (tickets <= 0 || !SkillConfig.isEnabled(skillType)) {
            return null;
        }
        List<SkillPerk> candidates = playerProfile.lockedPerks(skillType);
        if (candidates.isEmpty()) {
            playerProfile.setTickets(skillType, 0);
            save(player, playerProfile);
            return null;
        }
        SkillPerk drawn = candidates.get(player.getRandom().nextInt(candidates.size()));
        playerProfile.unlock(drawn);
        playerProfile.setTickets(skillType, tickets - 1);
        save(player, playerProfile);
        return drawn;
    }

    /** Admin: sets the star count without touching levels or unlocks. */
    public void setPrestige(ServerPlayer player, SkillType skillType, int stars) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.setPrestige(skillType, stars);
        save(player, playerProfile);
    }

    /** Plays the reveal (title, sounds, firework, chat) for a perk won in the lottery. */
    public void announceLotteryWin(ServerPlayer player, SkillPerk perk) {
        PrestigeEffects.playLotteryWin(player, perk);
    }

    /** Admin: sets the number of lottery tickets for a skill. */
    public void setTickets(ServerPlayer player, SkillType skillType, int tickets) {
        PlayerSkillProfile playerProfile = profile(player);
        playerProfile.setTickets(skillType, tickets);
        save(player, playerProfile);
    }

    /** What a prestige did: the new star count, whether a lottery ticket was given, and the tickets now held. */
    public record PrestigeResult(SkillType skillType, int stars, boolean ticketGranted, int ticketsHeld) {
    }

    private void sendXpProgress(ServerPlayer player, SkillType skillType, double awardedXp, SkillProgress progress) {
        int nextLevelXp = SkillProgress.xpRequiredForNextLevel(progress.level());
        String gained = String.format("%.0f", awardedXp);
        Component message = nextLevelXp <= 0
            ? Messages.of("xp_progress.max", Messages.skill(skillType), gained, progress.level())
            : Messages.of(
                "xp_progress",
                Messages.skill(skillType),
                gained,
                progress.level(),
                String.format("%.0f", progress.xpIntoLevel()),
                nextLevelXp
            );
        player.displayClientMessage(message, true);
    }

    private void playLevelUpSound(ServerPlayer player, int levelsGained) {
        float pitch = Math.min(1.8F, 1.0F + (levelsGained - 1) * 0.08F);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, pitch);
    }

    private void showLevelUpTitle(ServerPlayer player, SkillType skillType, int level) {
        Component title = Component.translatable("message.cobblemonmmoskills.level_up.title")
            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        Component subtitle = Component.translatable(
            "message.cobblemonmmoskills.level_up.subtitle",
            Component.translatable(skillType.translationKey()),
            level
        ).withStyle(ChatFormatting.YELLOW);

        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
    }

    private void dropBonusCopies(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool, int extraCopies) {
        List<ItemStack> drops = Block.getDrops(state, world, pos, blockEntity, player, tool);
        for (int i = 0; i < extraCopies; i++) {
            for (ItemStack drop : drops) {
                Block.popResource(world, pos, drop.copy());
            }
        }
    }


    private boolean chancePercent(double percent) {
        return Math.random() * 100.0 < Math.min(100.0, Math.max(0.0, percent));
    }

    private double mcmmoDoubleDropChance(int level) {
        return SkillTables.curve(level, 50.0);
    }

    private boolean isPickaxe(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES);
    }

    private boolean isAxe(ItemStack stack) {
        return stack.is(ItemTags.AXES);
    }

    private boolean isShovel(ItemStack stack) {
        return stack.is(ItemTags.SHOVELS);
    }

    private boolean isSword(ItemStack stack) {
        return stack.is(ItemTags.SWORDS);
    }

    private boolean isHoe(ItemStack stack) {
        return stack.is(ItemTags.HOES);
    }

    private SkillType combatSkillForHeld(ItemStack stack) {
        if (isSword(stack)) {
            return SkillType.SWORDS;
        }
        if (isAxe(stack)) {
            return SkillType.AXES;
        }
        if (stack.isEmpty()) {
            return SkillType.UNARMED;
        }
        return null;
    }

    private boolean isCombatXpTarget(LivingEntity target) {
        return target.getType().getCategory() == MobCategory.MONSTER;
    }

    private PlayerSkillProfile profile(ServerPlayer player) {
        return SkillPersistentState.get(player.getServer()).getOrCreate(player.getUUID());
    }

    private void save(ServerPlayer player, PlayerSkillProfile profile) {
        SkillPersistentState persistentState = SkillPersistentState.get(player.getServer());
        persistentState.put(player.getUUID(), profile);
    }

    private boolean consumePlayerPlaced(ServerLevel world, BlockPos pos) {
        return SkillPersistentState.get(world.getServer()).consumePlayerPlaced(world, pos);
    }

    private boolean isPlayerPlaced(ServerLevel world, BlockPos pos) {
        return SkillPersistentState.get(world.getServer()).isPlayerPlaced(world, pos);
    }

    private boolean isTrackedSkillBlock(BlockState state) {
        Block block = state.getBlock();
        return SkillTables.miningSkillXp(block) > 0
            || SkillTables.woodcuttingSkillXp(block) > 0
            || SkillTables.excavationSkillXp(block) > 0
            || SkillTables.herbalismSkillXp(block) > 0;
    }

    /**
     * Blocks whose player placement must not grant XP when broken. Replantable crops
     * (wheat, carrots, nether wart, ...) are excluded: they are always planted immature
     * and only yield Herbalism XP once grown, so marking them would block XP for every
     * player-planted farm.
     */
    private boolean isPlacementTrackedBlock(BlockState state) {
        if (SkillTables.herbalismSkillXp(state.getBlock()) > 0 && canAutoReplant(state)) {
            return false;
        }
        return isTrackedSkillBlock(state) || PerkEffects.isForageBlock(state);
    }

    private boolean shouldApplyMiningBonusDrop(ServerPlayer player, BlockState state, ItemStack tool) {
        return !SkillTables.isOreBlock(state.getBlock()) || !hasSilkTouch(player, tool);
    }

    private boolean hasSilkTouch(ServerPlayer player, ItemStack tool) {
        var enchantments = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.SILK_TOUCH), tool) > 0;
    }

    private void ignoreNextBreak(ServerLevel world, BlockPos pos) {
        ignoredBreaks.put(key(world, pos), (long) world.getServer().getTickCount());
    }

    private void unignoreBreak(ServerLevel world, BlockPos pos) {
        ignoredBreaks.remove(key(world, pos));
    }

    private boolean consumeIgnoredBreak(ServerLevel world, BlockPos pos) {
        return ignoredBreaks.remove(key(world, pos)) != null;
    }

    private String key(ServerLevel world, BlockPos pos) {
        return world.dimension().location() + ":" + pos.asLong();
    }

    private void cleanupIgnoredBreaks(MinecraftServer server) {
        long oldestKeptTick = server.getTickCount() - 20L;
        ignoredBreaks.entrySet().removeIf(entry -> entry.getValue() < oldestKeptTick);
    }

    private void handleCombatHit(ServerPlayer player, LivingEntity target, float damageTaken, boolean kill, SkillType skillType) {
        switch (skillType) {
            case SWORDS -> handleSwordHit(player, target, damageTaken, kill);
            case AXES -> handleAxesHit(player, target, damageTaken, kill);
            case UNARMED -> handleUnarmedHit(player, target, damageTaken, kill);
            default -> {
            }
        }
    }

    private void rememberCombatHit(ServerPlayer player, LivingEntity target, SkillType skillType) {
        MinecraftServer server = player.getServer();
        if (server != null) {
            lastCombatHitByTarget.put(target.getUUID(), new CombatHit(player.getUUID(), skillType, server.getTickCount()));
        }
    }

    private void handleSwordHit(ServerPlayer player, LivingEntity target, float damageTaken, boolean kill) {
        int level = awardSkillXp(player, SkillType.SWORDS, SkillTables.swordsSkillXp(damageTaken, kill));
        boolean active = activeAbilities.isActive(player, AbilityType.SERRATED_STRIKES);
        if (!active && !isPassiveEquipped(player, PassiveType.BLEED)) {
            return;
        }
        double bleedChance = active ? 100.0 : SkillTables.swordsBleedChance(level);

        if (chancePercent(bleedChance)) {
            int duration = SkillTables.swordsBleedSeconds(level) * 20;
            int amplifier = active ? 1 : 0;
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, duration, amplifier, true, true, true));
        }
    }

    private void handleAxesHit(ServerPlayer player, LivingEntity target, float damageTaken, boolean kill) {
        int level = awardSkillXp(player, SkillType.AXES, SkillTables.axesSkillXp(damageTaken, kill));
        boolean active = activeAbilities.isActive(player, AbilityType.SKULL_SPLITTER);
        if (!active && !isPassiveEquipped(player, PassiveType.ARMOR_IMPACT)) {
            return;
        }
        double impactChance = active ? 100.0 : SkillTables.axesArmorImpactChance(level);

        if (chancePercent(impactChance)) {
            target.addEffect(new MobEffectInstance(
                MobEffects.WEAKNESS,
                SkillTables.axesArmorImpactSeconds(level) * 20,
                active ? 1 : 0,
                true,
                true,
                true
            ));
        }
    }

    private void handleUnarmedHit(ServerPlayer player, LivingEntity target, float damageTaken, boolean kill) {
        int level = awardSkillXp(player, SkillType.UNARMED, SkillTables.unarmedSkillXp(damageTaken, kill));
        boolean active = activeAbilities.isActive(player, AbilityType.BERSERK);
        if (!active && !isPassiveEquipped(player, PassiveType.IRON_ARM)) {
            return;
        }
        double ironArmChance = active ? 100.0 : SkillTables.unarmedIronArmChance(level);

        if (chancePercent(ironArmChance)) {
            target.knockback(active ? 1.4 : 0.9, player.getX() - target.getX(), player.getZ() - target.getZ());
        }
    }

    private void spawnBlackFlashEffects(ServerPlayer player, LivingEntity target) {
        if (target.level() instanceof ServerLevel world) {
            double centerX = target.getX();
            double centerY = target.getY() + target.getBbHeight() * 0.55;
            double centerZ = target.getZ();
            DustParticleOptions blackSpark = new DustParticleOptions(new Vector3f(0.02F, 0.02F, 0.025F), 1.4F);
            DustParticleOptions redSpark = new DustParticleOptions(new Vector3f(0.85F, 0.05F, 0.08F), 1.1F);
            var random = world.getRandom();

            // Impact burst.
            world.sendParticles(ParticleTypes.FLASH, centerX, centerY, centerZ, 2, 0.1, 0.1, 0.1, 0.0);
            world.sendParticles(ParticleTypes.ELECTRIC_SPARK, centerX, centerY, centerZ, 140, 0.9, 0.8, 0.9, 0.35);
            world.sendParticles(blackSpark, centerX, centerY, centerZ, 60, 0.7, 0.6, 0.7, 0.06);
            world.sendParticles(redSpark, centerX, centerY, centerZ, 36, 0.7, 0.6, 0.7, 0.06);
            world.sendParticles(ParticleTypes.SMOKE, centerX, centerY, centerZ, 24, 0.55, 0.45, 0.55, 0.035);

            // Jagged bolts striking down onto the target.
            for (int bolt = 0; bolt < 3; bolt++) {
                double topX = centerX + (random.nextDouble() - 0.5) * 3.0;
                double topY = centerY + 5.0 + random.nextDouble() * 2.0;
                double topZ = centerZ + (random.nextDouble() - 0.5) * 3.0;
                drawBolt(world, topX, topY, topZ, centerX, centerY, centerZ, 14, 0.45, blackSpark, redSpark);
            }
            // Arcs crawling outward along the ground.
            for (int arc = 0; arc < 4; arc++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double length = 1.8 + random.nextDouble() * 1.4;
                drawBolt(world, centerX, target.getY() + 0.15, centerZ,
                    centerX + Math.cos(angle) * length, target.getY() + 0.1, centerZ + Math.sin(angle) * length,
                    7, 0.25, blackSpark, redSpark);
            }
            // Arc from the fist to the target.
            drawBolt(world, player.getX(), player.getY() + player.getEyeHeight() * 0.72, player.getZ(),
                centerX, centerY, centerZ, 10, 0.3, blackSpark, redSpark);

            world.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.2F, 0.8F);
            world.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.9F, 0.65F);
        }
        applyBlackFlashBuff(player);
        player.sendSystemMessage(Messages.of("black_flash"));
    }

    /** Buff after a Black Flash lands: like eating a golden apple, for five minutes. */
    static void applyBlackFlashBuff(ServerPlayer player) {
        int duration = 5 * 60 * 20;
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duration, 0));
    }

    private static void drawBolt(ServerLevel world, double fromX, double fromY, double fromZ,
                                 double toX, double toY, double toZ, int segments, double jitter,
                                 DustParticleOptions dark, DustParticleOptions red) {
        var random = world.getRandom();
        double prevX = fromX;
        double prevY = fromY;
        double prevZ = fromZ;
        for (int i = 1; i <= segments; i++) {
            double progress = (double) i / segments;
            double spread = i == segments ? 0.0 : jitter;
            double x = fromX + (toX - fromX) * progress + (random.nextDouble() - 0.5) * 2.0 * spread;
            double y = fromY + (toY - fromY) * progress + (random.nextDouble() - 0.5) * spread;
            double z = fromZ + (toZ - fromZ) * progress + (random.nextDouble() - 0.5) * 2.0 * spread;
            for (int step = 0; step < 4; step++) {
                double t = step / 4.0;
                double px = prevX + (x - prevX) * t;
                double py = prevY + (y - prevY) * t;
                double pz = prevZ + (z - prevZ) * t;
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 2, 0.02, 0.02, 0.02, 0.01);
                world.sendParticles(step % 2 == 0 ? dark : red, px, py, pz, 1, 0.01, 0.01, 0.01, 0.0);
            }
            prevX = x;
            prevY = y;
            prevZ = z;
        }
        world.sendParticles(ParticleTypes.END_ROD, toX, toY, toZ, 4, 0.1, 0.1, 0.1, 0.05);
    }

    private void handleArcheryHit(ServerPlayer player, LivingEntity target, float damageTaken, Entity projectile) {
        double distance = player.distanceTo(target);
        int level = awardSkillXp(player, SkillType.ARCHERY, SkillTables.archerySkillXp(damageTaken, distance));
        markArcheryXpAwarded(target, player, projectile);

        if (isPassiveEquipped(player, PassiveType.DAZE) && chancePercent(SkillTables.archeryDazeChance(level))) {
            target.addEffect(new MobEffectInstance(
                MobEffects.MOVEMENT_SLOWDOWN,
                SkillTables.archeryDazeSeconds(level) * 20,
                0,
                true,
                true,
                true
            ));
        }
    }

    private void syncFishingProgress(ServerPlayer player) {
        int currentFishCaught = player.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT));
        Integer previous = lastFishCaughtStat.put(player.getUUID(), currentFishCaught);
        if (previous == null || currentFishCaught <= previous) {
            return;
        }

        int delta = currentFishCaught - previous;
        int level = awardSkillXp(player, SkillType.FISHING, SkillTables.fishingSkillXp(delta));

        if (isPassiveEquipped(player, PassiveType.TREASURE_HUNTER)
            && chancePercent(SkillTables.fishingTreasureHunterChance(level) * perks.treasureChanceMultiplier(player))) {
            SkillTables.FishingTreasure treasure = randomFishingTreasure(player.serverLevel());
            if (treasure != null) {
                Block.popResource(player.serverLevel(), player.blockPosition(), new ItemStack(treasure.item(), treasure.amount()));
                player.sendSystemMessage(Messages.of("fishing.treasure", treasure.item().getDescription()));
            }
        }
    }

    private SkillTables.FishingTreasure randomFishingTreasure(ServerLevel world) {
        double totalWeight = 0.0;
        for (SkillTables.FishingTreasure treasure : SkillTables.FISHING_TREASURES) {
            totalWeight += treasure.chanceWeight();
        }

        double roll = world.random.nextDouble() * totalWeight;
        double cursor = 0.0;

        for (SkillTables.FishingTreasure treasure : SkillTables.FISHING_TREASURES) {
            cursor += treasure.chanceWeight();
            if (roll <= cursor) {
                return treasure;
            }
        }

        return SkillTables.FISHING_TREASURES.isEmpty() ? null : SkillTables.FISHING_TREASURES.getFirst();
    }

    private void markArcheryXpAwarded(LivingEntity target, ServerPlayer shooter, Entity projectile) {
        MinecraftServer server = target.level().getServer();
        if (server != null) {
            lastArcheryXpAwardTickByHit.put(archeryHitKey(target, shooter, projectile), (long) server.getTickCount());
        }
    }

    private boolean wasArcheryXpAwardedThisTick(LivingEntity target, ServerPlayer shooter, Entity projectile) {
        MinecraftServer server = target.level().getServer();
        if (server == null) {
            return false;
        }
        return lastArcheryXpAwardTickByHit.getOrDefault(archeryHitKey(target, shooter, projectile), Long.MIN_VALUE) == server.getTickCount();
    }

    private ArcheryHitKey archeryHitKey(LivingEntity target, ServerPlayer shooter, Entity projectile) {
        return new ArcheryHitKey(target.getUUID(), shooter.getUUID(), projectile.getUUID());
    }

    private void cleanupArcheryHitAwards(MinecraftServer server) {
        long oldestKeptTick = server.getTickCount() - 20L;
        lastArcheryXpAwardTickByHit.entrySet().removeIf(entry -> entry.getValue() < oldestKeptTick);
    }

    private void cleanupCombatHitAwards(MinecraftServer server) {
        long oldestKeptTick = server.getTickCount() - 200L;
        lastCombatHitByTarget.entrySet().removeIf(entry -> entry.getValue().tick() < oldestKeptTick);
    }

    private boolean canAutoReplant(BlockState state) {
        return SkillTables.replantedState(state) != null;
    }

    private void markHerbalismReplant(ServerLevel world, BlockPos pos) {
        herbalismReplants.add(key(world, pos));
    }

    private void cleanupHerbalismReplant(ServerLevel world, BlockPos pos) {
        herbalismReplants.remove(key(world, pos));
    }

    private boolean consumeReplantItem(ServerPlayer player, BlockState harvestedState) {
        if (player.getAbilities().instabuild) {
            return true;
        }

        ItemStack required = replantItem(harvestedState);
        if (required.isEmpty()) {
            return false;
        }

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!ItemStack.isSameItem(stack, required)) {
                continue;
            }

            stack.shrink(1);
            return true;
        }

        return false;
    }

    private ItemStack replantItem(BlockState harvestedState) {
        Block block = harvestedState.getBlock();
        if (block == Blocks.WHEAT) {
            return new ItemStack(Items.WHEAT_SEEDS);
        }
        if (block == Blocks.CARROTS) {
            return new ItemStack(Items.CARROT);
        }
        if (block == Blocks.POTATOES) {
            return new ItemStack(Items.POTATO);
        }
        if (block == Blocks.BEETROOTS) {
            return new ItemStack(Items.BEETROOT_SEEDS);
        }
        if (block == Blocks.NETHER_WART) {
            return new ItemStack(Items.NETHER_WART);
        }
        if (block == Blocks.COCOA) {
            return new ItemStack(Items.COCOA_BEANS);
        }
        if (block == Blocks.SWEET_BERRY_BUSH) {
            return new ItemStack(Items.SWEET_BERRIES);
        }
        return cobblemonReplantItem(block);
    }

    private ItemStack cobblemonReplantItem(Block block) {
        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
        if (!blockId.startsWith("cobblemon:")) {
            return ItemStack.EMPTY;
        }

        String path = blockId.substring("cobblemon:".length());
        String itemId;
        if (path.endsWith("_berry")) {
            itemId = blockId;
        } else if (path.endsWith("_mint")) {
            itemId = "cobblemon:" + path + "_seeds";
        } else {
            itemId = switch (blockId) {
                case "cobblemon:medicinal_leek", "cobblemon:bugwort", "cobblemon:revival_herb" -> blockId;
                case "cobblemon:galarica_nut_bush" -> "cobblemon:galarica_nuts";
                default -> "";
            };
        }

        if (itemId.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId)));
    }

    private boolean isRepairAction(ItemStack result, ItemStack leftInput, ItemStack rightInput) {
        if (result.isEmpty() || leftInput.isEmpty() || rightInput.isEmpty() || !result.isDamageableItem()) {
            return false;
        }

        if (leftInput.getDamageValue() > result.getDamageValue()) {
            return true;
        }

        return leftInput.getItem().isValidRepairItem(leftInput, rightInput) || leftInput.is(rightInput.getItem());
    }

    private boolean isBrewedPotionStack(ItemStack stack) {
        if (stack.isEmpty() || (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION))) {
            return false;
        }

        PotionContents potionContents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        return potionContents.potion().isPresent();
    }

    private boolean consumeAlchemyBrewResult(ServerPlayer player, ServerLevel world, BlockPos pos, int slot, ItemStack stack) {
        String markerId = alchemyMarkerId(stack);
        if (markerId == null) {
            return false;
        }

        if (!isAlchemyMarkerValidFor(world, pos, slot, stack)) {
            removeAlchemyMarker(stack, markerId);
            clearAlchemyMarkerFromPlayer(player, markerId);
            return false;
        }

        removeAlchemyMarker(stack, markerId);
        clearAlchemyMarkerFromPlayer(player, markerId);
        return true;
    }

    private boolean isAlchemyMarkerValidFor(ServerLevel world, BlockPos pos, int slot, ItemStack stack) {
        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = customData.copyTag();
        if (!tag.contains(ALCHEMY_BREWED_DIMENSION, Tag.TAG_STRING)
            || !tag.contains(ALCHEMY_BREWED_POS, Tag.TAG_LONG)
            || !tag.contains(ALCHEMY_BREWED_SLOT, Tag.TAG_INT)) {
            return false;
        }

        return tag.getString(ALCHEMY_BREWED_DIMENSION).equals(world.dimension().location().toString())
            && tag.getLong(ALCHEMY_BREWED_POS) == pos.asLong()
            && tag.getInt(ALCHEMY_BREWED_SLOT) == slot;
    }

    private String alchemyMarkerId(ItemStack stack) {
        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!customData.contains(ALCHEMY_BREWED_MARKER)) {
            return null;
        }

        CompoundTag tag = customData.copyTag();
        if (tag.contains(ALCHEMY_BREWED_MARKER, Tag.TAG_STRING)) {
            String markerId = tag.getString(ALCHEMY_BREWED_MARKER);
            return markerId.isEmpty() ? null : markerId;
        }
        return tag.getBoolean(ALCHEMY_BREWED_MARKER) ? LEGACY_ALCHEMY_BREWED_MARKER : null;
    }

    private ItemStack markedStackOf(ServerPlayer player, String markerId, ItemStack fallback) {
        if (markerId != null) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (markerId.equals(alchemyMarkerId(stack))) {
                    return stack;
                }
            }
        }
        return fallback;
    }

    private void clearAlchemyMarkerFromPlayer(ServerPlayer player, String markerId) {
        boolean changed = removeAlchemyMarker(player.containerMenu.getCarried(), markerId);
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            changed |= removeAlchemyMarker(player.getInventory().getItem(slot), markerId);
        }
        if (changed) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }

    public boolean clearAlchemyBrewMarker(ItemStack stack) {
        String markerId = alchemyMarkerId(stack);
        if (markerId == null) {
            return false;
        }

        return removeAlchemyMarker(stack, markerId);
    }

    public boolean clearAlchemyBrewMarkers(Container container) {
        boolean changed = false;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            changed |= clearAlchemyBrewMarker(container.getItem(slot));
        }
        if (changed) {
            container.setChanged();
        }
        return changed;
    }

    private boolean removeAlchemyMarker(ItemStack stack, String markerId) {
        String stackMarkerId = alchemyMarkerId(stack);
        if (stackMarkerId == null || !stackMarkerId.equals(markerId)) {
            return false;
        }

        CustomData customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = customData.copyTag();
        tag.remove(ALCHEMY_BREWED_MARKER);
        tag.remove(ALCHEMY_BREWED_DIMENSION);
        tag.remove(ALCHEMY_BREWED_POS);
        tag.remove(ALCHEMY_BREWED_SLOT);
        tag.remove(ALCHEMY_BREWED_TICK);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return true;
    }

    private void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private void cleanupStalePlayerPlacedMarkers(MinecraftServer server) {
        long tick = server.getTickCount();
        if (tick - lastPlayerPlacedCleanupTick < 200L) {
            return;
        }
        lastPlayerPlacedCleanupTick = tick;

        SkillPersistentState persistentState = SkillPersistentState.get(server);
        Set<String> staleKeys = new HashSet<>();
        for (String blockKey : persistentState.playerPlacedBlockKeys()) {
            int separator = blockKey.lastIndexOf(':');
            if (separator < 0 || separator >= blockKey.length() - 1) {
                staleKeys.add(blockKey);
                continue;
            }

            ServerLevel level = server.getLevel(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.ResourceLocation.parse(blockKey.substring(0, separator))
            ));
            if (level == null) {
                continue;
            }

            BlockPos pos;
            try {
                pos = BlockPos.of(Long.parseLong(blockKey.substring(separator + 1)));
            } catch (NumberFormatException ignored) {
                staleKeys.add(blockKey);
                continue;
            }

            // getBlockState would synchronously load unloaded chunks; only check loaded ones.
            if (!level.isLoaded(pos)) {
                continue;
            }

            BlockState markedState = level.getBlockState(pos);
            // A block still being moved by a piston sits here as moving_piston for a few ticks.
            if (markedState.is(Blocks.MOVING_PISTON)) {
                continue;
            }

            if (!isPlacementTrackedBlock(markedState)) {
                staleKeys.add(blockKey);
            }
        }

        if (!staleKeys.isEmpty()) {
            persistentState.removePlayerPlaced(staleKeys);
        }
    }

    private void flushPendingConfirmedBreaks(MinecraftServer server) {
        if (pendingConfirmedBreaks.isEmpty()) {
            return;
        }
        // Handling a break can break more blocks (Tree Feller, Wide Breaker), which adds to the set again. So take the
        // current batch out first: anything added meanwhile waits for the next tick.
        List<PendingConfirmedBreak> batch = new ArrayList<>(pendingConfirmedBreaks);
        pendingConfirmedBreaks.clear();
        for (PendingConfirmedBreak pending : batch) {
            ServerLevel level = server.getLevel(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.ResourceLocation.parse(pending.dimension())
            ));
            ServerPlayer player = server.getPlayerList().getPlayer(pending.playerId());
            if (level == null || player == null) {
                continue;
            }

            BlockPos pos = BlockPos.of(pending.posLong());
            if (!level.getBlockState(pos).equals(pending.state())) {
                onBlockBroken(level, player, pos, pending.state(), pending.blockEntity());
            } else if (pending.remainingTicks() > 1) {
                pendingConfirmedBreaks.add(new PendingConfirmedBreak(
                    pending.dimension(),
                    pending.posLong(),
                    pending.playerId(),
                    pending.state(),
                    pending.blockEntity(),
                    pending.remainingTicks() - 1
                ));
            }
        }
    }

    private void flushPendingRightClickHarvests(MinecraftServer server) {
        Set<String> handledHarvestPositions = new HashSet<>();
        pendingRightClickHarvests.removeIf(pending -> {
            ServerLevel level = server.getLevel(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.ResourceLocation.parse(pending.dimension())
            ));
            ServerPlayer player = server.getPlayerList().getPlayer(pending.playerId());
            if (level == null || player == null) {
                return true;
            }

            BlockState currentState = level.getBlockState(BlockPos.of(pending.posLong()));
            if (SkillTables.wasRightClickHarvested(pending.beforeState(), currentState)) {
                if (!handledHarvestPositions.add(pending.dimension() + ":" + pending.posLong())) {
                    return true;
                }

                int levelValue = awardSkillXp(player, SkillType.HERBALISM, SkillTables.herbalismSkillXp(pending.beforeState().getBlock()));
                boolean bonus = activeAbilities.isActive(player, AbilityType.GREEN_TERRA)
                    || (isPassiveEquipped(player, PassiveType.DOUBLE_DROPS)
                        && chancePercent(SkillTables.herbalismDoubleDropsChance(levelValue)));
                if (bonus) {
                    ItemStack extra = replantItem(pending.beforeState());
                    if (!extra.isEmpty()) {
                        giveOrDrop(player, extra);
                    }
                }
                return true;
            }

            return pending.remainingTicks() <= 1;
        });

        Set<PendingRightClickHarvest> delayed = new HashSet<>();
        for (PendingRightClickHarvest pending : pendingRightClickHarvests) {
            delayed.add(new PendingRightClickHarvest(
                pending.dimension(),
                pending.posLong(),
                pending.playerId(),
                pending.beforeState(),
                pending.remainingTicks() - 1
            ));
        }
        pendingRightClickHarvests.clear();
        pendingRightClickHarvests.addAll(delayed);
    }

    private record PendingConfirmedBreak(String dimension, long posLong, UUID playerId, BlockState state, BlockEntity blockEntity, int remainingTicks) {
    }

    private record PendingRightClickHarvest(String dimension, long posLong, UUID playerId, BlockState beforeState, int remainingTicks) {
    }

    private record CombatHit(UUID playerId, SkillType skillType, long tick) {
    }

    private record ArcheryHitKey(UUID targetId, UUID shooterId, UUID projectileId) {
    }
}
