package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.pokeball.PokeBallCaptureCalculatedEvent
import com.cobblemon.mod.common.api.events.pokeball.PokemonCatchRateEvent
import com.cobblemon.mod.common.api.events.pokemon.PokemonCapturedEvent
import com.cobblemon.mod.common.api.pokeball.catching.CaptureContext
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress
import jp.foxhound.cobblemonmmoskills.skill.AbilityType
import jp.foxhound.cobblemonmmoskills.skill.Messages
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import java.util.UUID

object CobblemonCaptureEvents {
    private const val THROW_MEMORY_TICKS = 20L * 60L
    private var registered = false

    /** What the throw that caught a Pokémon looked like, keyed by the Pokémon's UUID until it is captured. */
    private val throws = mutableMapOf<UUID, ThrowInfo>()

    private data class ThrowInfo(val critical: Boolean, val newSpecies: Boolean, val tick: Long)

    /** Tick times from another server mean nothing on this one. */
    @JvmStatic
    fun clear() = throws.clear()

    @JvmStatic
    fun register() {
        if (registered) return
        registered = true

        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(Priority.LOWEST, ::onCatchRate)
        CobblemonEvents.POKE_BALL_CAPTURE_CALCULATED.subscribe(Priority.LOWEST, ::onCaptureCalculated)
        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.LOWEST, ::onCaptured)
    }

    private fun onCatchRate(event: PokemonCatchRateEvent) {
        val player = event.thrower as? ServerPlayer ?: return
        val manager = SkillManager.getInstance()
        val captureLevel = manager.getProfile(player).getProgress(SkillType.CAPTURE).level()
        if (manager.isPassiveEquipped(player, PassiveType.STEADY_HAND)) {
            event.catchRate *= SkillTables.captureCatchRateBonusMultiplier(captureLevel)
        }
        if (manager.activeAbilities.consumeActive(player, AbilityType.FOCUS_THROW)) {
            event.catchRate *= SkillTables.focusThrowMultiplier(captureLevel).toFloat()
            player.sendSystemMessage(Messages.of("capture.focus_throw"))
        }
    }

    private fun onCaptureCalculated(event: PokeBallCaptureCalculatedEvent) {
        val player = event.thrower as? ServerPlayer ?: return
        val manager = SkillManager.getInstance()
        val level = manager.getProfile(player).getProgress(SkillType.CAPTURE).level()
        val result = event.captureResult

        if (manager.isPassiveEquipped(player, PassiveType.CRITICAL_EYE)
            && result.isSuccessfulCapture
            && !result.isCriticalCapture
            && roll(player, SkillTables.captureCriticalEyeChance(level))) {
            event.captureResult = CaptureContext(
                numberOfShakes = 1,
                isSuccessfulCapture = true,
                isCriticalCapture = true
            )
        } else if (manager.isPassiveEquipped(player, PassiveType.BALL_SALVAGE)
            && !result.isSuccessfulCapture
            && roll(player, SkillTables.captureBallSalvageChance(level))) {
            val recovered = ItemStack(event.pokeBallEntity.pokeBall.item())
            if (!player.inventory.add(recovered)) player.drop(recovered, false)
        }

        if (event.captureResult.isSuccessfulCapture) {
            val pokemon = event.pokemonEntity.pokemon
            val tick = player.server.tickCount.toLong()
            throws.entries.removeIf { tick - it.value.tick > THROW_MEMORY_TICKS }
            throws[pokemon.uuid] = ThrowInfo(
                event.captureResult.isCriticalCapture,
                isNewSpecies(player, pokemon.species.resourceIdentifier),
                tick
            )
        }
    }

    private fun onCaptured(event: PokemonCapturedEvent) {
        val player = event.player
        val pokemon = event.pokemon
        val info = throws.remove(pokemon.uuid)
        val manager = SkillManager.getInstance()
        val newSpecies = info?.newSpecies ?: false
        var xp = SkillTables.captureSkillXp(pokemon.level, info?.critical ?: false, pokemon.shiny, newSpecies)

        val currentLevel = manager.getProfile(player).getProgress(SkillType.CAPTURE).level()
        val pokedexHunter = newSpecies && manager.isPassiveEquipped(player, PassiveType.POKEDEX_HUNTER)
        if (pokedexHunter) {
            xp *= 1.0 + SkillTables.pokedexHunterBonusPercent(currentLevel) / 100.0
        }
        val level = manager.awardSkillXp(player, SkillType.CAPTURE, xp)

        if (pokedexHunter) {
            val ball = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball"))
            val reward = ItemStack(ball, SkillTables.pokedexHunterBalls(level))
            player.sendSystemMessage(Messages.of("capture.pokedex_hunter", pokemon.species.translatedName, reward.count))
            if (!player.inventory.add(reward)) player.drop(reward, false)
        }
    }

    private fun isNewSpecies(player: ServerPlayer, species: ResourceLocation): Boolean = try {
        Cobblemon.playerDataManager.getPokedexData(player).getHighestKnowledgeForSpecies(species) != PokedexEntryProgress.OWNED
    } catch (error: Throwable) {
        false
    }

    private fun roll(player: ServerPlayer, chancePercent: Double): Boolean =
        player.random.nextDouble() * 100.0 < chancePercent.coerceIn(0.0, 100.0)
}
