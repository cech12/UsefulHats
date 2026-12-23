package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.GameTestPlatform;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.KnownIssues;
import de.cech12.usefulhats.gametest.Platforms;
import de.cech12.usefulhats.gametest.Resources;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import de.cech12.usefulhats.platform.Services;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/**
 * Defaults, ranges and tooltips of the config options.
 */
public final class ConfigTests {

    /** Documented range and default of a number option with the method of the config service that reads it. */
    private record Number(double min, double max, double defaultValue, DoubleSupplier getter) {}

    private ConfigTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("config/default_values", ConfigTests::defaultValues);
        tests.add("config/default_values_while_not_loaded", ConfigTests::defaultValuesWhileNotLoaded);
        tests.add("config/every_option_is_used", ConfigTests::everyOptionIsUsed);
        tests.add("config/values_are_limited", ConfigTests::valuesAreLimited);
        tests.add("config/tooltips_show_defaults_and_ranges", ConfigTests::tooltipsShowDefaultsAndRanges);
    }

    static final String KI_STRAW_HAT = "KI-6: the default durability of the straw hat is wrong";
    static final String KI_AQUANAUT_HELMET = "KI-7: the effect times of the aquanaut helmet for Efficiency IV and V are ignored";

    /** Loaders on which the option has no effect. */
    private static Set<String> ignoredOn(String option) {
        return option.equals("AQUANAUT_HELMET_EFFECT_TIME_WITH_EFFICIENCY_4") || option.equals("AQUANAUT_HELMET_EFFECT_TIME_WITH_EFFICIENCY_5") ? Set.of(Platforms.FORGE) : Set.of();
    }

    /** All number options. The Fabric config stores the speeds as percent, the test adapter converts them. */
    private static Map<String, Number> numbers() {
        Map<String, Number> numbers = new LinkedHashMap<>();
        numbers.put("AQUANAUT_HELMET_DURABILITY", new Number(1, 10000, 600, Services.CONFIG::getAquanautHelmetDurability));
        numbers.put("BUNNY_EARS_DURABILITY", new Number(1, 10000, 450, Services.CONFIG::getBunnyEarsDurability));
        numbers.put("CHOPPING_HAT_DURABILITY", new Number(1, 10000, 300, Services.CONFIG::getChoppingHatDurability));
        numbers.put("ENDER_HELMET_DURABILITY", new Number(1, 10000, 80, Services.CONFIG::getEnderHelmetDurability));
        numbers.put("HALO_DURABILITY", new Number(1, 10000, 600, Services.CONFIG::getHaloDurability));
        numbers.put("LUCKY_HAT_DURABILITY", new Number(1, 10000, 300, Services.CONFIG::getLuckyHatDurability));
        numbers.put("MINING_HAT_DURABILITY", new Number(1, 10000, 450, Services.CONFIG::getMiningHatDurability));
        numbers.put("MUSHROOM_HAT_DURABILITY", new Number(1, 10000, 80, Services.CONFIG::getMushroomHatDurability));
        numbers.put("POSTMAN_HAT_DURABILITY", new Number(1, 10000, 600, Services.CONFIG::getPostmanHatDurability));
        numbers.put("SHULKER_HELMET_DURABILITY", new Number(1, 10000, 600, Services.CONFIG::getShulkerHelmetDurability));
        numbers.put("STOCKING_CAP_DURABILITY", new Number(1, 10000, 600, Services.CONFIG::getStockingCapDurability));
        numbers.put("STRAW_HAT_DURABILITY", new Number(1, 10000, 300, Services.CONFIG::getStrawHatDurability));
        numbers.put("WING_HELMET_DURABILITY", new Number(1, 10000, 600, Services.CONFIG::getWingHelmetDurability));
        numbers.put("MUSHROOM_HAT_EAT_INTERVAL", new Number(1, 10000, 60, Services.CONFIG::getMushroomHatEatInterval));
        double[] speeds = {0.2, 0.4, 0.6, 0.8, 1.0, 1.5};
        for (int i = 0; i <= 5; i++) {
            int level = i;
            numbers.put("AQUANAUT_HELMET_EFFECT_TIME_WITH_EFFICIENCY_" + i, new Number(10, 120 + i * 60, 60 + i * 60, () -> Services.CONFIG.getAquanautHelmetEffectTimeWithEfficiency(level)));
            numbers.put("CHOPPING_HAT_SPEED_WITH_EFFICIENCY_" + i, new Number(0, 5, speeds[i], () -> Services.CONFIG.getChoppingHatSpeedWithEfficiency(level)));
            numbers.put("MINING_HAT_SPEED_WITH_EFFICIENCY_" + i, new Number(0, 5, speeds[i], () -> Services.CONFIG.getMiningHatSpeedWithEfficiency(level)));
            numbers.put("STRAW_HAT_SPEED_WITH_EFFICIENCY_" + i, new Number(0, 5, speeds[i], () -> Services.CONFIG.getStrawHatSpeedWithEfficiency(level)));
        }
        return numbers;
    }

    /** All switches, they are enabled by default. */
    private static Map<String, BooleanSupplier> switches() {
        Map<String, BooleanSupplier> switches = new LinkedHashMap<>();
        switches.put("AQUANAUT_HELMET_DAMAGE_ENABLED", Services.CONFIG::isAquanautHelmetDamageEnabled);
        switches.put("BUNNY_EARS_DAMAGE_ENABLED", Services.CONFIG::isBunnyEarsDamageEnabled);
        switches.put("CHOPPING_HAT_DAMAGE_ENABLED", Services.CONFIG::isChoppingHatDamageEnabled);
        switches.put("ENDER_HELMET_DAMAGE_ENABLED", Services.CONFIG::isEnderHelmetDamageEnabled);
        switches.put("HALO_DAMAGE_ENABLED", Services.CONFIG::isHaloDamageEnabled);
        switches.put("LUCKY_HAT_DAMAGE_ENABLED", Services.CONFIG::isLuckyHatDamageEnabled);
        switches.put("MINING_HAT_DAMAGE_ENABLED", Services.CONFIG::isMiningHatDamageEnabled);
        switches.put("MUSHROOM_HAT_DAMAGE_ENABLED", Services.CONFIG::isMushroomHatDamageEnabled);
        switches.put("POSTMAN_HAT_DAMAGE_ENABLED", Services.CONFIG::isPostmanHatDamageEnabled);
        switches.put("SHULKER_HELMET_DAMAGE_ENABLED", Services.CONFIG::isShulkerHelmetDamageEnabled);
        switches.put("STOCKING_CAP_DAMAGE_ENABLED", Services.CONFIG::isStockingCapDamageEnabled);
        switches.put("STRAW_HAT_DAMAGE_ENABLED", Services.CONFIG::isStrawHatDamageEnabled);
        switches.put("WING_HELMET_DAMAGE_ENABLED", Services.CONFIG::isWingHelmetDamageEnabled);
        switches.put("BUNNY_EARS_EAT_BOOST_ENABLED", Services.CONFIG::isBunnyEarsEatBoostEnabled);
        switches.put("BUNNY_EARS_JUMP_BOOST_ENABLED", Services.CONFIG::isBunnyEarsJumpBoostEnabled);
        switches.put("ENDER_HELMET_INTERDIMENSIONAL_ENABLED", Services.CONFIG::isEnderHelmetInterdimensionalEnabled);
        switches.put("LUCKY_HAT_UNLUCK_ENABLED", Services.CONFIG::isLuckyHatUnluckEnabled);
        switches.put("MINING_HAT_NIGHT_VISION_ENABLED", Services.CONFIG::isMiningHatNightVisionEnabled);
        switches.put("POSTMAN_HAT_HUNGER_ENABLED", Services.CONFIG::isPostmanHatHungerEnabled);
        switches.put("WING_HELMET_LEVITATION_ENABLED", Services.CONFIG::isWingHelmetLevitationEnabled);
        return switches;
    }

    /** Values that the config service of the mod returns right now, keyed like the config options. */
    private static Map<String, Object> serviceValues() {
        Map<String, Object> values = new HashMap<>();
        numbers().forEach((option, number) -> values.put(option, number.getter().getAsDouble()));
        switches().forEach((option, value) -> values.put(option, value.getAsBoolean()));
        return values;
    }

    /** Documented defaults (config descriptions). */
    private static Map<String, Object> defaults() {
        Map<String, Object> values = new HashMap<>();
        numbers().forEach((option, number) -> values.put(option, number.defaultValue()));
        switches().forEach((option, value) -> values.put(option, true));
        return values;
    }

    /** Asserts that the config service returns these values for all options. */
    private static void assertValues(GameTestHelper helper, Map<String, Object> expected, String situation) {
        Map<String, Object> actual = serviceValues();
        expected.forEach((option, value) -> KnownIssues.check(helper, KI_AQUANAUT_HELMET, ignoredOn(option), () ->
                TestUtils.assertEquals(helper, actual.get(option), value, option + " " + situation)));
    }

    /** The defaults of the config definition are the documented ones and are used by the test environment "default". */
    public static void defaultValues(GameTestHelper helper) {
        defaults().forEach((option, value) -> {
            KnownIssues.check(helper, KI_STRAW_HAT, option.equals("STRAW_HAT_DURABILITY") ? Set.of(Platforms.FORGE, Platforms.NEOFORGE) : Set.of(), () ->
                    TestUtils.assertEquals(helper, GameTestPlatform.INSTANCE.defaultConfig().get(option), value, "default of " + option));
        });
        TestUtils.assertEquals(helper, GameTestPlatform.INSTANCE.defaultConfig().keySet(), defaults().keySet(), "tested options");
        assertValues(helper, GameTestPlatform.INSTANCE.defaultConfig(), "by default");
        helper.succeed();
    }

    /** Other values than the defaults, all different. */
    private static Map<String, Object> changedValues() {
        Map<String, Object> changed = new HashMap<>();
        numbers().forEach((option, number) -> changed.put(option, option.contains("_SPEED_") ? 2.25 + changed.size() % 10 * 0.25 : 11.0 + changed.size()));
        switches().forEach((option, value) -> changed.put(option, false));
        return changed;
    }

    /** While no config is loaded (main menu, startup), the defaults are used instead of crashing (Forge, NeoForge). */
    public static void defaultValuesWhileNotLoaded(GameTestHelper helper) {
        Config.with(changedValues(), () -> {
            GameTestPlatform.INSTANCE.whileConfigIsNotLoaded(() -> assertValues(helper, defaults(), "without loaded config"));
            assertValues(helper, changedValues(), "after loading the config again");
        });
        helper.succeed();
    }

    private static Map<String, Object> valuesWithoutIgnoredOptions() {
        Map<String, Object> values = serviceValues();
        values.keySet().removeIf(option -> ignoredOn(option).contains(Platforms.current()));
        return values;
    }

    /** Every option changes exactly one value (the hats are not mixed up). */
    public static void everyOptionIsUsed(GameTestHelper helper) {
        Map<String, Object> before = valuesWithoutIgnoredOptions();
        changedValues().forEach((option, value) -> {
            KnownIssues.check(helper, KI_AQUANAUT_HELMET, ignoredOn(option), () -> Config.with(option, value, () ->
                    TestUtils.assertEquals(helper, serviceValues().get(option), value, "value of " + option)));
            if (!ignoredOn(option).contains(Platforms.current())) {
                Map<String, Object> expected = new HashMap<>(before);
                expected.put(option, value);
                Config.with(option, value, () -> TestUtils.assertEquals(helper, valuesWithoutIgnoredOptions(), expected, "values after changing " + option));
            }
        });
        helper.succeed();
    }

    private static double valueOf(String option, Number number, double value) {
        double[] result = new double[1];
        Config.with(option, value, () -> result[0] = number.getter().getAsDouble());
        return result[0];
    }

    /** Values outside the documented ranges are never used. The nearest limit is used instead. */
    public static void valuesAreLimited(GameTestHelper helper) {
        numbers().forEach((option, number) -> KnownIssues.check(helper, KI_AQUANAUT_HELMET, ignoredOn(option), () -> {
            TestUtils.assertEquals(helper, valueOf(option, number, number.min()), number.min(), option + " with its minimum");
            TestUtils.assertEquals(helper, valueOf(option, number, number.max()), number.max(), option + " with its maximum");
            TestUtils.assertEquals(helper, valueOf(option, number, number.min() - 1), number.min(), option + " below its minimum");
            TestUtils.assertEquals(helper, valueOf(option, number, number.max() + 1), number.max(), option + " above its maximum");
        }));
        helper.succeed();
    }

    /** The tooltips in the config screen (Cloth Config, Fabric) show the real defaults and ranges. */
    public static void tooltipsShowDefaultsAndRanges(GameTestHelper helper) {
        for (String hat : Hats.ALL) {
            String category = hat.toUpperCase(Locale.ROOT);
            Resources.assertConfigTooltip(helper, category);
            numbers().forEach((option, number) -> {
                if (option.startsWith(category + "_")) {
                    int unit = option.contains("_SPEED_") ? 100 : 1; // percent
                    Resources.assertConfigTooltip(helper, option.replace(category + "_", category + "."), (int) Math.round(number.min() * unit), (int) Math.round(number.max() * unit), (int) Math.round(number.defaultValue() * unit));
                }
            });
            switches().forEach((option, value) -> {
                if (option.startsWith(category + "_")) {
                    Resources.assertConfigTooltip(helper, option.replace(category + "_", category + "."), "true");
                }
            });
        }
        helper.succeed();
    }

}
