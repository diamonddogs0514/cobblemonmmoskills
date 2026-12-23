package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.pokemon.CollectEggEvent
import com.cobblemon.mod.common.api.events.pokemon.HatchEggEvent
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.pokemon.IVs
import com.cobblemon.mod.common.pokemon.properties.HiddenAbilityProperty
import jp.foxhound.cobblemonmmoskills.skill.AbilityType
import jp.foxhound.cobblemonmmoskills.skill.Messages
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import java.util.UUID

object CobblemonBreedingEvents {
    private const val HATCH_POST_GUARD_TICKS = 20L * 60L
    private var registered = false
    private val appliedHatchEggPost = mutableMapOf<UUID, Long>()

    /** Tick times from another server mean nothing on this one. */
    @JvmStatic
    fun clear() = appliedHatchEggPost.clear()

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

        val incubate = manager.activeAbilities.isActive(event.player, AbilityType.INCUBATE)
        val hatchXp = SkillTables.breedingSkillXpFromEggHatched(event.pokemon.species.eggCycles) * if (incubate) 2.0 else 1.0
        val level = manager.awardSkillXp(event.player, SkillType.BREEDING, hatchXp)

        if (incubate) {
            val bonus = SkillTables.incubateIvBonus(level)
            Stats.PERMANENT.forEach { stat ->
                val current = event.pokemon.ivs[stat] ?: 0
                event.pokemon.setIV(stat, (current + bonus).coerceAtMost(IVs.MAX_VALUE))
            }
            event.player.sendSystemMessage(Messages.of("breeding.incubate", bonus))
        }

        if (manager.isPassiveEquipped(event.player, PassiveType.HIDDEN_TALENT)
            && event.player.random.nextDouble() * 100.0 < SkillTables.hiddenTalentChance(level)) {
            HiddenAbilityProperty(true).apply(event.pokemon)
            event.player.sendSystemMessage(Messages.of("breeding.hidden_talent", event.pokemon.species.translatedName))
        }

        if (manager.isPassiveEquipped(event.player, PassiveType.LUCKY_EGG)) {
            val levels = SkillTables.luckyEggLevels(level)
            val target = (event.pokemon.level + levels).coerceAtMost(Cobblemon.config.maxPokemonLevel)
            if (target > event.pokemon.level) {
                event.pokemon.level = target
                event.player.sendSystemMessage(Messages.of("breeding.lucky_egg", event.pokemon.species.translatedName, target))
            }
        }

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
        event.player.sendSystemMessage(
            Messages.of("breeding.perfect_potential", selected.showdownId.uppercase(), IVs.MAX_VALUE)
        )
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
