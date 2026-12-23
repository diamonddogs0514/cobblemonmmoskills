package jp.foxhound.cobblemonmmoskills.gametest;

import java.io.File;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Registers the shared game tests on NeoForge. Development only: not part of the release jar. */
@Mod("cobblemonmmoskills_gametest")
public final class NeoForgeGameTestMod {
    public NeoForgeGameTestMod(IEventBus modBus) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient() && ClientCheck.enabled()) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> ClientCheck.tick());
        }
        modBus.addListener((RegisterGameTestsEvent event) -> {
            event.register(AllGameTests.class);
            String report = System.getProperty("cobblemonmmoskills.gametest.report");
            if (report != null) {
                try {
                    new File(report).getParentFile().mkdirs();
                    GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(new File(report)));
                } catch (Exception error) {
                    throw new IllegalStateException(error);
                }
            }
        });
    }
}
