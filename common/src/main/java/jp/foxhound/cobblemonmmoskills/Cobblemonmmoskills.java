package jp.foxhound.cobblemonmmoskills;

import jp.foxhound.cobblemonmmoskills.integration.CobblemonBreedingEvents;
import jp.foxhound.cobblemonmmoskills.integration.CobblemonCaptureEvents;
import jp.foxhound.cobblemonmmoskills.integration.CobblemonHerbalismEvents;
import jp.foxhound.cobblemonmmoskills.integration.CobblemonTrainingEvents;
import jp.foxhound.cobblemonmmoskills.integration.BattlePlusCompat;
import jp.foxhound.cobblemonmmoskills.integration.CobblemonPerkEvents;
import jp.foxhound.cobblemonmmoskills.integration.EconomyPlusCompat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Cobblemonmmoskills {
    public static final String MOD_ID = "cobblemonmmoskills";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private Cobblemonmmoskills() {
    }

    public static void initializeCommon() {
        CobblemonTrainingEvents.register();
        CobblemonCaptureEvents.register();
        CobblemonBreedingEvents.register();
        CobblemonHerbalismEvents.register();
        CobblemonPerkEvents.register();
        BattlePlusCompat.init();
        EconomyPlusCompat.init();
    }
}
