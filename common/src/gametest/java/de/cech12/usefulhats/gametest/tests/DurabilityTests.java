package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.KnownIssues;
import de.cech12.usefulhats.gametest.Platforms;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.Map;
import java.util.Set;

/**
 * Durability and breaking of the hats. The shulker helmet is used for the common rules: it is damaged every second.
 */
public final class DurabilityTests {

    private static final Map<String, Integer> DURABILITY = Map.ofEntries(Map.entry(Hats.AQUANAUT_HELMET, 600), Map.entry(Hats.BUNNY_EARS, 450),
            Map.entry(Hats.CHOPPING_HAT, 300), Map.entry(Hats.ENDER_HELMET, 80), Map.entry(Hats.HALO, 600), Map.entry(Hats.LUCKY_HAT, 300),
            Map.entry(Hats.MINING_HAT, 450), Map.entry(Hats.MUSHROOM_HAT, 80), Map.entry(Hats.POSTMAN_HAT, 600), Map.entry(Hats.SHULKER_HELMET, 600),
            Map.entry(Hats.STOCKING_CAP, 600), Map.entry(Hats.STRAW_HAT, 300), Map.entry(Hats.WING_HELMET, 600));

    private DurabilityTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("durability/is_configurable", DurabilityTests::isConfigurable);
        tests.add("durability/unbreakable", DurabilityTests::unbreakable);
        tests.add("durability/hat_breaks", DurabilityTests::hatBreaks);
        tests.add("durability/damage_can_be_disabled", DurabilityTests::damageCanBeDisabled);
        tests.add("durability/creative_mode", DurabilityTests::creativeMode);
        tests.add("durability/stocking_cap", DurabilityTests::stockingCap);
    }

    /** Existing hats use a changed durability, too. */
    public static void isConfigurable(GameTestHelper helper) {
        for (String name : Hats.ALL) {
            ItemStack hat = Hats.stack(name);
            helper.assertTrue(hat.isDamageableItem(), name + " cannot be damaged");
            KnownIssues.check(helper, ConfigTests.KI_STRAW_HAT, name.equals(Hats.STRAW_HAT) ? Set.of(Platforms.FORGE, Platforms.NEOFORGE) : Set.of(), () ->
                    TestUtils.assertEquals(helper, hat.getMaxDamage(), DURABILITY.get(name), "durability of " + name));
            Config.with(Hats.option(name, "DURABILITY"), 7, () -> TestUtils.assertEquals(helper, hat.getMaxDamage(), 7, "changed durability of " + name));
        }
        helper.assertTrue(new ItemStack(net.minecraft.world.item.Items.IRON_HELMET).isDamageableItem(), "other items cannot be damaged any more");
        helper.assertFalse(new ItemStack(net.minecraft.world.item.Items.STICK).isDamageableItem(), "sticks can be damaged");
        helper.succeed();
    }

    public static void unbreakable(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.SHULKER_HELMET);
        hat.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        helper.assertFalse(hat.isDamageableItem(), "an unbreakable hat can be damaged");
        Hats.tick(Hats.wearing(helper, hat), 40);
        Hats.assertDamage(helper, hat, 0, "with the component unbreakable");
        helper.succeed();
    }

    public static void hatBreaks(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.SHULKER_HELMET);
        var stat = Stats.ITEM_BROKEN.get(hat.getItem());
        Config.with("SHULKER_HELMET_DURABILITY", 3, () -> {
            var player = Hats.wearing(helper, hat);
            Hats.tick(player, 40);
            Hats.assertDamage(helper, hat, 2, "after two seconds");
            helper.assertFalse(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "the hat broke too early");
            Hats.tick(player, 20);
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "the hat did not break: " + TestUtils.describe(hat));
            helper.assertTrue(player.getStats().getValue(stat) >= 1, "the statistic was not increased");
        });
        helper.succeed();
    }

    public static void damageCanBeDisabled(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.SHULKER_HELMET);
        Config.with("SHULKER_HELMET_DAMAGE_ENABLED", false, () -> Hats.tick(Hats.wearing(helper, hat), 60));
        Hats.assertDamage(helper, hat, 0, "with disabled damage");
        helper.succeed();
    }

    public static void creativeMode(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.SHULKER_HELMET);
        var player = TestUtils.player(helper, GameType.CREATIVE, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        Hats.tick(player, 60);
        Hats.assertDamage(helper, hat, 0, "in creative mode");
        helper.succeed();
    }

    /** The stocking cap has no effect and is damaged by chance (on average every 1000 ticks). */
    public static void stockingCap(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.STOCKING_CAP);
        ItemStack other = Hats.stack(Hats.STOCKING_CAP);
        var player = Hats.wearing(helper, hat);
        hat.setDamageValue(0);
        for (int i = 0; i < 100000; i++) {
            hat.inventoryTick(helper.getLevel(), player, EquipmentSlot.HEAD);
            other.inventoryTick(helper.getLevel(), player, null);
        }
        // expected value 100, standard deviation 10
        helper.assertTrue(hat.getDamageValue() >= 40 && hat.getDamageValue() <= 160, "damage after 100000 ticks is " + hat.getDamageValue());
        Hats.assertDamage(helper, other, 0, "in the inventory");
        helper.succeed();
    }

}
