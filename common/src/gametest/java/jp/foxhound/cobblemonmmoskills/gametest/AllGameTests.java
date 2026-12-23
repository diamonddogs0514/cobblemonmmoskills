package jp.foxhound.cobblemonmmoskills.gametest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Rotation;

/**
 * Every in-game test, for Fabric and NeoForge alike. Add a new test class to {@link #CLASSES} and both loaders run it.
 * {@code -PgametestFilter=riding} on the Gradle command line runs only the tests whose name contains "riding".
 */
public class AllGameTests {
    private static final List<Class<?>> CLASSES = new ArrayList<>(List.of(
        MixinGameTests.class,
        PerkGameTests.class,
        RegressionGameTests.class,
        UiGameTests.class,
        RidingGameTests.class,
        BattleGameTests.class,
        CaptureGameTests.class,
        BreedingGameTests.class,
        SkillTreeGameTests.class,
        SkillConfigGameTests.class
    ));

    static {
        if (IntegrationGameTests.enabled()) {
            CLASSES.add(IntegrationGameTests.class);
        }
    }

    @GameTestGenerator
    public Collection<TestFunction> all() {
        String filter = System.getProperty("cobblemonmmoskills.gametest.filter", "").toLowerCase(Locale.ROOT);
        List<TestFunction> tests = new ArrayList<>();
        for (Class<?> type : CLASSES) {
            for (Method method : type.getDeclaredMethods()) {
                GameTest test = method.getAnnotation(GameTest.class);
                String name = (type.getSimpleName() + "." + method.getName()).toLowerCase(Locale.ROOT);
                if (test == null || !name.contains(filter)) {
                    continue;
                }
                tests.add(new TestFunction(test.batch(), name, test.template(), Rotation.NONE, test.timeoutTicks(),
                    test.setupTicks(), test.required(), test.manualOnly(), test.attempts(), test.requiredSuccesses(),
                    test.skyAccess(), helper -> invoke(type, method, helper)));
            }
        }
        if (tests.isEmpty()) {
            throw new IllegalStateException("No game test matches the filter '" + filter + "'");
        }
        return tests;
    }

    private static void invoke(Class<?> type, Method method, GameTestHelper helper) {
        try {
            method.invoke(type.getDeclaredConstructor().newInstance(), helper);
        } catch (InvocationTargetException error) {
            if (error.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            if (error.getCause() instanceof Error cause) {
                throw cause;
            }
            throw new RuntimeException(error.getCause());
        } catch (ReflectiveOperationException error) {
            throw new RuntimeException(error);
        }
    }
}
