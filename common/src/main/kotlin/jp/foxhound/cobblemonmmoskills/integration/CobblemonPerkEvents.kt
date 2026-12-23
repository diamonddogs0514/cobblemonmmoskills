package jp.foxhound.cobblemonmmoskills.integration

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.api.events.entity.SpawnEvent
import com.cobblemon.mod.common.api.events.fishing.BaitConsumedEvent
import com.cobblemon.mod.common.api.events.fishing.BobberSpawnPokemonEvent
import com.cobblemon.mod.common.api.events.pokemon.ShinyChanceCalculationEvent
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity
import jp.foxhound.cobblemonmmoskills.skill.Messages
import jp.foxhound.cobblemonmmoskills.skill.PassiveType
import jp.foxhound.cobblemonmmoskills.skill.SkillManager
import jp.foxhound.cobblemonmmoskills.skill.SkillTables
import jp.foxhound.cobblemonmmoskills.skill.SkillType
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource

/** Cobblemon events for the perks added in 3.0.0: shiny odds, Poké Rod fishing and bait. */
object CobblemonPerkEvents {
    private var registered = false

    @JvmStatic
    fun register() {
        if (registered) return
        registered = true

        CobblemonEvents.SHINY_CHANCE_CALCULATION.subscribe(Priority.LOWEST, ::onShinyChance)
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(Priority.LOWEST, ::onPokemonSpawn)
        CobblemonEvents.BOBBER_SPAWN_POKEMON_POST.subscribe(Priority.LOWEST, ::onBobberSpawn)
        CobblemonEvents.BAIT_CONSUMED.subscribe(Priority.LOWEST, ::onBaitConsumed)
    }

    /** Shiny Charm: the rate is "1 in N", so dividing it raises the odds. */
    private fun onShinyChance(event: ShinyChanceCalculationEvent) {
        event.addModificationFunction { rate, player, _ ->
            if (player == null) return@addModificationFunction rate
            val manager = SkillManager.getInstance()
            if (!manager.isPassiveEquipped(player, PassiveType.SHINY_CHARM)) return@addModificationFunction rate
            val level = manager.getProfile(player).getProgress(SkillType.CAPTURE).level()
            (rate / SkillTables.shinyCharmMultiplier(level)).toFloat().coerceAtLeast(1.0F)
        }
    }

    /** Shiny Sense: tells nearby players with the passive when a wild shiny appears. */
    private fun onPokemonSpawn(event: SpawnEvent<PokemonEntity>) {
        val entity = event.entity
        val pokemon = entity.pokemon
        if (!pokemon.shiny || pokemon.isPlayerOwned()) return
        val level = entity.level() as? ServerLevel ?: return
        val manager = SkillManager.getInstance()
        for (player in level.players()) {
            if (!manager.isPassiveEquipped(player, PassiveType.SHINY_SENSE)) continue
            val captureLevel = manager.getProfile(player).getProgress(SkillType.CAPTURE).level()
            val radius = SkillTables.shinySenseRadius(captureLevel).toDouble()
            if (player.distanceToSqr(entity.x, entity.y, entity.z) > radius * radius) continue
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F)
            player.sendSystemMessage(Messages.of("capture.shiny_sense", pokemon.species.translatedName))
        }
    }

    /** A Pokémon hooked with a Poké Rod: Fishing XP, then Shiny Lure and Angler's Bait. */
    private fun onBobberSpawn(event: BobberSpawnPokemonEvent.Post) {
        val player = event.bobber.playerOwner as? ServerPlayer ?: return
        val pokemon = event.pokemon.pokemon
        val manager = SkillManager.getInstance()
        val level = manager.awardSkillXp(player, SkillType.FISHING, SkillTables.pokeRodSkillXp(pokemon.level))

        if (!pokemon.shiny && manager.isPassiveEquipped(player, PassiveType.SHINY_LURE)) {
            val extraOdds = (SkillTables.shinyLureMultiplier(level) - 1.0) / Cobblemon.config.shinyRate.coerceAtLeast(1.0F)
            if (player.random.nextDouble() < extraOdds) {
                pokemon.shiny = true
                player.sendSystemMessage(Messages.of("fishing.shiny_lure", pokemon.species.translatedName))
            }
        }

        if (manager.isPassiveEquipped(player, PassiveType.ANGLERS_BAIT)) {
            val target = (pokemon.level + SkillTables.anglersBaitLevels(level)).coerceAtMost(Cobblemon.config.maxPokemonLevel)
            if (target > pokemon.level) pokemon.level = target
        }
    }

    /** Angler's Bait: a chance to keep the bait on the rod. */
    private fun onBaitConsumed(event: BaitConsumedEvent) {
        val rod = event.rod
        val server = runCatching { Cobblemon.implementation.server() }.getOrNull() ?: return
        val player = server.playerList.players.firstOrNull { it.mainHandItem === rod || it.offhandItem === rod } ?: return
        val manager = SkillManager.getInstance()
        if (!manager.isPassiveEquipped(player, PassiveType.ANGLERS_BAIT)) return
        val level = manager.getProfile(player).getProgress(SkillType.FISHING).level()
        if (player.random.nextDouble() * 100.0 < SkillTables.anglersBaitSaveChance(level)) {
            event.cancel()
        }
    }
}
