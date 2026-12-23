package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.berry.BerryHarvestEvent
import com.cobblemon.mod.common.api.events.farming.ApricornHarvestEvent
import jp.foxhound.cobblemonmmoskills.skill.AbilityType
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block

object CobblemonHerbalismEvents {
    private const val NATIVE_HARVEST_GUARD_TICKS = 2L
    private var registered = false
    private val recentNativeHarvests = mutableMapOf<String, Long>()

    /** Tick times from another server mean nothing on this one. */
    @JvmStatic
    fun clear() = recentNativeHarvests.clear()

    @JvmStatic
    fun register() {
        if (registered) return
        registered = true

        CobblemonEvents.BERRY_HARVEST.subscribe(Priority.LOWEST, ::onBerryHarvest)
        CobblemonEvents.APRICORN_HARVESTED.subscribe(Priority.LOWEST, ::onApricornHarvest)
    }

    private fun onBerryHarvest(event: BerryHarvestEvent) {
        val manager = SkillManager.getInstance()
        if (!claimNativeHarvest(event.player, event.world, event.pos)) return

        val level = manager.awardSkillXp(event.player, SkillType.HERBALISM, harvestXp(event.world, event.pos, 35.0))
        val greenTerra = manager.activeAbilities.isActive(event.player, AbilityType.GREEN_TERRA)
        val doubleDrops = greenTerra
            || (manager.isPassiveEquipped(event.player, PassiveType.DOUBLE_DROPS)
                && roll(event.player.random.nextDouble(), SkillTables.herbalismDoubleDropsChance(level)))

        if (doubleDrops) {
            val naturalDrops = event.drops.map(ItemStack::copy)
            event.drops.addAll(naturalDrops)
        }
    }

    private fun onApricornHarvest(event: ApricornHarvestEvent) {
        val manager = SkillManager.getInstance()
        if (!claimNativeHarvest(event.player, event.world, event.pos)) return

        val level = manager.awardSkillXp(event.player, SkillType.HERBALISM, harvestXp(event.world, event.pos, 30.0))
        val greenTerra = manager.activeAbilities.isActive(event.player, AbilityType.GREEN_TERRA)
        val doubleDrops = greenTerra
            || (manager.isPassiveEquipped(event.player, PassiveType.DOUBLE_DROPS)
                && roll(event.player.random.nextDouble(), SkillTables.herbalismDoubleDropsChance(level)))

        if (doubleDrops) {
            Block.popResource(event.world, event.pos, ItemStack(event.apricorn.item()))
        }
    }

    private fun harvestXp(world: Level, pos: BlockPos, fallback: Double): Double {
        val xp = SkillTables.herbalismSkillXp(world.getBlockState(pos).block)
        return if (xp > 0.0) xp else fallback
    }

    private fun roll(randomValue: Double, chancePercent: Double): Boolean =
        randomValue * 100.0 < chancePercent.coerceIn(0.0, 100.0)

    private fun claimNativeHarvest(player: ServerPlayer, world: Level, pos: BlockPos): Boolean {
        val currentTick = player.server.tickCount.toLong()
        recentNativeHarvests.entries.removeIf { currentTick - it.value > NATIVE_HARVEST_GUARD_TICKS }

        val key = "${player.uuid}:${world.dimension().location()}:${pos.asLong()}"
        val previousTick = recentNativeHarvests[key]
        if (previousTick != null && currentTick - previousTick <= NATIVE_HARVEST_GUARD_TICKS) {
            return false
        }

        recentNativeHarvests[key] = currentTick
        return true
    }
}
