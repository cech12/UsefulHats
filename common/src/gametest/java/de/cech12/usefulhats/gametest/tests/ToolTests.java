package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * Chopping hat, mining hat and straw hat increase the speed of their tools and are damaged by every broken block.
 */
public final class ToolTests {

    /** A hat with a tool and a block for which it works. */
    private record Use(String hat, Item tool, Block block) {}

    private static final List<Use> USES = List.of(
            new Use(Hats.CHOPPING_HAT, Items.IRON_AXE, Blocks.OAK_LOG),
            new Use(Hats.MINING_HAT, Items.IRON_PICKAXE, Blocks.STONE),
            new Use(Hats.STRAW_HAT, Items.IRON_SHOVEL, Blocks.DIRT),
            new Use(Hats.STRAW_HAT, Items.IRON_HOE, Blocks.HAY_BLOCK));

    private ToolTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("tool/speed", ToolTests::speed);
        tests.add("tool/speed_with_efficiency", ToolTests::speedWithEfficiency);
        tests.add("tool/other_tools_and_blocks", ToolTests::otherToolsAndBlocks);
        tests.add("tool/breaking_blocks_damages_the_hat", ToolTests::breakingBlocksDamagesTheHat);
    }

    /** @return speed with the hat divided by the speed without it */
    private static float factor(GameTestHelper helper, ItemStack hat, Item tool, Block block) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, new ItemStack(tool));
        player.setOnGround(true);
        float normal = player.getDestroySpeed(block.defaultBlockState());
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        return player.getDestroySpeed(block.defaultBlockState()) / normal;
    }

    private static void assertFactor(GameTestHelper helper, ItemStack hat, Item tool, Block block, double expected) {
        float factor = factor(helper, hat, tool, block);
        helper.assertTrue(Math.abs(factor - expected) < 0.001, "Expected speed factor " + expected + " with " + hat + ", " + tool + " and " + block + ", but was " + factor);
    }

    public static void speed(GameTestHelper helper) {
        for (Use use : USES) {
            assertFactor(helper, Hats.stack(use.hat), use.tool, use.block, 1.2);
        }
        helper.succeed();
    }

    /** Every level has its own option. Levels above 5 are only possible with commands. */
    public static void speedWithEfficiency(GameTestHelper helper) {
        double[] factors = {1.2, 1.4, 1.6, 1.8, 2.0, 2.5};
        for (Use use : USES) {
            for (int level = 0; level <= 5; level++) {
                ItemStack hat = Hats.stack(helper, use.hat, level);
                assertFactor(helper, hat, use.tool, use.block, factors[level]);
                Config.with(Hats.option(use.hat, "SPEED_WITH_EFFICIENCY_" + level), 3.0, () -> assertFactor(helper, hat, use.tool, use.block, 4.0));
            }
            assertFactor(helper, Hats.stack(helper, use.hat, 7), use.tool, use.block, factors[5]);
        }
        helper.succeed();
    }

    public static void otherToolsAndBlocks(GameTestHelper helper) {
        for (Use use : USES) {
            for (Use other : USES) {
                if (use != other) {
                    if (!use.hat.equals(other.hat)) {
                        assertFactor(helper, Hats.stack(use.hat), other.tool, other.block, 1);
                    }
                    assertFactor(helper, Hats.stack(use.hat), use.tool, other.block, 1);
                }
            }
            assertFactor(helper, Hats.stack(use.hat), Items.AIR, use.block, 1);
        }
        helper.succeed();
    }

    private static void breakBlock(GameTestHelper helper, ServerPlayer player, Block block) {
        helper.setBlock(TestUtils.CENTER, block);
        player.gameMode.destroyBlock(helper.absolutePos(TestUtils.CENTER));
        helper.assertBlockPresent(Blocks.AIR, TestUtils.CENTER);
    }

    public static void breakingBlocksDamagesTheHat(GameTestHelper helper) {
        for (Use use : USES) {
            ItemStack hat = Hats.stack(use.hat);
            var player = TestUtils.player(helper, GameType.SURVIVAL, new ItemStack(use.tool));
            player.setItemSlot(EquipmentSlot.HEAD, hat);
            breakBlock(helper, player, use.block);
            breakBlock(helper, player, use.block);
            Hats.assertDamage(helper, hat, 2, "after breaking two blocks with " + use.tool);
            breakBlock(helper, player, Blocks.GLASS);
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            breakBlock(helper, player, use.block);
            Hats.assertDamage(helper, hat, 2, "after breaking other blocks or without tool");
        }
        helper.succeed();
    }

}
