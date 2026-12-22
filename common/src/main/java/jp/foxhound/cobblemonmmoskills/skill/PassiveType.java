package jp.foxhound.cobblemonmmoskills.skill;

/**
 * Passive perks. Each skill starts with its base passive; every other passive is unlocked only by prestige.
 * {@code legacyUnlockLevel} is the 2.x unlock level, kept only to migrate old save data; perks added in 3.0.0 have
 * none, so old data never unlocks them.
 */
public enum PassiveType implements SkillPerk {
    MINING_DOUBLE_DROPS(SkillType.MINING, "Double Drops", true, 1),
    STONE_COLLECTOR(SkillType.MINING, "Stone Collector"),
    DEEP_MINER(SkillType.MINING, "Deep Miner"),

    HARVEST_LUMBER(SkillType.WOODCUTTING, "Harvest Lumber", true, 1),
    FORESTER(SkillType.WOODCUTTING, "Forester"),
    LEAF_BLOWER(SkillType.WOODCUTTING, "Leaf Blower"),
    APRICORN_KEEPER(SkillType.WOODCUTTING, "Apricorn Keeper"),
    LUMBERJACKS_RHYTHM(SkillType.WOODCUTTING, "Lumberjack's Rhythm"),

    ARCHAEOLOGY(SkillType.EXCAVATION, "Archaeology", true, 1),
    FOSSIL_HUNTER(SkillType.EXCAVATION, "Fossil Hunter"),
    CLAY_SPECIALIST(SkillType.EXCAVATION, "Clay Specialist"),

    ROLL(SkillType.ACROBATICS, "Roll", true, 1),
    DODGE(SkillType.ACROBATICS, "Dodge"),
    GRACEFUL_ROLL(SkillType.ACROBATICS, "Graceful Roll"),

    TREASURE_HUNTER(SkillType.FISHING, "Treasure Hunter", true, 1),
    SHINY_LURE(SkillType.FISHING, "Shiny Lure"),
    LURE_MASTER(SkillType.FISHING, "Lure Master"),
    ANGLERS_BAIT(SkillType.FISHING, "Angler's Bait"),
    FISHERMANS_DIET(SkillType.FISHING, "Fisherman's Diet"),

    BLEED(SkillType.SWORDS, "Bleed", true, 1),
    COUNTER_ATTACK(SkillType.SWORDS, "Counter Attack"),
    EXECUTIONER(SkillType.SWORDS, "Executioner"),
    SWEEPING_MASTERY(SkillType.SWORDS, "Sweeping Mastery"),

    ARMOR_IMPACT(SkillType.AXES, "Armor Impact", true, 1),
    SHIELD_BREAKER(SkillType.AXES, "Shield Breaker"),
    CRITICAL_EDGE(SkillType.AXES, "Critical Edge"),
    GREATER_IMPACT(SkillType.AXES, "Greater Impact"),
    WOODSMANS_STRENGTH(SkillType.AXES, "Woodsman's Strength"),

    GREEN_THUMB(SkillType.HERBALISM, "Green Thumb", true, 1),
    DOUBLE_DROPS(SkillType.HERBALISM, "Double Drops", false, 100),
    FARMERS_DIET(SkillType.HERBALISM, "Farmer's Diet", false, 250),
    MINT_MASTER(SkillType.HERBALISM, "Mint Master"),
    FORAGER(SkillType.HERBALISM, "Forager"),

    ALCHEMISTS_BOUNTY(SkillType.ALCHEMY, "Alchemist's Bounty", true, 1),
    EXTENDED_BREW(SkillType.ALCHEMY, "Extended Brew"),
    CATALYST(SkillType.ALCHEMY, "Catalyst"),
    SPLASH_SPECIALIST(SkillType.ALCHEMY, "Splash Specialist"),

    REPAIR_MASTERY(SkillType.REPAIR, "Repair Mastery", true, 1),
    SALVAGE(SkillType.REPAIR, "Salvage"),
    SUPER_REPAIR(SkillType.REPAIR, "Super Repair"),
    COST_CAP(SkillType.REPAIR, "Cost Cap"),

    SECOND_SMELT(SkillType.SMELTING, "Second Smelt", true, 1),
    VANILLA_XP_BOOST(SkillType.SMELTING, "Vanilla XP Boost"),

    MENTOR(SkillType.TRAINING, "Mentor", true, 1),
    BATTLE_BOND(SkillType.TRAINING, "Battle Bond", false, 100),
    SECOND_WIND(SkillType.TRAINING, "Second Wind", false, 250),
    RIVAL_SPIRIT(SkillType.TRAINING, "Rival Spirit"),
    TYPE_SPECIALIST(SkillType.TRAINING, "Type Specialist"),
    EV_COACH(SkillType.TRAINING, "EV Coach"),
    PRIZE_MONEY(SkillType.TRAINING, "Prize Money"),
    FACILITY_ACE(SkillType.TRAINING, "Facility Ace"),

    STEADY_HAND(SkillType.CAPTURE, "Steady Hand", true, 1),
    BALL_SALVAGE(SkillType.CAPTURE, "Ball Salvage", false, 100),
    CRITICAL_EYE(SkillType.CAPTURE, "Critical Eye", false, 250),
    SHINY_CHARM(SkillType.CAPTURE, "Shiny Charm"),
    POKEDEX_HUNTER(SkillType.CAPTURE, "Pokédex Hunter"),
    SHINY_SENSE(SkillType.CAPTURE, "Shiny Sense"),
    BALL_CRAFTER(SkillType.CAPTURE, "Ball Crafter"),
    BOUNTY_HUNTER(SkillType.CAPTURE, "Bounty Hunter"),

    IRON_ARM(SkillType.UNARMED, "Iron Arm Style", false, 5),
    HEAVY_HANDS(SkillType.UNARMED, "Heavy Hands", true, 5),
    FLASH_INSIGHT(SkillType.UNARMED, "Flash Insight", false, 25),
    DISARM(SkillType.UNARMED, "Disarm"),
    ARROW_DEFLECT(SkillType.UNARMED, "Arrow Deflect"),
    COMBO(SkillType.UNARMED, "Combo"),

    DAZE(SkillType.ARCHERY, "Daze", true, 1),
    ARROW_RETRIEVAL(SkillType.ARCHERY, "Arrow Retrieval"),
    LONG_SHOT(SkillType.ARCHERY, "Long Shot"),
    QUICK_DRAW(SkillType.ARCHERY, "Quick Draw"),
    PIERCING_SHOT(SkillType.ARCHERY, "Piercing Shot"),

    WARM_NEST(SkillType.BREEDING, "Warm Nest", true, 1),
    NURTURING(SkillType.BREEDING, "Nurturing", false, 100),
    PERFECT_POTENTIAL(SkillType.BREEDING, "Perfect Potential", false, 300),
    HIDDEN_TALENT(SkillType.BREEDING, "Hidden Talent"),
    LUCKY_EGG(SkillType.BREEDING, "Lucky Egg"),

    ARCANE_DISCOUNT(SkillType.ENCHANTING, "Arcane Discount", true, Integer.MAX_VALUE),
    LAPIS_SAVER(SkillType.ENCHANTING, "Lapis Saver"),
    BOOKWORM(SkillType.ENCHANTING, "Bookworm"),
    DISENCHANT(SkillType.ENCHANTING, "Disenchant"),

    STAMINA_SAVER(SkillType.RIDING, "Stamina Saver", true, Integer.MAX_VALUE),
    QUICK_RECOVERY(SkillType.RIDING, "Quick Recovery"),
    RIDERS_BOND(SkillType.RIDING, "Rider's Bond");

    private final SkillType skillType;
    private final String displayName;
    private final boolean base;
    private final int legacyUnlockLevel;

    PassiveType(SkillType skillType, String displayName) {
        this(skillType, displayName, false, Integer.MAX_VALUE);
    }

    PassiveType(SkillType skillType, String displayName, boolean base, int legacyUnlockLevel) {
        this.skillType = skillType;
        this.displayName = displayName;
        this.base = base;
        this.legacyUnlockLevel = legacyUnlockLevel;
    }

    public SkillType skillType() {
        return skillType;
    }

    public String displayName() {
        return displayName;
    }

    /** Whether every player has this passive from the start. */
    public boolean isBase() {
        return base;
    }

    /** The level that unlocked this passive in 2.x. Only used to migrate old save data. */
    public int legacyUnlockLevel() {
        return legacyUnlockLevel;
    }
}
