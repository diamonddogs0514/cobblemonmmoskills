package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.battles.BattleFledEvent
import com.cobblemon.mod.common.api.events.battles.BattleStartedEvent
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent
import com.cobblemon.mod.common.api.events.pokemon.ExperienceGainedEvent
import com.cobblemon.mod.common.api.events.pokemon.EvGainedEvent
import com.cobblemon.mod.common.api.moves.Move
import com.cobblemon.mod.common.api.pokemon.experience.BattleExperienceSource
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon
import com.cobblemon.mod.common.util.getPlayer
import jp.foxhound.cobblemonmmoskills.skill.AbilityType
import jp.foxhound.cobblemonmmoskills.skill.Messages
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
        CobblemonEvents.EV_GAINED_EVENT_PRE.subscribe(Priority.LOWEST, ::onEvGained)
    }

    private fun onBattleStarted(event: BattleStartedEvent.Post) {
        val manager = SkillManager.getInstance()
        // Do not clear abilities in onEndHandlers: they run before BATTLE_VICTORY, which still needs them for the XP.
        // SkillManager.tick clears them for battles that end any other way.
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
        val battle = event.battle
        val allPlayerIds = battle.actors.flatMap { it.getPlayerUUIDs() }.distinct()

        if (!event.wasWildCapture) {
            val facility = BattlePlusCompat.isFacilityBattle(battle)
            val kind = when {
                battle.isPvP -> SkillTables.BattleKind.PVP
                battle.isPvN -> SkillTables.BattleKind.NPC
                else -> SkillTables.BattleKind.WILD
            }
            val opponentLevels = event.losers.flatMap { it.pokemonList }.map { it.originalPokemon.level }
            val opponentAverage = opponentLevels.average().takeUnless { it.isNaN() } ?: 1.0

            event.winners
                .flatMap { it.getPlayerUUIDs() }
                .distinct()
                .forEach { playerId ->
                    val player = playerId.getPlayer() ?: return@forEach
                    val team = event.winners
                        .filter { playerId in it.getPlayerUUIDs() }
                        .flatMap { it.pokemonList }
                    val currentLevel = manager.getProfile(player).getProgress(SkillType.TRAINING).level()

                    val level = if (facility) {
                        rollFacilityAce(manager, player, currentLevel)
                        currentLevel
                    } else {
                        val skillXp = victoryXp(manager, player, kind, opponentAverage, opponentLevels.size, team, currentLevel)
                        manager.awardSkillXp(player, SkillType.TRAINING, skillXp)
                    }

                    team.forEach { battlePokemon -> applyVictoryPassives(player, battlePokemon, level) }
                }
        }

        allPlayerIds.forEach(manager.activeAbilities::endBattle)
    }

    private fun victoryXp(
        manager: SkillManager,
        player: ServerPlayer,
        kind: SkillTables.BattleKind,
        opponentAverage: Double,
        opponentCount: Int,
        team: List<BattlePokemon>,
        trainingLevel: Int
    ): Double {
        val teamAverage = team.map { it.originalPokemon.level }.average().takeUnless { it.isNaN() } ?: 0.0
        var xp = SkillTables.trainingVictoryXp(kind, opponentAverage, opponentCount, teamAverage)
        if (manager.activeAbilities.isBattleAbilityActive(player, AbilityType.INTENSIVE_TRAINING)) {
            xp *= INTENSIVE_TRAINING_XP_MULTIPLIER
        }
        if (kind != SkillTables.BattleKind.WILD && manager.isPassiveEquipped(player, PassiveType.RIVAL_SPIRIT)) {
            xp *= 1.0 + SkillTables.rivalSpiritBonusPercent(trainingLevel) / 100.0
        }
        if (manager.isPassiveEquipped(player, PassiveType.TYPE_SPECIALIST) && isTypeSpecialistTeam(manager, player, team)) {
            xp *= 1.0 + SkillTables.typeSpecialistBonusPercent(trainingLevel) / 100.0
        }
        return xp
    }

    /** At least half of the team has the chosen type. */
    private fun isTypeSpecialistTeam(manager: SkillManager, player: ServerPlayer, team: List<BattlePokemon>): Boolean {
        val type = manager.getProfile(player).typeSpecialist ?: return false
        if (team.isEmpty()) return false
        val matching = team.count { member -> member.originalPokemon.types.any { it.showdownId.equals(type, ignoreCase = true) } }
        return matching * 2 >= team.size
    }

    private fun rollFacilityAce(manager: SkillManager, player: ServerPlayer, trainingLevel: Int) {
        if (!manager.isPassiveEquipped(player, PassiveType.FACILITY_ACE)) return
        if (player.random.nextDouble() * 100.0 >= SkillTables.facilityAceChance(trainingLevel)) return
        BattlePlusCompat.addBattlePoints(player, 1)
        player.sendSystemMessage(Messages.of("training.facility_ace"))
    }

    private fun onEvGained(event: EvGainedEvent.Pre) {
        if (!event.source.isBattle() || event.amount <= 0) return
        val owner = event.pokemon.getOwnerPlayer() ?: return
        val manager = SkillManager.getInstance()
        if (!manager.isPassiveEquipped(owner, PassiveType.EV_COACH)) return
        val level = manager.getProfile(owner).getProgress(SkillType.TRAINING).level()
        if (owner.random.nextDouble() * 100.0 < SkillTables.evCoachChance(level)) {
            event.amount += 1
        }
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
