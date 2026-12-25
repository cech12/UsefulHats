package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Bunny ears (faster eating) and mushroom hat (eaten by its owner).
 */
public final class FoodTests {

    private FoodTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("food/bunny_ears_eat_faster", FoodTests::bunnyEarsEatFaster);
        tests.add("food/bunny_ears_eat_boost_can_be_disabled", FoodTests::bunnyEarsEatBoostCanBeDisabled);
        tests.add("food/bunny_ears_other_items", FoodTests::bunnyEarsOtherItems);
        tests.add("food/mushroom_hat", FoodTests::mushroomHat);
        tests.add("food/mushroom_hat_eat_interval", FoodTests::mushroomHatEatInterval);
    }

    private static int useTime(GameTestHelper helper, ItemStack hat, Item food) {
        var player = Hats.wearing(helper, hat, new ItemStack(food));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        return player.getUseItemRemainingTicks();
    }

    public static void bunnyEarsEatFaster(GameTestHelper helper) {
        TestUtils.assertEquals(helper, useTime(helper, ItemStack.EMPTY, Items.BREAD), 32, "time to eat without hat");
        for (int efficiency = 0; efficiency <= 5; efficiency++) {
            ItemStack hat = Hats.stack(helper, Hats.BUNNY_EARS, efficiency);
            TestUtils.assertEquals(helper, useTime(helper, hat, Items.BREAD), 32 / (efficiency + 2), "time to eat with efficiency " + efficiency);
            Hats.assertDamage(helper, hat, 1, "after eating");
        }
        // really eat it
        var player = Hats.wearing(helper, Hats.stack(Hats.BUNNY_EARS), new ItemStack(Items.BREAD));
        player.getFoodData().setFoodLevel(10);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        Hats.tick(player, 15);
        TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 10, "food level after 15 ticks");
        Hats.tick(player, 1);
        TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 15, "food level after 16 ticks");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the bread was not consumed");
        helper.succeed();
    }

    public static void bunnyEarsEatBoostCanBeDisabled(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.BUNNY_EARS);
        Config.with("BUNNY_EARS_EAT_BOOST_ENABLED", false, () -> TestUtils.assertEquals(helper, useTime(helper, hat, Items.BREAD), 32, "time to eat with the option disabled"));
        Hats.assertDamage(helper, hat, 0, "with the option disabled");
        helper.succeed();
    }

    /** Drinking, bows and shields need the normal time. */
    public static void bunnyEarsOtherItems(GameTestHelper helper) {
        for (Item item : new Item[]{Items.POTION, Items.BOW, Items.SHIELD}) {
            ItemStack hat = Hats.stack(Hats.BUNNY_EARS);
            TestUtils.assertEquals(helper, useTime(helper, hat, item), useTime(helper, ItemStack.EMPTY, item), "time to use " + item);
            Hats.assertDamage(helper, hat, 0, "after using " + item);
        }
        helper.succeed();
    }

    /** A hungry player takes a bite every three seconds. */
    public static void mushroomHat(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.MUSHROOM_HAT);
        var player = Hats.wearing(helper, hat);
        Hats.tick(player, 120);
        Hats.assertDamage(helper, hat, 0, "of a player that is not hungry");
        player.tickCount = 0;
        player.getFoodData().setFoodLevel(18);
        Hats.tick(player, 59);
        TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 18, "food level after 59 ticks");
        Hats.tick(player, 1);
        TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 19, "food level after 60 ticks");
        Hats.assertDamage(helper, hat, 1, "after one bite");
        Hats.tick(player, 180);
        TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 20, "food level after 240 ticks");
        Hats.assertDamage(helper, hat, 2, "after two bites");
        helper.succeed();
    }

    public static void mushroomHatEatInterval(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.MUSHROOM_HAT);
        Config.with("MUSHROOM_HAT_EAT_INTERVAL", 7, () -> {
            var player = Hats.wearing(helper, hat);
            player.getFoodData().setFoodLevel(5);
            Hats.tick(player, 20);
            TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 8, "food level after 21 ticks");
            Hats.assertDamage(helper, hat, 3, "after 21 ticks");
        });
        helper.succeed();
    }

}
