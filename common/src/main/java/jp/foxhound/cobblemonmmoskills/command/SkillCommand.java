package jp.foxhound.cobblemonmmoskills.command;

import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.api.types.ElementalTypes;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import jp.foxhound.cobblemonmmoskills.network.LoadoutNetwork;
import jp.foxhound.cobblemonmmoskills.gui.LotteryScreen;
import jp.foxhound.cobblemonmmoskills.gui.SkillGuiBridge;
import jp.foxhound.cobblemonmmoskills.state.SkillPersistentState;
import jp.foxhound.cobblemonmmoskills.skill.AbilityType;
import jp.foxhound.cobblemonmmoskills.skill.ActiveAbilityTracker;
import jp.foxhound.cobblemonmmoskills.skill.PassiveType;
import jp.foxhound.cobblemonmmoskills.skill.PerkCatalog;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import jp.foxhound.cobblemonmmoskills.skill.Messages;
import jp.foxhound.cobblemonmmoskills.skill.PrestigeStyle;
import jp.foxhound.cobblemonmmoskills.skill.PrestigeText;
import jp.foxhound.cobblemonmmoskills.skill.SkillManager;
import jp.foxhound.cobblemonmmoskills.skill.SkillProgress;
import jp.foxhound.cobblemonmmoskills.skill.SkillTables;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class SkillCommand {
    private static final List<String> SKILL_SUGGESTIONS = skillSuggestions(false);
    private static final List<String> SKILL_OR_ALL_SUGGESTIONS = skillSuggestions(true);
    private static final List<String> ABILITY_SUGGESTIONS = abilitySuggestions();

    private SkillCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mmoskills")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> openGui(context.getSource().getPlayerOrException()))
            .then(Commands.literal("activate")
                .then(Commands.argument("skill", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                    .executes(context -> activateSelected(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "skill")
                    ))))
            .then(Commands.literal("select")
                .then(Commands.argument("ability", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(ABILITY_SUGGESTIONS, builder))
                    .executes(context -> selectAbility(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "ability")
                    ))))
            .then(Commands.literal("typespecialist")
                .executes(context -> showTypeSpecialist(context.getSource().getPlayerOrException()))
                .then(Commands.literal("clear")
                    .executes(context -> setTypeSpecialist(context.getSource().getPlayerOrException(), null)))
                .then(Commands.argument("type", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(typeSuggestions(), builder))
                    .executes(context -> setTypeSpecialist(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "type")
                    ))))
            .then(Commands.literal("prestige")
                .then(Commands.argument("skill", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                    .executes(context -> prestigePreview(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "skill")
                    ))
                    .then(Commands.literal("confirm")
                        .executes(context -> prestigeConfirm(
                            context.getSource().getPlayerOrException(),
                            StringArgumentType.getString(context, "skill")
                        )))))
            .then(Commands.literal("customscreen")
                .then(Commands.argument("skill", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                    .executes(context -> openCustomScreen(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "skill")
                    ))))
            .then(Commands.literal("lottery")
                .then(Commands.argument("skill", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                    .executes(context -> openLottery(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "skill")
                    ))))
            .then(Commands.literal("reset")
                .then(Commands.literal("self")
                    .executes(context -> resetSelf(context.getSource().getPlayerOrException())))
                .then(Commands.literal("all")
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> resetAll(context.getSource()))))
            .then(Commands.literal("admin")
                .requires(source -> source.getPlayer() != null && source.hasPermission(2))
                .then(Commands.literal("setprestige")
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("skill", StringArgumentType.word())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                            .then(Commands.argument("stars", IntegerArgumentType.integer(0, PlayerSkillProfile.MAX_PRESTIGE))
                                .executes(context -> adminSetPrestige(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "target"),
                                    StringArgumentType.getString(context, "skill"),
                                    IntegerArgumentType.getInteger(context, "stars")
                                ))))))
                .then(Commands.literal("unlockall")
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("skill", StringArgumentType.word())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_OR_ALL_SUGGESTIONS, builder))
                            .executes(context -> adminUnlockAll(
                                context.getSource(),
                                EntityArgument.getPlayer(context, "target"),
                                StringArgumentType.getString(context, "skill")
                            )))))
                .then(Commands.literal("settickets")
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("skill", StringArgumentType.word())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                            .then(Commands.argument("tickets", IntegerArgumentType.integer(0, 99))
                                .executes(context -> adminSetTickets(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "target"),
                                    StringArgumentType.getString(context, "skill"),
                                    IntegerArgumentType.getInteger(context, "tickets")
                                ))))))
                .then(Commands.literal("addxp")
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("skill", StringArgumentType.word())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                            .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                .executes(context -> adminAddXp(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "target"),
                                    StringArgumentType.getString(context, "skill"),
                                    DoubleArgumentType.getDouble(context, "amount")
                                ))))))
                .then(Commands.literal("setlevel")
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("skill", StringArgumentType.word())
                            .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_OR_ALL_SUGGESTIONS, builder))
                            .then(Commands.argument("level", IntegerArgumentType.integer(0, SkillProgress.MAX_LEVEL))
                                .executes(context -> adminSetLevel(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "target"),
                                    StringArgumentType.getString(context, "skill"),
                                    IntegerArgumentType.getInteger(context, "level")
                                ))))))
                .then(Commands.literal("reset")
                    .then(Commands.argument("target", EntityArgument.player())
                        .executes(context -> adminResetPlayer(
                            context.getSource(),
                            EntityArgument.getPlayer(context, "target")
                        )))))
            .then(Commands.literal("debug")
                .requires(source -> source.getPlayer() != null && source.hasPermission(2))
                .then(Commands.literal("blackflash")
                    .executes(context -> debugBlackFlash(context.getSource().getPlayerOrException()))))
            .then(Commands.literal("stats")
                .executes(context -> showAll(context.getSource().getPlayerOrException()))
                .then(Commands.literal("gui")
                    .executes(context -> openGui(context.getSource().getPlayerOrException())))
                .then(Commands.literal("leaderboard")
                    .executes(context -> openLeaderboard(context.getSource().getPlayerOrException())))
                .then(Commands.literal("mining")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.MINING)))
                .then(Commands.literal("woodcutting")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.WOODCUTTING)))
                .then(Commands.literal("excavation")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.EXCAVATION)))
                .then(Commands.literal("acrobatics")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ACROBATICS)))
                .then(Commands.literal("fishing")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.FISHING)))
                .then(Commands.literal("swords")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.SWORDS)))
                .then(Commands.literal("axes")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.AXES)))
                .then(Commands.literal("unarmed")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.UNARMED)))
                .then(Commands.literal("archery")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ARCHERY)))
                .then(Commands.literal("herbalism")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.HERBALISM)))
                .then(Commands.literal("alchemy")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ALCHEMY)))
                .then(Commands.literal("repair")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.REPAIR)))
                .then(Commands.literal("smelting")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.SMELTING)))
                .then(Commands.literal("training")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.TRAINING)))
                .then(Commands.literal("capture")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.CAPTURE)))
                .then(Commands.literal("breeding")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.BREEDING)))
                .then(Commands.literal("enchanting")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ENCHANTING)))
                .then(Commands.literal("riding")
                    .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.RIDING)))));
        dispatcher.register(Commands.literal("mining")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.MINING)));
        dispatcher.register(Commands.literal("woodcutting")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.WOODCUTTING)));
        dispatcher.register(Commands.literal("excavation")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.EXCAVATION)));
        dispatcher.register(Commands.literal("acrobatics")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ACROBATICS)));
        dispatcher.register(Commands.literal("fishing")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.FISHING)));
        dispatcher.register(Commands.literal("swords")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.SWORDS)));
        dispatcher.register(Commands.literal("axes")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.AXES)));
        dispatcher.register(Commands.literal("unarmed")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.UNARMED)));
        dispatcher.register(Commands.literal("archery")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ARCHERY)));
        dispatcher.register(Commands.literal("herbalism")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.HERBALISM)));
        dispatcher.register(Commands.literal("alchemy")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ALCHEMY)));
        dispatcher.register(Commands.literal("smelting")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.SMELTING)));
        dispatcher.register(Commands.literal("training")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.TRAINING)));
        dispatcher.register(Commands.literal("capture")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.CAPTURE)));
        dispatcher.register(Commands.literal("breeding")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.BREEDING)));
        dispatcher.register(Commands.literal("enchanting")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.ENCHANTING)));
        dispatcher.register(Commands.literal("riding")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> showOne(context.getSource().getPlayerOrException(), SkillType.RIDING)));
        dispatcher.register(Commands.literal("skills")
            .requires(source -> source.getPlayer() != null)
            .executes(context -> openGui(context.getSource().getPlayerOrException()))
            .then(Commands.literal("activate")
                .then(Commands.argument("skill", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_SUGGESTIONS, builder))
                    .executes(context -> activateSelected(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "skill")
                    ))))
            .then(Commands.literal("select")
                .then(Commands.argument("ability", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(ABILITY_SUGGESTIONS, builder))
                    .executes(context -> selectAbility(
                        context.getSource().getPlayerOrException(),
                        StringArgumentType.getString(context, "ability")
                    ))))
            .then(Commands.literal("debug")
                .requires(source -> source.getPlayer() != null && source.hasPermission(2))
                .then(Commands.literal("blackflash")
                    .executes(context -> debugBlackFlash(context.getSource().getPlayerOrException())))));
    }

    private static int activateSelected(ServerPlayer player, String skillName) {
        SkillType skillType;
        try {
            skillType = SkillType.valueOf(skillName.toUpperCase());
        } catch (IllegalArgumentException exception) {
            player.sendSystemMessage(Component.literal("Unknown skill: " + skillName));
            return 0;
        }

        return SkillManager.getInstance().activateSelectedAbility(player, skillType) ? 1 : 0;
    }

    private static int selectAbility(ServerPlayer player, String abilityName) {
        String normalized = abilityName.toUpperCase().replace('-', '_');
        try {
            AbilityType ability = AbilityType.valueOf(normalized);
            return SkillManager.getInstance().selectActiveAbility(player, ability) ? 1 : 0;
        } catch (IllegalArgumentException exception) {
            player.sendSystemMessage(Component.literal("Unknown ability: " + abilityName));
            return 0;
        }
    }

    private static int debugBlackFlash(ServerPlayer player) {
        SkillManager manager = SkillManager.getInstance();
        int level = Math.max(
            0,
            manager.getProfile(player).getProgress(SkillType.UNARMED).level()
        );
        manager.getActiveAbilities().forceActivate(player, AbilityType.BLACK_FLASH, level);
        player.sendSystemMessage(Component.literal(
            "[Debug] Black Flash primed. Empty your main hand and hit an entity within "
                + AbilityType.BLACK_FLASH.durationSeconds(level)
                + "s."
        ));
        return 1;
    }

    private static int showAll(ServerPlayer player) {
        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        player.sendSystemMessage(Component.literal("== MMO Skills =="));
        for (SkillType skillType : SkillType.values()) {
            player.sendSystemMessage(formatOverviewLine(profile, skillType));
        }
        return 1;
    }

    private static int openGui(ServerPlayer player) {
        if (SkillGuiBridge.openMain(player)) {
            return 1;
        }

        player.sendSystemMessage(Component.literal("GUI is not available in this environment. Showing text stats instead."));
        return showAll(player);
    }

    private static int openLeaderboard(ServerPlayer player) {
        if (!SkillGuiBridge.openLeaderboard(player, 0)) {
            player.sendSystemMessage(Component.literal("GUI leaderboard is not available in this environment."));
        }
        return 1;
    }

    private static int resetSelf(ServerPlayer player) {
        boolean removed = SkillPersistentState.get(player.getServer()).reset(player.getUUID());
        player.sendSystemMessage(Component.literal(
            removed ? "Your skill data was reset." : "No skill data was found for you."
        ));
        return 1;
    }

    private static int resetAll(CommandSourceStack source) {
        int count = SkillPersistentState.get(source.getServer()).resetAll();
        source.sendSuccess(() -> Component.literal("Reset skill data for " + count + " player(s)."), true);
        return 1;
    }

    private static int adminAddXp(CommandSourceStack source, ServerPlayer target, String skillName, double amount) {
        SkillType skillType = parseSkill(source, skillName);
        if (skillType == null) {
            return 0;
        }

        int level = SkillManager.getInstance().awardSkillXp(target, skillType, amount);
        source.sendSuccess(() -> Component.literal(
            "Added " + String.format("%.0f", amount) + " XP to " + target.getGameProfile().getName()
                + "'s " + skillType.displayName() + ". Current level: " + level + "."
        ), true);
        return 1;
    }

    /** Debug: unlocks every passive and active of one skill, or of all skills. */
    private static int adminUnlockAll(CommandSourceStack source, ServerPlayer target, String skillName) {
        List<SkillType> skills;
        if ("all".equalsIgnoreCase(skillName)) {
            skills = List.of(SkillType.values());
        } else {
            SkillType skillType = parseSkill(source, skillName);
            if (skillType == null) {
                return 0;
            }
            skills = List.of(skillType);
        }
        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(target);
        int unlocked = 0;
        for (SkillType skillType : skills) {
            for (var perk : profile.lockedPerks(skillType)) {
                profile.unlock(perk);
                unlocked++;
            }
        }
        SkillPersistentState.get(source.getServer()).put(target.getUUID(), profile);
        String what = skills.size() == 1 ? skills.get(0).displayName() : "all skills";
        int count = unlocked;
        source.sendSuccess(() -> Component.literal(
            "Unlocked " + count + " passives and abilities of " + what + " for " + target.getGameProfile().getName() + "."
        ), true);
        return 1;
    }

    private static int adminSetLevel(CommandSourceStack source, ServerPlayer target, String skillName, int level) {
        if ("all".equalsIgnoreCase(skillName)) {
            PlayerSkillProfile profile = SkillManager.getInstance().getProfile(target);
            for (SkillType skillType : SkillType.values()) {
                profile.getProgress(skillType).setLevel(level);
            }
            SkillPersistentState.get(source.getServer()).put(target.getUUID(), profile);
            source.sendSuccess(() -> Component.literal(
                "Set all skills for " + target.getGameProfile().getName() + " to level " + level + "."
            ), true);
            target.sendSystemMessage(Component.literal("All skills were set to level " + level + " by an operator."));
            return 1;
        }

        SkillType skillType = parseSkill(source, skillName);
        if (skillType == null) {
            return 0;
        }

        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(target);
        profile.getProgress(skillType).setLevel(level);
        SkillPersistentState.get(source.getServer()).put(target.getUUID(), profile);
        source.sendSuccess(() -> Component.literal(
            "Set " + target.getGameProfile().getName() + "'s " + skillType.displayName() + " to level " + level + "."
        ), true);
        target.sendSystemMessage(Component.literal(skillType.displayName() + " was set to level " + level + " by an operator."));
        return 1;
    }

    private static int adminResetPlayer(CommandSourceStack source, ServerPlayer target) {
        boolean removed = SkillPersistentState.get(source.getServer()).reset(target.getUUID());
        source.sendSuccess(() -> Component.literal(
            removed
                ? "Reset skill data for " + target.getGameProfile().getName() + "."
                : "No skill data was found for " + target.getGameProfile().getName() + "."
        ), true);
        target.sendSystemMessage(Component.literal("Your skill data was reset by an operator."));
        return 1;
    }

    private static int prestigePreview(ServerPlayer player, String skillName) {
        SkillType skillType = parseSkill(player.createCommandSourceStack(), skillName);
        if (skillType == null) {
            return 0;
        }
        PlayerSkillProfile profile = SkillManager.getInstance().getProfile(player);
        Component blocker = PrestigeText.blocker(profile, skillType);
        if (blocker != null) {
            player.sendSystemMessage(blocker);
            return 0;
        }

        player.sendSystemMessage(PrestigeText.header(profile, skillType));
        for (Component line : PrestigeText.details(profile, skillType)) {
            player.sendSystemMessage(line);
        }
        String command = "/mmoskills prestige " + skillType.name().toLowerCase() + " confirm";
        player.sendSystemMessage(Messages.of("prestige.preview.confirm").copy().withStyle(style -> style
            .withColor(ChatFormatting.GREEN)
            .withBold(true)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command)))));
        return 1;
    }

    private static int prestigeConfirm(ServerPlayer player, String skillName) {
        SkillType skillType = parseSkill(player.createCommandSourceStack(), skillName);
        if (skillType == null) {
            return 0;
        }
        if (SkillManager.getInstance().prestige(player, skillType) == null) {
            // Not allowed (any more): show the reason.
            prestigePreview(player, skillName);
            return 0;
        }
        return 1;
    }

    /** Proof of concept: the client-side loadout screen (needs the mod on the client too). */
    private static int openCustomScreen(ServerPlayer player, String skillName) {
        SkillType skillType = parseSkill(player.createCommandSourceStack(), skillName);
        if (skillType == null) {
            return 0;
        }
        if (!LoadoutNetwork.openCustomScreen(player, skillType)) {
            player.sendSystemMessage(Component.translatable("gui.cobblemonmmoskills.proto.no_client").withStyle(ChatFormatting.RED));
            return 0;
        }
        return 1;
    }

    private static int openLottery(ServerPlayer player, String skillName) {
        SkillType skillType = parseSkill(player.createCommandSourceStack(), skillName);
        if (skillType == null) {
            return 0;
        }
        LotteryScreen.open(player, skillType, () -> {
            if (!SkillGuiBridge.openMain(player)) {
                player.closeContainer();
            }
        });
        return 1;
    }

    private static int adminSetTickets(CommandSourceStack source, ServerPlayer target, String skillName, int tickets) {
        SkillType skillType = parseSkill(source, skillName);
        if (skillType == null) {
            return 0;
        }
        SkillManager.getInstance().setTickets(target, skillType, tickets);
        source.sendSuccess(() -> Component.literal("Set " + target.getName().getString() + "'s "
            + skillType.displayName() + " lottery tickets to " + tickets + "."), true);
        return 1;
    }

    private static int adminSetPrestige(CommandSourceStack source, ServerPlayer target, String skillName, int stars) {
        SkillType skillType = parseSkill(source, skillName);
        if (skillType == null) {
            return 0;
        }
        SkillManager.getInstance().setPrestige(target, skillType, stars);
        source.sendSuccess(() -> Component.literal("Set " + target.getName().getString() + "'s "
            + skillType.displayName() + " prestige to " + stars + "."), true);
        return 1;
    }

    private static SkillType parseSkill(CommandSourceStack source, String skillName) {
        try {
            return SkillType.valueOf(skillName.toUpperCase());
        } catch (IllegalArgumentException exception) {
            source.sendFailure(Component.literal("Unknown skill: " + skillName + ". Use names like mining, training, capture, or breeding."));
            return null;
        }
    }

    private static int showOne(ServerPlayer player, SkillType skillType) {
        SkillManager manager = SkillManager.getInstance();
        PlayerSkillProfile profile = manager.getProfile(player);
        SkillProgress progress = profile.getProgress(skillType);
        int nextLevelXp = SkillProgress.xpRequiredForNextLevel(progress.level());
        double percent = nextLevelXp <= 0 ? 100.0 : (progress.xpIntoLevel() / nextLevelXp) * 100.0;

        MutableComponent header = Component.literal("== " + skillType.displayName() + " ==");
        if (profile.getPrestige(skillType) > 0) {
            header.append(" ").append(PrestigeStyle.badgeWithTitle(profile.getPrestige(skillType)));
        }
        player.sendSystemMessage(header);
        player.sendSystemMessage(Component.literal(xpStatusLine(progress, percent)));
        player.sendSystemMessage(Component.literal("XP Source: " + xpSource(skillType)));
        String activeLine = activeAbilityLine(player, skillType, progress.level(), manager.getActiveAbilities());
        if (activeLine != null) {
            player.sendSystemMessage(Component.literal(activeLine));
            player.sendSystemMessage(jp.foxhound.cobblemonmmoskills.skill.AbilityActivation.line(skillType).copy().withStyle(ChatFormatting.AQUA));
        }
        List<PassiveType> passives = manager.getSelectedPassives(player, skillType);
        if (passives.isEmpty()) {
            player.sendSystemMessage(Component.literal("Passive: none equipped"));
        }
        for (PassiveType passive : passives) {
            player.sendSystemMessage(passiveLine(passive, progress.level()));
        }
        return 1;
    }

    private static Component formatOverviewLine(PlayerSkillProfile profile, SkillType skillType) {
        SkillProgress progress = profile.getProgress(skillType);
        int nextLevelXp = SkillProgress.xpRequiredForNextLevel(progress.level());
        double percent = nextLevelXp <= 0 ? 100.0 : (progress.xpIntoLevel() / nextLevelXp) * 100.0;
        String line = skillType.displayName() + ": " + xpStatusLine(progress, percent);
        return Component.literal(line);
    }

    private static String xpStatusLine(SkillProgress progress, double percent) {
        int nextLevelXp = SkillProgress.xpRequiredForNextLevel(progress.level());
        if (nextLevelXp <= 0) {
            return String.format("Level %d | MAX", progress.level());
        }
        return String.format("Level %d | %.0f/%d XP | %.1f%%", progress.level(), progress.xpIntoLevel(), nextLevelXp, percent);
    }

    private static String activeAbilityLine(ServerPlayer player, SkillType skillType, int skillLevel, ActiveAbilityTracker tracker) {
        AbilityType ability = SkillManager.getInstance().getSelectedAbility(player, skillType);
        if (ability == null) {
            return null;
        }
        long remainingActive = tracker.remainingActiveSeconds(player, ability);
        long remainingCooldown = tracker.remainingCooldownSeconds(player, ability);
        String status;

        if (remainingActive > 0) {
            status = "active (" + remainingActive + "s left)";
        } else if (remainingCooldown > 0) {
            status = "cooldown (" + remainingCooldown + "s left)";
        } else if (SkillManager.getInstance().isUnlocked(player, ability)) {
            status = "ready";
        } else {
            status = "locked (unlock by prestige)";
        }

        String mode = switch (ability.activationMode()) {
            case TIMED -> "duration " + ability.durationSeconds(skillLevel) + "s";
            case INSTANT -> "instant";
            case NEXT_BATTLE -> "next battle (60s preparation)";
        };
        return String.format("Active: %s | %s | cooldown %ds | %s", ability.displayName(), mode, ability.cooldownSeconds(), status);
    }

    private static Component passiveLine(PassiveType passive, int skillLevel) {
        Component value = PerkCatalog.value(passive, skillLevel);
        if (value != null) {
            return Component.literal("Passive: " + passive.displayName() + " | ").append(value);
        }
        return Component.literal(passiveAbilityLine(passive, skillLevel));
    }

    private static String passiveAbilityLine(PassiveType passive, int skillLevel) {
        return switch (passive) {
            case MINING_DOUBLE_DROPS -> String.format(
                "Passive: Double Drops | chance %.1f%% | Super Breaker active = triple drops",
                SkillTables.curve(skillLevel, 50.0)
            );
            case HARVEST_LUMBER -> String.format(
                "Passive: Harvest Lumber | chance %.1f%%",
                SkillTables.curve(skillLevel, 50.0)
            );
            case ARCHAEOLOGY -> String.format(
                "Passive: Archaeology | orb chance %.1f%% | orb reward %d",
                SkillTables.archaeologyRank(skillLevel) * 2.0,
                SkillTables.archaeologyRank(skillLevel)
            );
            case ROLL -> String.format(
                "Passive: Roll | negate fall chance %.1f%%",
                SkillTables.acrobaticsRollChance(skillLevel)
            );
            case TREASURE_HUNTER -> String.format(
                "Passive: Treasure Hunter | bonus catch chance %.1f%%",
                SkillTables.fishingTreasureHunterChance(skillLevel)
            );
            case BLEED -> String.format(
                "Passive: Bleed | chance %.1f%% | duration %ds",
                SkillTables.swordsBleedChance(skillLevel),
                SkillTables.swordsBleedSeconds(skillLevel)
            );
            case ARMOR_IMPACT -> String.format(
                "Passive: Armor Impact | chance %.1f%% | duration %ds",
                SkillTables.axesArmorImpactChance(skillLevel),
                SkillTables.axesArmorImpactSeconds(skillLevel)
            );
            case IRON_ARM -> String.format(
                "Passive: Iron Arm Style | chance %.1f%%",
                SkillTables.unarmedIronArmChance(skillLevel)
            );
            case HEAVY_HANDS -> String.format(
                "Passive: Heavy Hands | +%.1f unarmed damage",
                SkillTables.unarmedBaseDamageBonus(skillLevel)
            );
            case FLASH_INSIGHT -> String.format(
                "Passive: Flash Insight | Black Flash chance %.1f%%",
                SkillTables.unarmedBlackFlashChance(skillLevel)
            );
            case DAZE -> String.format(
                "Passive: Daze | chance %.1f%% | duration %ds",
                SkillTables.archeryDazeChance(skillLevel),
                SkillTables.archeryDazeSeconds(skillLevel)
            );
            case GREEN_THUMB -> String.format(
                "Passive: Green Thumb | replant chance %.1f%%",
                SkillTables.herbalismGreenThumbChance(skillLevel)
            );
            case DOUBLE_DROPS -> String.format(
                "Passive: Double Drops | crop bonus chance %.1f%%",
                SkillTables.herbalismDoubleDropsChance(skillLevel)
            );
            case FARMERS_DIET -> String.format(
                "Passive: Farmer's Diet | +%d nutrition",
                SkillTables.herbalismFarmersDietBonusNutrition(skillLevel)
            );
            case ALCHEMISTS_BOUNTY -> String.format(
                "Passive: Alchemist's Bounty | bonus potion chance %.1f%%",
                SkillTables.alchemyPotionBountyChance(skillLevel)
            );
            case REPAIR_MASTERY -> String.format(
                "Passive: Repair Mastery | refund chance %.1f%% | refund up to %d level(s)",
                SkillTables.repairMasteryChance(skillLevel),
                SkillTables.repairMasteryRefundLevels(skillLevel, 3)
            );
            case SECOND_SMELT -> String.format(
                "Passive: Second Smelt | bonus output chance %.1f%%",
                SkillTables.smeltingSecondSmeltChance(skillLevel)
            );
            case MENTOR -> String.format(
                "Passive: Mentor | +%.1f%% battle experience",
                SkillTables.trainingBattleExperienceBonusPercent(skillLevel)
            );
            case BATTLE_BOND -> String.format(
                "Passive: Battle Bond | +%d friendship",
                SkillTables.trainingBattleBondFriendshipBonus(skillLevel)
            );
            case SECOND_WIND -> String.format(
                "Passive: Second Wind | chance %.1f%%",
                SkillTables.trainingSecondWindChance(skillLevel)
            );
            case STEADY_HAND -> String.format(
                "Passive: Steady Hand | +%.1f%% catch rate",
                SkillTables.captureCatchRateBonusPercent(skillLevel)
            );
            case BALL_SALVAGE -> String.format(
                "Passive: Ball Salvage | chance %.1f%%",
                SkillTables.captureBallSalvageChance(skillLevel)
            );
            case CRITICAL_EYE -> String.format(
                "Passive: Critical Eye | chance %.1f%%",
                SkillTables.captureCriticalEyeChance(skillLevel)
            );
            case WARM_NEST -> String.format(
                "Passive: Warm Nest | +%d friendship",
                SkillTables.breedingWarmNestFriendshipBonus(skillLevel)
            );
            case NURTURING -> String.format(
                "Passive: Nurturing | +%d friendship",
                SkillTables.breedingEggFriendshipBonus(skillLevel)
            );
            case PERFECT_POTENTIAL -> String.format(
                "Passive: Perfect Potential | chance %.3f%%",
                SkillTables.breedingPerfectPotentialChance(skillLevel)
            );
            default -> "Passive: " + passive.displayName();
        };
    }

    private static String xpSource(SkillType skillType) {
        return switch (skillType) {
            case MINING -> "pickaxe mining";
            case WOODCUTTING -> "axe wood blocks";
            case EXCAVATION -> "shovel digging blocks";
            case ACROBATICS -> "surviving falls and rolling";
            case FISHING -> "catching fish";
            case SWORDS -> "damaging enemies with swords";
            case AXES -> "damaging enemies with axes";
            case UNARMED -> "damaging enemies bare-handed";
            case ARCHERY -> "hitting enemies with arrows";
            case HERBALISM -> "harvesting crops and plants";
            case ALCHEMY -> "brewing and collecting finished potions";
            case REPAIR -> "repairing damaged tools and gear at an anvil";
            case SMELTING -> "taking finished smelted output from furnaces";
            case TRAINING -> "winning Cobblemon battles";
            case CAPTURE -> "successful pokemon captures";
            case BREEDING -> "egg collection and egg hatching";
            case ENCHANTING -> "enchanting at a table and adding books at an anvil";
            case RIDING -> "riding Pokemon";
        };
    }

    private static int showTypeSpecialist(ServerPlayer player) {
        String type = SkillManager.getInstance().getProfile(player).getTypeSpecialist();
        player.sendSystemMessage(type == null
            ? Messages.of("type_specialist.none")
            : Messages.of("type_specialist.current", type));
        return 1;
    }

    private static int setTypeSpecialist(ServerPlayer player, String type) {
        if (type != null) {
            String normalized = type.toLowerCase();
            if (!typeSuggestions().contains(normalized)) {
                player.sendSystemMessage(Messages.of("type_specialist.unknown", type));
                return 0;
            }
            type = normalized;
        }
        SkillManager.getInstance().setTypeSpecialist(player, type);
        player.sendSystemMessage(type == null
            ? Messages.of("type_specialist.cleared")
            : Messages.of("type_specialist.set", type));
        return 1;
    }

    private static List<String> typeSuggestions() {
        List<String> types = new ArrayList<>();
        for (ElementalType type : ElementalTypes.all()) {
            types.add(type.getShowdownId());
        }
        return types;
    }

    private static List<String> skillSuggestions(boolean includeAll) {
        List<String> suggestions = new ArrayList<>();
        if (includeAll) {
            suggestions.add("all");
        }
        for (SkillType skillType : SkillType.values()) {
            suggestions.add(skillType.name().toLowerCase());
        }
        return suggestions;
    }

    private static List<String> abilitySuggestions() {
        List<String> suggestions = new ArrayList<>();
        for (AbilityType ability : AbilityType.values()) {
            suggestions.add(ability.name().toLowerCase());
        }
        return suggestions;
    }
}
