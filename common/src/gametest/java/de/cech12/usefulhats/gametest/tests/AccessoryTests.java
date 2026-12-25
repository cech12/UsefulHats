package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.AccessorySlot;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import de.cech12.usefulhats.platform.Services;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * Hats in the hat slot of Trinkets (Fabric) or Curios (NeoForge). These tests do nothing on Forge.
 */
public final class AccessoryTests {

    private AccessoryTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("accessory/slot_accepts_all_hats", AccessoryTests::slotAcceptsAllHats);
        tests.add("accessory/hat_works", AccessoryTests::hatWorks);
        tests.add("accessory/two_hats", AccessoryTests::twoHats);
        tests.add("accessory/same_hat_twice", AccessoryTests::sameHatTwice);
    }

    private static ServerPlayer player(GameTestHelper helper, ItemStack mainHand, ItemStack accessory) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, mainHand);
        helper.assertTrue(AccessorySlot.INSTANCE.set(player, accessory), "the slot does not accept " + accessory);
        return player;
    }

    public static void slotAcceptsAllHats(GameTestHelper helper) {
        if (AccessorySlot.INSTANCE != null) {
            for (String name : Hats.ALL) {
                ItemStack hat = Hats.stack(name);
                var player = player(helper, ItemStack.EMPTY, hat);
                TestUtils.assertEquals(helper, Services.REGISTRY.getEquippedHatItemStacks(player), List.of(AccessorySlot.INSTANCE.get(player)), "worn hats");
                helper.assertTrue(AccessorySlot.INSTANCE.get(player).is(hat.getItem()), "the slot contains " + AccessorySlot.INSTANCE.get(player));
            }
        }
        helper.succeed();
    }

    /** The hat gets ticks and reacts to being taken off. */
    public static void hatWorks(GameTestHelper helper) {
        if (AccessorySlot.INSTANCE != null) {
            var player = player(helper, ItemStack.EMPTY, Hats.stack(helper, Hats.SHULKER_HELMET, 1));
            Hats.tick(player, 45);
            Hats.assertEffect(helper, player, MobEffects.LEVITATION, 2, "with the hat in the slot");
            Hats.assertDamage(helper, AccessorySlot.INSTANCE.get(player), 2, "after 45 ticks");
            AccessorySlot.INSTANCE.set(player, ItemStack.EMPTY);
            Hats.tick(player, 1);
            Hats.assertEffect(helper, player, MobEffects.LEVITATION, 0, "after emptying the slot");
            // mobs forget their target when a halo is put into the slot
            var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, TestUtils.CENTER);
            zombie.setTarget(player);
            AccessorySlot.INSTANCE.set(player, Hats.stack(Hats.HALO));
            Hats.tick(player, 1);
            TestUtils.assertEquals(helper, zombie.getTarget(), null, "target after putting the halo into the slot");
        }
        helper.succeed();
    }

    public static void twoHats(GameTestHelper helper) {
        if (AccessorySlot.INSTANCE != null) {
            var player = player(helper, new ItemStack(Items.IRON_PICKAXE), Hats.stack(Hats.MINING_HAT));
            player.setItemSlot(EquipmentSlot.HEAD, Hats.stack(Hats.BUNNY_EARS));
            Hats.tick(player, 2);
            Hats.assertEffect(helper, player, MobEffects.JUMP_BOOST, 1, "with bunny ears on the head");
            assertSpeed(helper, player, 1.2F);
        }
        helper.succeed();
    }

    /** The effect of the same hat does not add up, only the hat on the head is used. */
    public static void sameHatTwice(GameTestHelper helper) {
        if (AccessorySlot.INSTANCE != null) {
            var player = player(helper, new ItemStack(Items.IRON_PICKAXE), Hats.stack(Hats.MINING_HAT));
            ItemStack worn = Hats.stack(Hats.MINING_HAT);
            player.setItemSlot(EquipmentSlot.HEAD, worn);
            assertSpeed(helper, player, 1.2F);
            helper.setBlock(TestUtils.CENTER, Blocks.STONE);
            player.gameMode.destroyBlock(helper.absolutePos(TestUtils.CENTER));
            Hats.assertDamage(helper, worn, 1, "on the head");
            Hats.assertDamage(helper, AccessorySlot.INSTANCE.get(player), 0, "in the slot");
        }
        helper.succeed();
    }

    private static void assertSpeed(GameTestHelper helper, ServerPlayer player, float factor) {
        player.setOnGround(true);
        float speed = player.getDestroySpeed(Blocks.STONE.defaultBlockState());
        helper.assertTrue(Math.abs(speed - 6 * factor) < 0.001, "mining speed is " + speed + " instead of " + 6 * factor);
    }

}
