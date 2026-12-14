package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.battles.BattleFledEvent
import com.cobblemon.mod.common.api.events.battles.BattleStartedEvent
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent
import com.cobblemon.mod.common.api.events.pokemon.ExperienceGainedEvent
import com.cobblemon.mod.common.api.moves.Move
import com.cobblemon.mod.common.api.pokemon.experience.BattleExperienceSource
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon
import com.cobblemon.mod.common.util.getPlayer
import jp.foxhound.cobblemonmmoskills.skill.AbilityType
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import net.minecraft.server.level.ServerPlayer

object CobblemonTrainingEvents {
    private const val COACHS_FOCUS_EXPERIENCE_BONUS_PERCENT = 20.0
    private const val INTENSIVE_TRAINING_XP_MULTIPLIER = 2.0
    private var registered = false

    @JvmStatic
    fun register() {
        if (registered) return
        registered = true

        CobblemonEvents.BATTLE_STARTED_POST.subscribe(Priority.LOWEST, ::onBattleStarted)
        CobblemonEvents.EXPERIENCE_GAINED_EVENT_PRE.subscribe(Priority.LOWEST, ::onExperiencePre)
        CobblemonEvents.BATTLE_FLED.subscribe(Priority.LOWEST, ::onBattleFled)
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.LOWEST, ::onBattleVictory)
    }

    private fun onBattleStarted(event: BattleStartedEvent.Post) {
        val manager = SkillManager.getInstance()
        event.battle.onEndHandlers.add { battle ->
            battle.playerUUIDs
                .distinct()
                .forEach(manager.activeAbilities::endBattle)
        }

        event.battle.actors
            .flatMap { it.getPlayerUUIDs() }
            .distinct()
            .forEach { playerId -> playerId.getPlayer()?.let(manager.activeAbilities::beginBattle) }
    }

    private fun onExperiencePre(event: ExperienceGainedEvent.Pre) {
        if (event.source !is BattleExperienceSource) return

        val owner = event.pokemon.getOwnerPlayer() ?: return
        val manager = SkillManager.getInstance()
        val trainingLevel = manager.getProfile(owner).getProgress(SkillType.TRAINING).level()
        var bonusPercent = if (manager.isPassiveEquipped(owner, PassiveType.MENTOR)) {
            SkillTables.trainingBattleExperienceBonusPercent(trainingLevel)
        } else {
            0.0
        }
        if (manager.activeAbilities.isBattleAbilityActive(owner, AbilityType.COACHS_FOCUS)) {
            bonusPercent += COACHS_FOCUS_EXPERIENCE_BONUS_PERCENT
        }

        val bonus = kotlin.math.floor(event.experience * bonusPercent / 100.0).toInt()
        if (bonus > 0) event.experience += bonus
    }

    private fun onBattleVictory(event: BattleVictoryEvent) {
        val manager = SkillManager.getInstance()
        val allPlayerIds = event.battle.actors.flatMap { it.getPlayerUUIDs() }.distinct()

        if (!event.wasWildCapture) {
            event.winners
                .flatMap { it.getPlayerUUIDs() }
                .distinct()
                .forEach { playerId ->
                    val player = playerId.getPlayer() ?: return@forEach
                    val intensive = manager.activeAbilities.isBattleAbilityActive(player, AbilityType.INTENSIVE_TRAINING)
                    val skillXp = SkillTables.trainingSkillXpFromVictory() *
                        if (intensive) INTENSIVE_TRAINING_XP_MULTIPLIER else 1.0
                    val level = manager.awardSkillXp(player, SkillType.TRAINING, skillXp)

                    event.winners
                        .filter { playerId in it.getPlayerUUIDs() }
                        .flatMap { it.pokemonList }
                        .forEach { battlePokemon -> applyVictoryPassives(player, battlePokemon, level) }
                }
        }

        allPlayerIds.forEach(manager.activeAbilities::endBattle)
    }

    private fun onBattleFled(event: BattleFledEvent) {
        val manager = SkillManager.getInstance()
        event.player.getPlayerUUIDs()
            .distinct()
            .forEach(manager.activeAbilities::endBattle)
    }

    private fun applyVictoryPassives(player: ServerPlayer, battlePokemon: BattlePokemon, trainingLevel: Int) {
        val pokemon = battlePokemon.originalPokemon
        val manager = SkillManager.getInstance()
        val friendshipBonus = if (manager.isPassiveEquipped(player, PassiveType.BATTLE_BOND)) {
            SkillTables.trainingBattleBondFriendshipBonus(trainingLevel)
        } else {
            0
        }
        if (friendshipBonus > 0) pokemon.incrementFriendship(friendshipBonus)

        if (!manager.isPassiveEquipped(player, PassiveType.SECOND_WIND)) return
        val secondWindChance = SkillTables.trainingSecondWindChance(trainingLevel)
        if (player.random.nextDouble() * 100.0 >= secondWindChance) return

        val depletedMoves = pokemon.moveSet.filter { it.currentPp < it.maxPp }
        val move: Move = depletedMoves.randomOrNull() ?: return
        move.currentPp = (move.currentPp + 1).coerceAtMost(move.maxPp)
    }
}
