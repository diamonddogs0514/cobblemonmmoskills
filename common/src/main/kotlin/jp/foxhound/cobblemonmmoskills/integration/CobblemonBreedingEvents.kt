package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.pokemon.CollectEggEvent
import com.cobblemon.mod.common.api.events.pokemon.HatchEggEvent
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.pokemon.IVs
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import java.util.UUID
import net.minecraft.network.chat.Component

object CobblemonBreedingEvents {
    private const val HATCH_POST_GUARD_TICKS = 20L * 60L
    private var registered = false
    private val appliedHatchEggPost = mutableMapOf<UUID, Long>()

    @JvmStatic
    fun register() {
        if (registered) {
            return
        }
        registered = true

        CobblemonEvents.COLLECT_EGG.subscribe(Priority.LOWEST, ::onCollectEgg)
        CobblemonEvents.HATCH_EGG_POST.subscribe(Priority.LOWEST, ::onHatchEggPost)
    }

    private fun onCollectEgg(event: CollectEggEvent) {
        SkillManager.getInstance().awardSkillXp(
            event.player,
            SkillType.BREEDING,
            SkillTables.breedingSkillXpFromEggCollected()
        )
    }

    private fun onHatchEggPost(event: HatchEggEvent.Post) {
        val currentTick = event.player.server.tickCount.toLong()
        if (!claimHatchEggPost(event.pokemon.uuid, currentTick)) return

        val manager = SkillManager.getInstance()
        applyHatchFriendshipBonus(manager, event)

        val level = manager.awardSkillXp(
            event.player,
            SkillType.BREEDING,
            SkillTables.breedingSkillXpFromEggHatched(event.pokemon.species.eggCycles)
        )

        if (!manager.isPassiveEquipped(event.player, PassiveType.PERFECT_POTENTIAL)) {
            return
        }

        val chance = SkillTables.breedingPerfectPotentialChance(level)
        if (event.player.random.nextDouble() * 100.0 >= chance) {
            return
        }

        val candidates = Stats.PERMANENT.filter { stat -> (event.pokemon.ivs[stat] ?: 0) < IVs.MAX_VALUE }
        val selected = candidates.randomOrNull() ?: return
        event.pokemon.setIV(selected, IVs.MAX_VALUE)
        event.player.sendSystemMessage(Component.literal(
            "Perfect Potential raised ${selected.showdownId.uppercase()} IV to ${IVs.MAX_VALUE}."
        ))
    }

    private fun applyHatchFriendshipBonus(manager: SkillManager, event: HatchEggEvent.Post) {
        val passive = when {
            manager.isPassiveEquipped(event.player, PassiveType.NURTURING) -> PassiveType.NURTURING
            manager.isPassiveEquipped(event.player, PassiveType.WARM_NEST) -> PassiveType.WARM_NEST
            else -> return
        }

        val breedingLevel = manager.getProfile(event.player).getProgress(SkillType.BREEDING).level()
        val bonus = when (passive) {
            PassiveType.NURTURING -> SkillTables.breedingEggFriendshipBonus(breedingLevel)
            PassiveType.WARM_NEST -> SkillTables.breedingWarmNestFriendshipBonus(breedingLevel)
            else -> 0
        }
        if (bonus <= 0) return
        event.pokemon.incrementFriendship(bonus)
    }

    private fun claimHatchEggPost(pokemonId: UUID, currentTick: Long): Boolean {
        cleanupHatchPostGuard(currentTick)
        val previousTick = appliedHatchEggPost[pokemonId]
        if (previousTick != null && currentTick - previousTick <= HATCH_POST_GUARD_TICKS) {
            return false
        }
        appliedHatchEggPost[pokemonId] = currentTick
        return true
    }

    private fun cleanupHatchPostGuard(currentTick: Long) {
        appliedHatchEggPost.entries.removeIf { currentTick - it.value > HATCH_POST_GUARD_TICKS }
    }
}
