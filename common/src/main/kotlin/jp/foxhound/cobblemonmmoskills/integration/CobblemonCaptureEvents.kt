package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.pokeball.PokeBallCaptureCalculatedEvent
import com.cobblemon.mod.common.api.events.pokeball.PokemonCatchRateEvent
import com.cobblemon.mod.common.api.events.pokemon.PokemonCapturedEvent
import com.cobblemon.mod.common.api.pokeball.catching.CaptureContext
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack

object CobblemonCaptureEvents {
    private var registered = false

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
        if (!manager.isPassiveEquipped(player, PassiveType.STEADY_HAND)) return
        val captureLevel = manager.getProfile(player).getProgress(SkillType.CAPTURE).level()
        event.catchRate *= SkillTables.captureCatchRateBonusMultiplier(captureLevel)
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
            return
        }

        if (manager.isPassiveEquipped(player, PassiveType.BALL_SALVAGE)
            && !result.isSuccessfulCapture
            && roll(player, SkillTables.captureBallSalvageChance(level))) {
            val recovered = ItemStack(event.pokeBallEntity.pokeBall.item())
            if (!player.inventory.add(recovered)) player.drop(recovered, false)
        }
    }

    private fun onCaptured(event: PokemonCapturedEvent) {
        SkillManager.getInstance().awardSkillXp(
            event.player,
            SkillType.CAPTURE,
            SkillTables.captureSkillXp(event.pokemon.level, false)
        )
    }

    private fun roll(player: ServerPlayer, chancePercent: Double): Boolean =
        player.random.nextDouble() * 100.0 < chancePercent.coerceIn(0.0, 100.0)
}
