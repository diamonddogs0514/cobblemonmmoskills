package jp.foxhound.cobblemonmmoskills.skill;

import com.cobblemon.mod.common.entity.fishing.PokeRodFishingBobberEntity;
import com.cobblemon.mod.common.api.riding.stats.RidingStat;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jp.foxhound.cobblemonmmoskills.mixin.BrewingStandBlockEntityAccessor;
import jp.foxhound.cobblemonmmoskills.mixin.EnchantmentMenuAccessor;
import jp.foxhound.cobblemonmmoskills.mixin.FishingHookAccessor;
import jp.foxhound.cobblemonmmoskills.mixin.PlayerEnchantmentSeedAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Effects of the passives and abilities added in 3.0.0 that work on vanilla Minecraft. {@link SkillManager} calls in
 * from its platform hooks; Cobblemon-side perks live in the Kotlin integration classes.
 */
public final class PerkEffects {
    private static final List<String> FOSSILS = List.of(
        "helix_fossil", "dome_fossil", "old_amber_fossil", "root_fossil", "claw_fossil", "skull_fossil",
        "armor_fossil", "cover_fossil", "plume_fossil", "jaw_fossil", "sail_fossil",
        "fossilized_bird", "fossilized_fish", "fossilized_drake", "fossilized_dino"
    );
    private static final List<String> APRICORNS = List.of(
        "red_apricorn", "yellow_apricorn", "green_apricorn", "blue_apricorn", "pink_apricorn", "black_apricorn", "white_apricorn"
    );
    private static final List<String> FORAGE = List.of(
        "oran_berry", "pecha_berry", "cheri_berry", "chesto_berry", "rawst_berry", "aspear_berry", "persim_berry",
        "red_mint_seeds", "blue_mint_seeds", "cyan_mint_seeds", "pink_mint_seeds", "green_mint_seeds", "white_mint_seeds"
    );
    private static final String EXTENDED_MARKER = "cobblemonmmoskills_extended";
    private static final long CATALYST_MEMORY_TICKS = 20L * 60L * 10L;

    private final SkillManager manager;
    private final Map<UUID, int[]> lumberjackRhythm = new HashMap<>();
    private final Map<UUID, int[]> comboStacks = new HashMap<>();
    private final Map<UUID, List<ItemStack>> retrievableArrows = new HashMap<>();
    private final Map<UUID, Long> retrievableArrowTicks = new HashMap<>();
    private final Map<String, CatalystStand> catalystStands = new HashMap<>();
    private final List<PendingFlux> pendingFlux = new ArrayList<>();
    private final Map<UUID, Double> lureProgress = new HashMap<>();
    private final Map<UUID, RideState> rides = new HashMap<>();
    private final Map<UUID, Integer> lastAviateStat = new HashMap<>();
    private final Map<UUID, Double> pendingElytraBlocks = new HashMap<>();
    private final List<PendingCheck> pendingChecks = new ArrayList<>();
    private boolean applyingExtraDamage;
    private static Field pokeRodWaitCountdown;
    private static boolean pokeRodReflectionFailed;

    PerkEffects(SkillManager manager) {
        this.manager = manager;
    }

    /** Forgets everything remembered about players and the world. */
    void clear() {
        lumberjackRhythm.clear();
        comboStacks.clear();
        retrievableArrows.clear();
        retrievableArrowTicks.clear();
        catalystStands.clear();
        pendingFlux.clear();
        lureProgress.clear();
        rides.clear();
        lastAviateStat.clear();
        pendingElytraBlocks.clear();
        pendingChecks.clear();
    }

    private int level(ServerPlayer player, SkillType skill) {
        return manager.getProfile(player).getProgress(skill).level();
    }

    private boolean has(ServerPlayer player, PassiveType passive) {
        return manager.isPassiveEquipped(player, passive);
    }

    private boolean active(ServerPlayer player, AbilityType ability) {
        return manager.getActiveAbilities().isActive(player, ability);
    }

    private static boolean chance(ServerPlayer player, double percent) {
        return player.getRandom().nextDouble() * 100.0 < Math.min(100.0, Math.max(0.0, percent));
    }

    private static Item cobblemonItem(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", path));
    }

    private static String blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void popDrops(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        for (ItemStack drop : Block.getDrops(state, world, pos, blockEntity, player, tool)) {
            Block.popResource(world, pos, drop.copy());
        }
    }

    // ---- Blocks ----

    /** Runs after the skill handlers for a block a player broke (not for blocks broken by Tree Feller or 3x3). */
    void afterBlockBroken(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack tool) {
        Block block = state.getBlock();
        String id = blockId(block);

        if (tool.is(ItemTags.PICKAXES) && SkillTables.miningSkillXp(block) > 0) {
            int mining = level(player, SkillType.MINING);
            if (has(player, PassiveType.STONE_COLLECTOR)
                && id.startsWith("cobblemon:") && id.contains("stone_ore")
                && chance(player, SkillTables.stoneCollectorChance(mining))) {
                popDrops(world, player, pos, state, blockEntity, tool);
            }
            if (has(player, PassiveType.DEEP_MINER) && (pos.getY() < 0 || id.contains("deepslate"))) {
                double bonus = SkillTables.miningSkillXp(block) * SkillTables.deepMinerXpBonusPercent(mining) / 100.0;
                if (bonus >= 1.0) {
                    manager.awardSkillXp(player, SkillType.MINING, bonus);
                }
            }
        }

        if (tool.is(ItemTags.AXES) && SkillTables.woodcuttingSkillXp(block) > 0 && !state.is(BlockTags.LEAVES)) {
            tryReplantSapling(world, player, pos, state, false);
            if (has(player, PassiveType.LUMBERJACKS_RHYTHM)) {
                stepLumberjackRhythm(player);
            }
        }

        if (state.is(BlockTags.LEAVES)) {
            int woodcutting = level(player, SkillType.WOODCUTTING);
            if (has(player, PassiveType.LEAF_BLOWER) && chance(player, SkillTables.leafBlowerDropChance(woodcutting))) {
                popDrops(world, player, pos, state, blockEntity, tool);
            }
            if (has(player, PassiveType.APRICORN_KEEPER)
                && id.equals("cobblemon:apricorn_leaves")
                && chance(player, SkillTables.apricornKeeperChance(woodcutting))) {
                Item apricorn = cobblemonItem(APRICORNS.get(player.getRandom().nextInt(APRICORNS.size())));
                if (apricorn != Items.AIR) {
                    Block.popResource(world, pos, new ItemStack(apricorn));
                }
            }
        }

        if (tool.is(ItemTags.SHOVELS) && SkillTables.excavationSkillXp(block) > 0) {
            int excavation = level(player, SkillType.EXCAVATION);
            if (has(player, PassiveType.FOSSIL_HUNTER) && chance(player, SkillTables.fossilHunterChance(excavation))) {
                int variety = SkillTables.fossilHunterVariety(excavation, FOSSILS.size());
                Item fossil = cobblemonItem(FOSSILS.get(player.getRandom().nextInt(variety)));
                if (fossil != Items.AIR) {
                    Block.popResource(world, pos, new ItemStack(fossil));
                    player.sendSystemMessage(Messages.of("excavation.fossil", fossil.getDescription()));
                }
            }
            if (has(player, PassiveType.CLAY_SPECIALIST)
                && (block == Blocks.CLAY || block == Blocks.MUD || block == Blocks.MUDDY_MANGROVE_ROOTS)
                && chance(player, SkillTables.claySpecialistChance(excavation))) {
                popDrops(world, player, pos, state, blockEntity, tool);
            }
        }

        int herbalism = -1;
        if (has(player, PassiveType.MINT_MASTER) && isMintLike(id)) {
            herbalism = level(player, SkillType.HERBALISM);
            if (chance(player, SkillTables.mintMasterChance(herbalism))) {
                popDrops(world, player, pos, state, blockEntity, tool);
            }
        }
        if (has(player, PassiveType.FORAGER) && isForageBlock(state)) {
            herbalism = herbalism >= 0 ? herbalism : level(player, SkillType.HERBALISM);
            if (chance(player, SkillTables.foragerChance(herbalism))) {
                Item found = cobblemonItem(FORAGE.get(player.getRandom().nextInt(FORAGE.size())));
                if (found != Items.AIR) {
                    Block.popResource(world, pos, new ItemStack(found));
                    manager.awardSkillXp(player, SkillType.HERBALISM, 10.0);
                }
            }
        }

        if (tool.is(ItemTags.PICKAXES) && active(player, AbilityType.FLUX_MINING)) {
            fluxSmelt(world, player, pos, state);
        }
    }

    private static boolean isMintLike(String id) {
        return id.startsWith("cobblemon:") && (id.endsWith("_mint")
            || id.equals("cobblemon:medicinal_leek")
            || id.equals("cobblemon:bugwort")
            || id.equals("cobblemon:revival_herb")
            || id.equals("cobblemon:vivichoke"));
    }

    static boolean isForageBlock(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.SHORT_GRASS || block == Blocks.TALL_GRASS || block == Blocks.FERN
            || block == Blocks.LARGE_FERN || state.is(BlockTags.FLOWERS);
    }

    /** Forester: replants a sapling where a log stood on dirt. Tree Feller always replants. */
    void tryReplantSapling(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState logState, boolean fromTreeFeller) {
        if (!has(player, PassiveType.FORESTER) || !world.getBlockState(pos).isAir()
            || !world.getBlockState(pos.below()).is(BlockTags.DIRT)) {
            return;
        }
        boolean treeFeller = fromTreeFeller || active(player, AbilityType.TREE_FELLER);
        if (!treeFeller && !chance(player, SkillTables.foresterChance(level(player, SkillType.WOODCUTTING)))) {
            return;
        }
        ResourceLocation logId = BuiltInRegistries.BLOCK.getKey(logState.getBlock());
        String path = logId.getPath();
        if (path.startsWith("stripped_")) {
            path = path.substring("stripped_".length());
        }
        String saplingPath = path.equals("mangrove_log") ? "mangrove_propagule"
            : path.replace("_log", "_sapling").replace("_wood", "_sapling");
        Block sapling = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(logId.getNamespace(), saplingPath));
        if (sapling == Blocks.AIR || sapling == logState.getBlock()) {
            return;
        }
        BlockState saplingState = sapling.defaultBlockState();
        if (saplingState.canSurvive(world, pos)) {
            world.setBlock(pos, saplingState, Block.UPDATE_ALL);
        }
    }

    private void stepLumberjackRhythm(ServerPlayer player) {
        int tick = player.getServer() == null ? 0 : player.getServer().getTickCount();
        int[] rhythm = lumberjackRhythm.computeIfAbsent(player.getUUID(), ignored -> new int[] {0, 0});
        rhythm[0] = tick - rhythm[1] <= 60 ? rhythm[0] + 1 : 1;
        rhythm[1] = tick;
        int maxHaste = SkillTables.lumberjackMaxHaste(level(player, SkillType.WOODCUTTING));
        int amplifier = Math.min(maxHaste - 1, rhythm[0] / 4);
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, amplifier, true, false, true));
    }

    /**
     * Flux Mining: turns the drops of an ore that just broke into their smelted form. The drops are looked for a tick
     * later, because on Fabric the break event fires before the block has dropped its items.
     */
    void fluxSmelt(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state) {
        if (!SkillTables.isOreBlock(state.getBlock()) && state.getBlock() != Blocks.ANCIENT_DEBRIS) {
            return;
        }
        pendingFlux.add(new PendingFlux(world, player.getUUID(), pos.immutable(), world.getServer().getTickCount()));
    }

    private void flushPendingFlux(MinecraftServer server, int tick) {
        if (pendingFlux.isEmpty()) {
            return;
        }
        List<PendingFlux> due = new ArrayList<>();
        pendingFlux.removeIf(flux -> {
            if (flux.queuedTick() >= tick) {
                return false;
            }
            due.add(flux);
            return true;
        });
        Set<UUID> smelted = new HashSet<>();
        for (PendingFlux flux : due) {
            ServerPlayer player = server.getPlayerList().getPlayer(flux.playerId());
            if (player != null) {
                smeltDropsAt(flux.world(), player, flux.pos(), smelted);
            }
        }
    }

    private void smeltDropsAt(ServerLevel world, ServerPlayer player, BlockPos pos, Set<UUID> smelted) {
        // Drops spawn inside the broken block's space; a tight box keeps neighbouring blocks' drops out.
        for (ItemEntity itemEntity : world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.25))) {
            if (itemEntity.tickCount > 5 || !smelted.add(itemEntity.getUUID())) {
                continue;
            }
            ItemStack stack = itemEntity.getItem();
            Optional<ItemStack> result = world.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), world)
                .map(recipe -> recipe.value().getResultItem(world.registryAccess()));
            if (result.isEmpty() || result.get().isEmpty()) {
                continue;
            }
            ItemStack output = result.get().copyWithCount(stack.getCount() * result.get().getCount());
            itemEntity.setItem(output);
            manager.awardSkillXp(player, SkillType.SMELTING, SkillTables.smeltingSkillXp(output));
            world.sendParticles(ParticleTypes.FLAME, itemEntity.getX(), itemEntity.getY() + 0.2, itemEntity.getZ(), 6, 0.15, 0.15, 0.15, 0.01);
        }
    }

    private record PendingFlux(ServerLevel world, UUID playerId, BlockPos pos, int queuedTick) {
    }

    /** Leaf Blower: leaves break at the first hit of an axe. */
    boolean tryLeafBlower(ServerLevel world, ServerPlayer player, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!has(player, PassiveType.LEAF_BLOWER) || !player.getMainHandItem().is(ItemTags.AXES)
            || !SkillTables.isLeafBlowerTarget(state)) {
            return false;
        }
        return player.gameMode.destroyBlock(pos);
    }

    /** Right-clicks that may finish an XP action a tick later (stripping, composting, brushing). */
    void onUseBlock(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state) {
        ItemStack held = player.getMainHandItem();
        String id = blockId(state.getBlock());
        if (held.is(ItemTags.AXES) && SkillTables.woodcuttingSkillXp(state.getBlock()) > 0
            && !id.contains("stripped_") && !state.is(BlockTags.LEAVES)) {
            pendingChecks.add(new PendingCheck(world, pos, player.getUUID(), state, CheckKind.STRIP, 2));
        } else if (state.getBlock() == Blocks.COMPOSTER && ComposterBlock.COMPOSTABLES.containsKey(held.getItem())) {
            pendingChecks.add(new PendingCheck(world, pos, player.getUUID(), state, CheckKind.COMPOST, 2));
        } else if (held.is(Items.BRUSH)
            && (state.getBlock() == Blocks.SUSPICIOUS_SAND || state.getBlock() == Blocks.SUSPICIOUS_GRAVEL)) {
            pendingChecks.add(new PendingCheck(world, pos, player.getUUID(), state, CheckKind.BRUSH, 20 * 15));
        }

        if (state.getBlock() == Blocks.BREWING_STAND && has(player, PassiveType.CATALYST)) {
            catalystStands.put(
                world.dimension().location() + ":" + pos.asLong(),
                new CatalystStand(world.dimension().location().toString(), pos.immutable(), player.getUUID(), world.getServer().getTickCount())
            );
        }
    }

    private void flushPendingChecks(MinecraftServer server) {
        Iterator<PendingCheck> iterator = pendingChecks.iterator();
        while (iterator.hasNext()) {
            PendingCheck check = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(check.playerId());
            ServerLevel world = player == null ? null : player.serverLevel();
            if (player == null || world == null || !world.dimension().location().toString().equals(check.dimension())) {
                iterator.remove();
                continue;
            }
            BlockState now = world.getBlockState(check.pos());
            boolean done = switch (check.kind()) {
                case STRIP -> now.getBlock() != check.before().getBlock() && blockId(now.getBlock()).contains("stripped_");
                case COMPOST -> now.getBlock() == Blocks.COMPOSTER && check.before().hasProperty(ComposterBlock.LEVEL)
                    && now.getValue(ComposterBlock.LEVEL) > check.before().getValue(ComposterBlock.LEVEL);
                case BRUSH -> now.is(check.before().is(Blocks.SUSPICIOUS_SAND) ? Blocks.SAND : Blocks.GRAVEL);
            };
            if (done) {
                switch (check.kind()) {
                    case STRIP -> manager.awardSkillXp(player, SkillType.WOODCUTTING, 30.0);
                    case COMPOST -> manager.awardSkillXp(player, SkillType.HERBALISM, 10.0);
                    case BRUSH -> manager.awardSkillXp(player, SkillType.EXCAVATION, 300.0);
                }
                iterator.remove();
            } else if (check.ticksLeft() <= 1) {
                iterator.remove();
            } else {
                check.ticksLeft--;
            }
        }
    }

    // ---- Combat ----

    /** True while a perk deals its own extra damage (counters, sweeps, Whirlwind). */
    boolean isApplyingExtraDamage() {
        return applyingExtraDamage;
    }

    /** Damage changes on the defending player's side: Dodge, Counter Attack, Counter Stance. */
    float modifyDefenderDamage(ServerPlayer defender, DamageSource source, float amount) {
        if (applyingExtraDamage || !(source.getEntity() instanceof LivingEntity attacker) || attacker == defender) {
            return amount;
        }
        if (has(defender, PassiveType.DODGE) && chance(defender, SkillTables.dodgeChance(level(defender, SkillType.ACROBATICS)))) {
            amount *= 0.5F;
            defender.displayClientMessage(Messages.of("acrobatics.dodge"), true);
        }
        if (defender.getMainHandItem().is(ItemTags.SWORDS) && has(defender, PassiveType.COUNTER_ATTACK)
            && chance(defender, SkillTables.counterAttackChance(level(defender, SkillType.SWORDS)))) {
            hitBack(defender, attacker, amount * 0.5F);
        }
        if (defender.getMainHandItem().isEmpty() && active(defender, AbilityType.COUNTER_STANCE)) {
            hitBack(defender, attacker, (float) SkillTables.counterStanceDamage(level(defender, SkillType.UNARMED)));
        }
        return amount;
    }

    private void hitBack(ServerPlayer defender, LivingEntity attacker, float damage) {
        if (damage <= 0.0F || !attacker.isAlive()) {
            return;
        }
        applyingExtraDamage = true;
        try {
            attacker.hurt(defender.damageSources().thorns(defender), damage);
        } finally {
            applyingExtraDamage = false;
        }
    }

    /** Damage changes for a player's melee hit or arrow. */
    float modifyAttackDamage(LivingEntity target, DamageSource source, float amount) {
        if (applyingExtraDamage || !(source.getEntity() instanceof ServerPlayer player)) {
            return amount;
        }

        if (source.getDirectEntity() instanceof AbstractArrow && has(player, PassiveType.LONG_SHOT)) {
            double bonus = SkillTables.longShotBonusPercent(level(player, SkillType.ARCHERY), player.distanceTo(target));
            return amount * (float) (1.0 + bonus / 100.0);
        }
        if (source.getDirectEntity() != player) {
            return amount;
        }

        ItemStack held = player.getMainHandItem();
        float multiplier = 1.0F;
        float flat = 0.0F;
        if (held.is(ItemTags.SWORDS) && has(player, PassiveType.EXECUTIONER)
            && target.getHealth() <= target.getMaxHealth() * 0.3F) {
            multiplier += (float) (SkillTables.executionerBonusPercent(level(player, SkillType.SWORDS)) / 100.0);
        }
        if (held.is(ItemTags.AXES)) {
            int axes = level(player, SkillType.AXES);
            if (has(player, PassiveType.CRITICAL_EDGE) && isCriticalHit(player)) {
                multiplier += (float) (SkillTables.criticalEdgeBonusPercent(axes) / 100.0);
            }
            if (has(player, PassiveType.WOODSMANS_STRENGTH)) {
                flat += (float) SkillTables.woodsmansStrengthDamage(level(player, SkillType.WOODCUTTING));
            }
            if (has(player, PassiveType.GREATER_IMPACT) && chance(player, SkillTables.greaterImpactChance(axes))) {
                flat += (float) SkillTables.greaterImpactDamage(axes);
                target.knockback(1.5, player.getX() - target.getX(), player.getZ() - target.getZ());
            }
        }
        if (held.isEmpty() && has(player, PassiveType.COMBO)) {
            int stacks = comboStacks(player);
            multiplier += (float) (stacks * SkillTables.comboBonusPercentPerHit(level(player, SkillType.UNARMED)) / 100.0);
        }
        return amount * multiplier + flat;
    }

    private static boolean isCriticalHit(ServerPlayer player) {
        return player.fallDistance > 0.0F && !player.onGround() && !player.onClimbable() && !player.isInWater()
            && !player.isPassenger() && !player.isSprinting() && !player.hasEffect(MobEffects.BLINDNESS);
    }

    private int comboStacks(ServerPlayer player) {
        int tick = player.getServer() == null ? 0 : player.getServer().getTickCount();
        int[] combo = comboStacks.computeIfAbsent(player.getUUID(), ignored -> new int[] {0, 0});
        int stacks = tick - combo[1] <= 40 ? combo[0] : 0;
        combo[0] = Math.min(5, stacks + 1);
        combo[1] = tick;
        return stacks;
    }

    /** Arrow Deflect: an unarmed player may knock an arrow away. */
    boolean deflectsArrow(ServerPlayer player, DamageSource source) {
        return source.getDirectEntity() instanceof AbstractArrow
            && player.getMainHandItem().isEmpty()
            && has(player, PassiveType.ARROW_DEFLECT)
            && chance(player, SkillTables.arrowDeflectChance(level(player, SkillType.UNARMED)));
    }

    /** Leap: no fall damage while active. */
    boolean negatesFall(ServerPlayer player) {
        return active(player, AbilityType.LEAP);
    }

    /** Graceful Roll doubles the Roll chance while sneaking. */
    double rollChanceMultiplier(ServerPlayer player) {
        return player.isShiftKeyDown() && has(player, PassiveType.GRACEFUL_ROLL) ? 2.0 : 1.0;
    }

    /** Effects after a hit landed (or was blocked by a shield). */
    void afterDamage(LivingEntity target, DamageSource source, float damageTaken, boolean blocked) {
        if (applyingExtraDamage || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            // A piercing arrow flies on and can still be picked up.
            if (!blocked && arrow.pickup == AbstractArrow.Pickup.ALLOWED && arrow.getPierceLevel() == 0 && has(player, PassiveType.ARROW_RETRIEVAL)
                && chance(player, SkillTables.arrowRetrievalChance(level(player, SkillType.ARCHERY)))) {
                retrievableArrows.computeIfAbsent(target.getUUID(), ignored -> new ArrayList<>())
                    .add(arrow.getPickupItemStackOrigin().copyWithCount(1));
                retrievableArrowTicks.put(target.getUUID(), (long) player.getServer().getTickCount());
            }
            return;
        }
        if (source.getDirectEntity() != player) {
            return;
        }

        ItemStack held = player.getMainHandItem();
        if (blocked && held.is(ItemTags.AXES) && target instanceof Player defender
            && has(player, PassiveType.SHIELD_BREAKER)) {
            // The axe has already knocked the shield down, so the defender is no longer using it.
            EquipmentSlot slot = defender.getMainHandItem().getUseAnimation() == UseAnim.BLOCK ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            ItemStack shield = defender.getItemBySlot(slot);
            if (shield.getUseAnimation() != UseAnim.BLOCK) {
                return;
            }
            Item shieldItem = shield.getItem();
            shield.hurtAndBreak(SkillTables.shieldBreakerDurability(level(player, SkillType.AXES)), defender, slot);
            defender.getCooldowns().addCooldown(shieldItem, 100);
            defender.stopUsingItem();
            return;
        }
        if (blocked || damageTaken <= 0.0F) {
            return;
        }

        if (held.isEmpty() && target instanceof Mob mob && has(player, PassiveType.DISARM)
            && !mob.getMainHandItem().isEmpty()
            && chance(player, SkillTables.disarmChance(level(player, SkillType.UNARMED)))) {
            ItemStack weapon = mob.getMainHandItem().copy();
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            mob.spawnAtLocation(weapon);
            player.displayClientMessage(Messages.of("unarmed.disarm"), true);
        }

        if (held.is(ItemTags.SWORDS) && has(player, PassiveType.SWEEPING_MASTERY)) {
            float sweep = damageTaken * (float) (SkillTables.sweepingMasteryPercent(level(player, SkillType.SWORDS)) / 100.0);
            hitAround(player, target, 2.5, sweep);
        }
    }

    private void hitAround(ServerPlayer player, Entity center, double radius, float damage) {
        if (damage <= 0.0F) {
            return;
        }
        applyingExtraDamage = true;
        try {
            for (LivingEntity nearby : player.serverLevel().getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(radius))) {
                if (nearby == player || nearby == center || !(nearby instanceof Enemy) || !nearby.isAlive()) {
                    continue;
                }
                nearby.hurt(player.damageSources().playerAttack(player), damage);
            }
        } finally {
            applyingExtraDamage = false;
        }
    }

    /** Arrow Retrieval: arrows that stuck in a target drop when it dies. */
    void onKilled(LivingEntity killed) {
        List<ItemStack> arrows = retrievableArrows.remove(killed.getUUID());
        retrievableArrowTicks.remove(killed.getUUID());
        if (arrows != null) {
            for (ItemStack arrow : arrows) {
                killed.spawnAtLocation(arrow);
            }
        }
    }

    // ---- Instant abilities ----

    /** Runs right after an ability was activated. */
    void onAbilityActivated(ServerPlayer player, AbilityType ability, int level) {
        switch (ability) {
            case WHIRLWIND -> {
                float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * SkillTables.whirlwindDamageMultiplier(level));
                hitAround(player, player, 4.0, damage);
                player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1.0, player.getZ(), 12, 2.0, 0.3, 2.0, 0.0);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.8F);
            }
            case FIELD_REPAIR -> {
                double percent = SkillTables.fieldRepairPercent(level);
                int repaired = 0;
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack stack = player.getItemBySlot(slot);
                    if (stack.isDamageableItem() && stack.isDamaged()) {
                        int amount = Math.max(1, (int) Math.round(stack.getMaxDamage() * percent / 100.0));
                        stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
                        repaired++;
                    }
                }
                player.sendSystemMessage(Messages.of("repair.field_repair", repaired, String.format("%.0f", percent)));
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
            }
            case INSIGHT -> {
                ((PlayerEnchantmentSeedAccessor) player).cobblemonmmoskills$setEnchantmentSeed(player.getRandom().nextInt());
                if (player.containerMenu instanceof EnchantmentMenu menu) {
                    EnchantmentMenuAccessor accessor = (EnchantmentMenuAccessor) menu;
                    accessor.cobblemonmmoskills$getEnchantmentSeed().set(player.getEnchantmentSeed());
                    menu.slotsChanged(accessor.cobblemonmmoskills$getEnchantSlots());
                }
                player.sendSystemMessage(Messages.of("enchanting.insight"));
            }
            default -> {
            }
        }
    }

    // ---- Crafting ----

    /** Extended Brew: longer effects on a potion the player brewed. */
    public void extendBrew(ServerPlayer player, ItemStack stack) {
        if (!has(player, PassiveType.EXTENDED_BREW)) {
            return;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (contents == null || tag.getBoolean(EXTENDED_MARKER)) {
            return;
        }
        double multiplier = 1.0 + SkillTables.extendedBrewPercent(level(player, SkillType.ALCHEMY)) / 100.0;
        List<MobEffectInstance> extended = new ArrayList<>();
        boolean changed = false;
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.getEffect().value().isInstantenous() || effect.isInfiniteDuration()) {
                extended.add(effect);
                continue;
            }
            extended.add(new MobEffectInstance(effect.getEffect(), (int) Math.round(effect.getDuration() * multiplier),
                effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            changed = true;
        }
        if (!changed) {
            return;
        }
        Component name = stack.getHoverName();
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(contents.getColor()), extended));
        if (!stack.has(DataComponents.CUSTOM_NAME)) {
            stack.set(DataComponents.ITEM_NAME, name);
        }
        tag.putBoolean(EXTENDED_MARKER, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Repair perks after an anvil repair: Super Repair and Cost Cap. */
    void afterRepair(ServerPlayer player, ItemStack result, ItemStack leftInput, int level) {
        int repaired = leftInput.getDamageValue() - result.getDamageValue();
        if (repaired > 0 && has(player, PassiveType.SUPER_REPAIR) && chance(player, SkillTables.superRepairChance(level))) {
            result.setDamageValue(Math.max(0, result.getDamageValue() - repaired));
            player.displayClientMessage(Messages.of("repair.super_repair"), true);
        }
        if (has(player, PassiveType.COST_CAP) && chance(player, SkillTables.costCapChance(level))) {
            result.set(DataComponents.REPAIR_COST, leftInput.getOrDefault(DataComponents.REPAIR_COST, 0));
        }
    }

    /**
     * Salvage: breaks down held gear at an anvil for part of its material. Gear that would return nothing is kept.
     *
     * @return true when the click was about salvaging, whether or not the gear was broken down
     */
    public boolean trySalvage(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!has(player, PassiveType.SALVAGE) || !held.isDamageableItem()) {
            return false;
        }
        ItemStack material = repairMaterial(held);
        int fullCount = materialCount(held);
        if (material.isEmpty() || fullCount <= 0) {
            return false;
        }
        double condition = 1.0 - (double) held.getDamageValue() / Math.max(1, held.getMaxDamage());
        double fraction = SkillTables.salvageReturnFraction(level(player, SkillType.REPAIR));
        int count = (int) Math.floor(fullCount * condition * fraction);
        if (count <= 0) {
            player.sendSystemMessage(Messages.of("repair.salvage_nothing", held.getHoverName()));
            return true;
        }
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        giveOrDrop(player, material.copyWithCount(count));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.sendSystemMessage(Messages.of("repair.salvage", count, material.getHoverName()));
        manager.awardSkillXp(player, SkillType.REPAIR, 50.0 + count * 25.0);
        return true;
    }

    private static ItemStack repairMaterial(ItemStack stack) {
        // Netherite gear is diamond gear plus a single ingot, so it breaks down into diamonds.
        if (stack.getItem() instanceof TieredItem tiered && tiered.getTier() == Tiers.NETHERITE
            || stack.getItem() instanceof ArmorItem armor && armor.getMaterial().is(ArmorMaterials.NETHERITE)) {
            return new ItemStack(Items.DIAMOND);
        }
        Ingredient ingredient = Ingredient.EMPTY;
        if (stack.getItem() instanceof TieredItem tiered) {
            ingredient = tiered.getTier().getRepairIngredient();
        } else if (stack.getItem() instanceof ArmorItem armor) {
            ingredient = armor.getMaterial().value().repairIngredient().get();
        }
        ItemStack[] options = ingredient.getItems();
        return options.length == 0 ? ItemStack.EMPTY : options[0].copyWithCount(1);
    }

    private static int materialCount(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return switch (armor.getType()) {
                case HELMET -> 5;
                case CHESTPLATE -> 8;
                case LEGGINGS -> 7;
                case BOOTS -> 4;
                case BODY -> 6;
            };
        }
        if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES)) {
            return 3;
        }
        if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.HOES)) {
            return 2;
        }
        if (stack.is(ItemTags.SHOVELS)) {
            return 1;
        }
        return 0;
    }

    /** Vanilla XP Boost: extra experience orbs for smelted items taken out. */
    void vanillaXpBoost(ServerPlayer player, int itemCount, int smeltingLevel) {
        if (!has(player, PassiveType.VANILLA_XP_BOOST)) {
            return;
        }
        double orbs = itemCount * 0.5 * SkillTables.vanillaXpBoostPercent(smeltingLevel) / 100.0;
        int whole = Mth.floor(orbs);
        if (player.getRandom().nextDouble() < orbs - whole) {
            whole++;
        }
        if (whole > 0) {
            ExperienceOrb.award(player.serverLevel(), player.position(), whole);
        }
    }

    /** Enchanting table: XP, Arcane Discount, Lapis Saver and Bookworm. */
    public void onEnchanted(ServerPlayer player, ItemStack enchanted, int requiredLevel, int button) {
        int levelsSpent = button + 1;
        int level = manager.awardSkillXp(player, SkillType.ENCHANTING, SkillTables.enchantingSkillXp(requiredLevel, levelsSpent));
        if (has(player, PassiveType.ARCANE_DISCOUNT) && chance(player, SkillTables.arcaneDiscountChance(level))) {
            player.giveExperienceLevels(1);
            player.displayClientMessage(Messages.of("enchanting.arcane_discount"), true);
        }
        if (has(player, PassiveType.LAPIS_SAVER) && chance(player, SkillTables.lapisSaverChance(level))) {
            giveOrDrop(player, new ItemStack(Items.LAPIS_LAZULI, levelsSpent));
        }
        if (has(player, PassiveType.BOOKWORM) && chance(player, SkillTables.bookwormChance(level))) {
            upgradeOneEnchantment(player, enchanted);
        }
    }

    private void upgradeOneEnchantment(ServerPlayer player, ItemStack stack) {
        boolean book = stack.is(Items.ENCHANTED_BOOK);
        ItemEnchantments enchantments = book
            ? stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)
            : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        List<Holder<Enchantment>> upgradable = new ArrayList<>();
        for (var entry : enchantments.entrySet()) {
            if (entry.getIntValue() < entry.getKey().value().getMaxLevel()) {
                upgradable.add(entry.getKey());
            }
        }
        if (upgradable.isEmpty()) {
            return;
        }
        Holder<Enchantment> chosen = upgradable.get(player.getRandom().nextInt(upgradable.size()));
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
        mutable.set(chosen, enchantments.getLevel(chosen) + 1);
        stack.set(book ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, mutable.toImmutable());
        player.sendSystemMessage(Messages.of("enchanting.bookworm", Enchantment.getFullname(chosen, enchantments.getLevel(chosen) + 1)));
    }

    /** Grindstone: Repair XP, and Disenchant may hand back one removed enchantment as a book. */
    public void onGrindstoneTake(ServerPlayer player, ItemStack top, ItemStack bottom) {
        List<Map.Entry<Holder<Enchantment>, Integer>> removed = new ArrayList<>();
        for (ItemStack input : new ItemStack[] {top, bottom}) {
            for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(input).entrySet()) {
                if (!entry.getKey().is(EnchantmentTags.CURSE)) {
                    removed.add(Map.entry(entry.getKey(), entry.getIntValue()));
                }
            }
        }
        if (removed.isEmpty()) {
            return;
        }
        manager.awardSkillXp(player, SkillType.REPAIR, 40.0 * removed.size());
        if (!has(player, PassiveType.DISENCHANT)
            || !chance(player, SkillTables.disenchantChance(level(player, SkillType.ENCHANTING)))) {
            return;
        }
        Map.Entry<Holder<Enchantment>, Integer> chosen = removed.get(player.getRandom().nextInt(removed.size()));
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        stored.set(chosen.getKey(), chosen.getValue());
        book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
        giveOrDrop(player, book);
        player.sendSystemMessage(Messages.of("enchanting.disenchant", Enchantment.getFullname(chosen.getKey(), chosen.getValue())));
    }

    /** Anvil merges that add enchantments from a book give Enchanting XP. */
    public void onAnvilEnchant(ServerPlayer player, ItemStack result, ItemStack leftInput, ItemStack rightInput, int cost) {
        if (!rightInput.is(Items.ENCHANTED_BOOK) || cost <= 0) {
            return;
        }
        int before = EnchantmentHelper.getEnchantmentsForCrafting(leftInput).size();
        int after = EnchantmentHelper.getEnchantmentsForCrafting(result).size();
        boolean levelledUp = !EnchantmentHelper.getEnchantmentsForCrafting(result).equals(EnchantmentHelper.getEnchantmentsForCrafting(leftInput));
        if (after > before || levelledUp) {
            manager.awardSkillXp(player, SkillType.ENCHANTING, SkillTables.enchantingAnvilSkillXp(cost));
        }
    }

    /** Ball Crafter: an extra Poké Ball when crafting balls. */
    public void onCrafted(ServerPlayer player, ItemStack result) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(result.getItem());
        if (!id.getNamespace().equals("cobblemon") || !id.getPath().endsWith("_ball") || !has(player, PassiveType.BALL_CRAFTER)) {
            return;
        }
        if (chance(player, SkillTables.ballCrafterChance(level(player, SkillType.CAPTURE)))) {
            giveOrDrop(player, result.copyWithCount(1));
        }
    }

    // ---- Tick ----

    void tick(MinecraftServer server) {
        flushPendingChecks(server);
        int tick = server.getTickCount();
        flushPendingFlux(server, tick);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (active(player, AbilityType.LEAP)) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 10, 1, true, false, false));
            }
            if (active(player, AbilityType.BLADE_DANCE)) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 10, 2, true, false, false));
            }
            if (tick % 20 == 0) {
                if (has(player, PassiveType.DEEP_MINER) && player.getY() < 0.0 && player.getMainHandItem().is(ItemTags.PICKAXES)) {
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 30, 0, true, false, true));
                }
                if (active(player, AbilityType.VEIN_SENSE)) {
                    veinSense(player);
                }
                trackElytra(player);
            }
            speedUpFishing(player);
            if (active(player, AbilityType.RAPID_BREW)) {
                rapidBrew(player);
            }
            tickRiding(player);
        }

        tickCatalystStands(server, tick);
        if (tick % 200 == 0) {
            retrievableArrowTicks.entrySet().removeIf(entry -> {
                boolean stale = tick - entry.getValue() > 6000L;
                if (stale) {
                    retrievableArrows.remove(entry.getKey());
                }
                return stale;
            });
            lumberjackRhythm.entrySet().removeIf(entry -> tick - entry.getValue()[1] > 200);
            comboStacks.entrySet().removeIf(entry -> tick - entry.getValue()[1] > 200);
        }
    }

    private void veinSense(ServerPlayer player) {
        ServerLevel world = player.serverLevel();
        int radius = SkillTables.veinSenseRadius(level(player, SkillType.MINING));
        BlockPos center = player.blockPosition();
        BlockPos nearest = null;
        Block nearestBlock = null;
        double nearestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            BlockState state = world.getBlockState(pos);
            if (!SkillTables.isOreBlock(state.getBlock()) && state.getBlock() != Blocks.ANCIENT_DEBRIS) {
                continue;
            }
            world.sendParticles(player, ParticleTypes.WAX_ON, true, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.0);
            double distance = pos.distSqr(center);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = pos.immutable();
                nearestBlock = state.getBlock();
            }
        }
        if (nearest == null) {
            player.displayClientMessage(Messages.of("mining.vein_sense.none"), true);
            return;
        }
        int dy = nearest.getY() - center.getY();
        Direction horizontal = Direction.getNearest(nearest.getX() - center.getX(), 0, nearest.getZ() - center.getZ());
        player.displayClientMessage(Messages.of(
            "mining.vein_sense",
            nearestBlock.getName(),
            String.format("%.0f", Math.sqrt(nearestDistance)),
            Component.translatable("message.cobblemonmmoskills.direction." + horizontal.getName()),
            dy
        ), true);
    }

    private void trackElytra(ServerPlayer player) {
        int aviated = player.getStats().getValue(Stats.CUSTOM.get(Stats.AVIATE_ONE_CM));
        Integer previous = lastAviateStat.put(player.getUUID(), aviated);
        if (previous == null || aviated <= previous) {
            return;
        }
        double blocks = pendingElytraBlocks.getOrDefault(player.getUUID(), 0.0) + (aviated - previous) / 100.0;
        if (blocks >= 20.0) {
            manager.awardSkillXp(player, SkillType.ACROBATICS, SkillTables.elytraSkillXp(blocks));
            blocks = 0.0;
        }
        pendingElytraBlocks.put(player.getUUID(), blocks);
    }

    /** Lure Master and Feeding Frenzy shorten the wait for a bite, for vanilla rods and Poké Rods. */
    private void speedUpFishing(ServerPlayer player) {
        FishingHook hook = player.fishing;
        if (hook == null) {
            return;
        }
        boolean frenzy = active(player, AbilityType.FEEDING_FRENZY);
        boolean lureMaster = has(player, PassiveType.LURE_MASTER);
        if (!frenzy && !lureMaster) {
            return;
        }

        int extra = 0;
        if (lureMaster) {
            double progress = lureProgress.getOrDefault(player.getUUID(), 0.0)
                + SkillTables.lureMasterSpeed(level(player, SkillType.FISHING));
            extra = (int) progress;
            lureProgress.put(player.getUUID(), progress - extra);
        }

        if (hook instanceof PokeRodFishingBobberEntity bobber) {
            Field field = pokeRodWaitField();
            if (field == null) {
                return;
            }
            try {
                int wait = field.getInt(bobber);
                if (wait > 1) {
                    int next = frenzy ? Math.min(wait - extra, 20) : wait - extra;
                    field.setInt(bobber, Math.max(1, next));
                }
            } catch (IllegalAccessException ignored) {
                // Leave the bobber as it is.
            }
            return;
        }

        FishingHookAccessor accessor = (FishingHookAccessor) hook;
        int wait = accessor.cobblemonmmoskills$getTimeUntilLured();
        if (wait > 1) {
            int next = frenzy ? Math.min(wait - extra, 20) : wait - extra;
            accessor.cobblemonmmoskills$setTimeUntilLured(Math.max(1, next));
        }
    }

    private static Field pokeRodWaitField() {
        if (pokeRodWaitCountdown == null && !pokeRodReflectionFailed) {
            try {
                pokeRodWaitCountdown = PokeRodFishingBobberEntity.class.getDeclaredField("waitCountdown");
                pokeRodWaitCountdown.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException error) {
                pokeRodReflectionFailed = true;
            }
        }
        return pokeRodWaitCountdown;
    }

    /** Feeding Frenzy doubles the Treasure Hunter chance. */
    double treasureChanceMultiplier(ServerPlayer player) {
        return active(player, AbilityType.FEEDING_FRENZY) ? 2.0 : 1.0;
    }

    private void rapidBrew(ServerPlayer player) {
        ServerLevel world = player.serverLevel();
        ChunkPos center = player.chunkPosition();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk chunk = world.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof BrewingStandBlockEntity stand
                        && stand.getBlockPos().distSqr(player.blockPosition()) <= 64.0) {
                        speedBrew(stand, 3);
                    }
                }
            }
        }
    }

    private static void speedBrew(BrewingStandBlockEntity stand, int extraTicks) {
        BrewingStandBlockEntityAccessor accessor = (BrewingStandBlockEntityAccessor) stand;
        int brewTime = accessor.cobblemonmmoskills$getBrewTime();
        if (brewTime > 1) {
            accessor.cobblemonmmoskills$setBrewTime(Math.max(1, brewTime - extraTicks));
        }
    }

    private void tickCatalystStands(MinecraftServer server, int tick) {
        Iterator<Map.Entry<String, CatalystStand>> iterator = catalystStands.entrySet().iterator();
        while (iterator.hasNext()) {
            CatalystStand stand = iterator.next().getValue();
            ServerPlayer owner = server.getPlayerList().getPlayer(stand.playerId());
            if (owner == null || !jp.foxhound.cobblemonmmoskills.config.SkillConfig.isEnabled(SkillType.ALCHEMY) || tick - stand.openedTick() > CATALYST_MEMORY_TICKS) {
                iterator.remove();
                continue;
            }
            ServerLevel world = owner.serverLevel();
            if (!world.dimension().location().toString().equals(stand.dimension()) || !world.isLoaded(stand.pos())) {
                continue;
            }
            if (!(world.getBlockEntity(stand.pos()) instanceof BrewingStandBlockEntity brewingStand)) {
                iterator.remove();
                continue;
            }
            stand.progress += SkillTables.catalystSpeed(level(owner, SkillType.ALCHEMY));
            int extra = (int) stand.progress;
            if (extra > 0) {
                stand.progress -= extra;
                speedBrew(brewingStand, extra);
            }
        }
    }

    // ---- Riding ----

    private void tickRiding(ServerPlayer player) {
        if (!(player.getVehicle() instanceof PokemonEntity mount) || mount.getControllingPassenger() != player) {
            stopRiding(rides.remove(player.getUUID()));
            return;
        }
        RideState ride = rides.get(player.getUUID());
        if (ride == null || ride.mount != mount) {
            stopRiding(ride);
            ride = new RideState(mount, player.position());
            rides.put(player.getUUID(), ride);
        }

        Vec3 now = player.position();
        double moved = Math.min(20.0, now.distanceTo(ride.lastPosition));
        ride.lastPosition = now;
        if (moved > 0.05) {
            ride.pendingBlocks += moved;
            ride.bondBlocks += moved;
            if (ride.pendingBlocks >= 10.0) {
                manager.awardSkillXp(player, SkillType.RIDING, SkillTables.ridingSkillXp(ride.pendingBlocks));
                ride.pendingBlocks = 0.0;
            }
            if (has(player, PassiveType.RIDERS_BOND)
                && ride.bondBlocks >= SkillTables.ridersBondBlocksPerFriendship(level(player, SkillType.RIDING))) {
                ride.bondBlocks = 0.0;
                mount.getPokemon().incrementFriendship(1, true);
            }
        }

        // Cobblemon drains stamina on the rider's client, so the server steers it through synced entity data:
        // RIDE_STAMINA == -1 makes Cobblemon hold stamina full, and RIDE_BOOSTS raises the STAMINA ride stat.
        var data = mount.getEntityData();
        long tick = player.server.getTickCount();
        boolean endless = active(player, AbilityType.ENDLESS_RIDE);
        boolean refill = false;
        if (!endless && has(player, PassiveType.QUICK_RECOVERY)) {
            int interval = (int) Math.round(SkillTables.quickRecoverySeconds(level(player, SkillType.RIDING)) * 20.0);
            if (ride.nextRefillTick < 0L) {
                ride.nextRefillTick = tick + interval;
            } else if (tick >= ride.nextRefillTick) {
                ride.refillUntilTick = tick + 3L;
                ride.nextRefillTick = tick + interval;
            }
            refill = tick < ride.refillUntilTick;
        }
        float current = data.get(PokemonEntity.getRIDE_STAMINA());
        // Stamina that is already infinite (server config, another mod) is not ours to end.
        boolean infinite = (endless || refill) && (ride.forcedInfinite || current != -1.0F);
        if (infinite) {
            if (!ride.forcedInfinite) {
                ride.forcedInfinite = true;
                ride.storedStamina = current;
            }
            if (current != -1.0F) {
                data.set(PokemonEntity.getRIDE_STAMINA(), -1.0F);
            }
        } else if (ride.forcedInfinite) {
            ride.forcedInfinite = false;
            data.set(PokemonEntity.getRIDE_STAMINA(), ride.storedStamina);
        }

        Map<RidingStat, Float> base = mount.getPokemon().getRideBoosts();
        if (has(player, PassiveType.STAMINA_SAVER)) {
            Map<RidingStat, Float> boosted = new HashMap<>(base);
            float extra = (float) SkillTables.staminaSaverBoost(level(player, SkillType.RIDING));
            boosted.merge(RidingStat.STAMINA, extra, Float::sum);
            if (!boosted.equals(data.get(PokemonEntity.getRIDE_BOOSTS()))) {
                data.set(PokemonEntity.getRIDE_BOOSTS(), boosted);
            }
        }
    }

    /** Ends the infinite stamina a perk was holding, so it is not taken for the mount's own on the next ride. */
    private static void stopRiding(RideState ride) {
        if (ride != null && ride.forcedInfinite && !ride.mount.isRemoved()) {
            ride.mount.getEntityData().set(PokemonEntity.getRIDE_STAMINA(), ride.storedStamina);
        }
    }

    private enum CheckKind { STRIP, COMPOST, BRUSH }

    private static final class PendingCheck {
        private final String dimension;
        private final BlockPos pos;
        private final UUID playerId;
        private final BlockState before;
        private final CheckKind kind;
        private int ticksLeft;

        PendingCheck(ServerLevel world, BlockPos pos, UUID playerId, BlockState before, CheckKind kind, int ticksLeft) {
            this.dimension = world.dimension().location().toString();
            this.pos = pos.immutable();
            this.playerId = playerId;
            this.before = before;
            this.kind = kind;
            this.ticksLeft = ticksLeft;
        }

        String dimension() { return dimension; }
        BlockPos pos() { return pos; }
        UUID playerId() { return playerId; }
        BlockState before() { return before; }
        CheckKind kind() { return kind; }
        int ticksLeft() { return ticksLeft; }
    }

    private static final class CatalystStand {
        private final String dimension;
        private final BlockPos pos;
        private final UUID playerId;
        private final long openedTick;
        private double progress;

        CatalystStand(String dimension, BlockPos pos, UUID playerId, long openedTick) {
            this.dimension = dimension;
            this.pos = pos;
            this.playerId = playerId;
            this.openedTick = openedTick;
        }

        String dimension() { return dimension; }
        BlockPos pos() { return pos; }
        UUID playerId() { return playerId; }
        long openedTick() { return openedTick; }
    }

    private static final class RideState {
        private final PokemonEntity mount;
        private Vec3 lastPosition;
        private double pendingBlocks;
        private double bondBlocks;
        private boolean forcedInfinite;
        private float storedStamina = 1.0F;
        private long nextRefillTick = -1L;
        private long refillUntilTick;

        RideState(PokemonEntity mount, Vec3 start) {
            this.mount = mount;
            this.lastPosition = start;
        }
    }
}
