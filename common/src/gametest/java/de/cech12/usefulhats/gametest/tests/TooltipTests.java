package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.Resources;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The tooltips describe the effect of a hat with its config values and its enchantment.
 */
public final class TooltipTests {

    private TooltipTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("tooltip/default", TooltipTests::defaultTooltips);
        tests.add("tooltip/efficiency", TooltipTests::efficiency);
        tests.add("tooltip/config", TooltipTests::config);
    }

    /** Lines below "When on Head:" (or below the name) without colors and enchantments. */
    static List<String> tooltip(GameTestHelper helper, ItemStack hat) {
        List<String> lines = hat.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL).stream()
                .map(line -> Resources.english(line).replaceAll("§.", ""))
                .filter(line -> !line.startsWith("Efficiency ")).toList();
        return lines.contains("When on Head:") ? lines.subList(lines.indexOf("When on Head:") + 1, lines.size()) : lines.subList(1, lines.size());
    }

    private static void assertTooltip(GameTestHelper helper, ItemStack hat, String... lines) {
        TestUtils.assertEquals(helper, tooltip(helper, hat), Arrays.asList(lines), "tooltip of " + hat);
    }

    public static void defaultTooltips(GameTestHelper helper) {
        assertTooltip(helper, Hats.stack(Hats.AQUANAUT_HELMET), "You get Conduit Power effect for 60 seconds.");
        assertTooltip(helper, Hats.stack(Hats.BUNNY_EARS), "You get Jump Boost effect.", "Eating is 2 times faster.");
        assertTooltip(helper, Hats.stack(Hats.CHOPPING_HAT), "Chopping with an axe is 20% faster. (stackable with enchantments and potions)");
        assertTooltip(helper, Hats.stack(Hats.ENDER_HELMET), "Hold the helmet in your hand and sneak right click to define the teleport position.");
        assertTooltip(helper, Hats.stack(Hats.HALO), "No mob except bosses attacks you.", "But beware of the Nether.");
        assertTooltip(helper, Hats.stack(Hats.LUCKY_HAT), "You get Luck effect.", "But after fishing or killing a mob you get Bad Luck effect for 10 seconds.");
        assertTooltip(helper, Hats.stack(Hats.MINING_HAT), "Mining with a pickaxe is 20% faster. (stackable with enchantments and potions)", "While holding a pickaxe you get Night Vision effect in dark areas.");
        assertTooltip(helper, Hats.stack(Hats.MUSHROOM_HAT), "When you are hungry, you take a bite out of this hat.");
        assertTooltip(helper, Hats.stack(Hats.POSTMAN_HAT), "While sprinting you get Speed effect.", "But you get also Hunger effect.");
        assertTooltip(helper, Hats.stack(Hats.SHULKER_HELMET), "You get Levitation effect.");
        assertTooltip(helper, Hats.stack(Hats.STOCKING_CAP));
        assertTooltip(helper, Hats.stack(Hats.STRAW_HAT), "Digging with a shovel or mining with a hoe is 20% faster. (stackable with enchantments and potions)");
        assertTooltip(helper, Hats.stack(Hats.WING_HELMET), "While falling you get Slow Falling effect.", "Sometimes the helmet is afraid of monsters and flies away.");
        helper.succeed();
    }

    public static void efficiency(GameTestHelper helper) {
        assertTooltip(helper, Hats.stack(helper, Hats.AQUANAUT_HELMET, 3), "You get Conduit Power effect for 240 seconds.");
        assertTooltip(helper, Hats.stack(helper, Hats.BUNNY_EARS, 2), "You get Jump Boost III effect.", "Eating is 4 times faster.");
        assertTooltip(helper, Hats.stack(helper, Hats.CHOPPING_HAT, 5), "Chopping with an axe is 150% faster. (stackable with enchantments and potions)");
        assertTooltip(helper, Hats.stack(helper, Hats.LUCKY_HAT, 1), "You get Luck II effect.", "But after fishing or killing a mob you get Bad Luck effect for 10 seconds.");
        assertTooltip(helper, Hats.stack(helper, Hats.MINING_HAT, 4), "Mining with a pickaxe is 100% faster. (stackable with enchantments and potions)", "While holding a pickaxe you get Night Vision effect in dark areas.");
        assertTooltip(helper, Hats.stack(helper, Hats.POSTMAN_HAT, 3), "While sprinting you get Speed IV effect.", "But you get also Hunger effect.");
        assertTooltip(helper, Hats.stack(helper, Hats.SHULKER_HELMET, 4), "You get Levitation V effect.");
        assertTooltip(helper, Hats.stack(helper, Hats.STRAW_HAT, 1), "Digging with a shovel or mining with a hoe is 40% faster. (stackable with enchantments and potions)");
        helper.succeed();
    }

    /** Disabled effects are not mentioned. */
    public static void config(GameTestHelper helper) {
        Config.with(Map.of("BUNNY_EARS_EAT_BOOST_ENABLED", false, "BUNNY_EARS_JUMP_BOOST_ENABLED", false, "LUCKY_HAT_UNLUCK_ENABLED", false,
                "MINING_HAT_NIGHT_VISION_ENABLED", false, "POSTMAN_HAT_HUNGER_ENABLED", false, "WING_HELMET_LEVITATION_ENABLED", false,
                "MINING_HAT_SPEED_WITH_EFFICIENCY_0", 0.35, "AQUANAUT_HELMET_EFFECT_TIME_WITH_EFFICIENCY_0", 10), () -> {
            assertTooltip(helper, Hats.stack(Hats.AQUANAUT_HELMET), "You get Conduit Power effect for 10 seconds.");
            assertTooltip(helper, Hats.stack(Hats.BUNNY_EARS));
            assertTooltip(helper, Hats.stack(Hats.LUCKY_HAT), "You get Luck effect.");
            assertTooltip(helper, Hats.stack(Hats.MINING_HAT), "Mining with a pickaxe is 35% faster. (stackable with enchantments and potions)");
            assertTooltip(helper, Hats.stack(Hats.POSTMAN_HAT), "While sprinting you get Speed effect.");
            assertTooltip(helper, Hats.stack(Hats.WING_HELMET), "While falling you get Slow Falling effect.");
        });
        helper.succeed();
    }

}
