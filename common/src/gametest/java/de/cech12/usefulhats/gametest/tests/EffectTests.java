package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Day;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.Night;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;

/**
 * Hats that give effects while they are worn: aquanaut helmet, bunny ears, mining hat, postman hat, shulker helmet and
 * wing helmet. The effect of the lucky hat is tested in {@link LuckyHatTests}.
 */
public final class EffectTests {

    private EffectTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("effect/shulker_helmet", EffectTests::shulkerHelmet);
        tests.add("effect/bunny_ears", EffectTests::bunnyEars);
        tests.add("effect/bunny_ears_jump_boost_can_be_disabled", EffectTests::bunnyEarsJumpBoostCanBeDisabled);
        tests.add("effect/postman_hat", EffectTests::postmanHat);
        tests.add("effect/postman_hat_hunger_can_be_disabled", EffectTests::postmanHatHungerCanBeDisabled);
        tests.add("effect/aquanaut_helmet", EffectTests::aquanautHelmet);
        tests.add("effect/aquanaut_helmet_time", EffectTests::aquanautHelmetTime);
        tests.add("effect/mining_hat_in_the_dark", helper -> Night.run(helper, () -> miningHatInTheDark(helper)));
        tests.add("effect/mining_hat_in_the_light", EffectTests::miningHatInTheLight);
        tests.add("effect/wing_helmet", EffectTests::wingHelmet);
        tests.add("effect/wing_helmet_not_while_flying", EffectTests::wingHelmetNotWhileFlying);
        tests.add("effect/wing_helmet_is_scared", EffectTests::wingHelmetIsScared);
        tests.add("effect/wing_helmet_flies_away", EffectTests::wingHelmetFliesAway);
        tests.add("effect/only_worn_hats_work", EffectTests::onlyWornHatsWork);
        tests.add("effect/swapped_hat", EffectTests::swappedHat);
        tests.add("effect/potions_have_priority", EffectTests::potionsHavePriority);
        tests.add("effect/mobs_can_wear_hats", EffectTests::mobsCanWearHats);
    }

    /** The effect must not end while the hat is worn, although it only lasts some seconds without it. */
    private static void assertPermanentEffect(GameTestHelper helper, ServerPlayer player, Holder<MobEffect> effect, int level) {
        for (int i = 0; i < 50; i++) {
            Hats.assertEffect(helper, player, effect, level, "while wearing the hat (tick " + player.tickCount + ")");
            helper.assertTrue(player.getEffect(effect).getDuration() > 190, "the effect was not renewed in time: " + player.getEffect(effect));
            Hats.tick(player, 1);
        }
    }

    public static void shulkerHelmet(GameTestHelper helper) {
        for (int efficiency : new int[]{0, 3}) {
            ItemStack hat = Hats.stack(helper, Hats.SHULKER_HELMET, efficiency);
            var player = Hats.wearing(helper, hat);
            double y = player.getY();
            assertPermanentEffect(helper, player, MobEffects.LEVITATION, efficiency + 1);
            helper.assertTrue(player.getY() > y + 0.5, "the player does not float");
            Hats.assertDamage(helper, hat, 2, "after " + player.tickCount + " ticks");
            Hats.takeOff(player);
            Hats.assertEffect(helper, player, MobEffects.LEVITATION, 0, "after taking off the hat");
        }
        helper.succeed();
    }

    /** Only jumping damages the ears, not the effect itself. */
    public static void bunnyEars(GameTestHelper helper) {
        for (int efficiency : new int[]{0, 2}) {
            ItemStack hat = Hats.stack(helper, Hats.BUNNY_EARS, efficiency);
            var player = Hats.wearing(helper, hat);
            assertPermanentEffect(helper, player, MobEffects.JUMP_BOOST, efficiency + 1);
            Hats.assertDamage(helper, hat, 0, "without jumping");
            player.jumpFromGround();
            Hats.assertDamage(helper, hat, 1, "after jumping");
            Hats.takeOff(player);
            Hats.assertEffect(helper, player, MobEffects.JUMP_BOOST, 0, "after taking off the hat");
        }
        helper.succeed();
    }

    public static void bunnyEarsJumpBoostCanBeDisabled(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.BUNNY_EARS);
        Config.with("BUNNY_EARS_JUMP_BOOST_ENABLED", false, () -> {
            var player = Hats.wearing(helper, hat);
            Hats.tick(player, 20);
            Hats.assertEffect(helper, player, MobEffects.JUMP_BOOST, 0, "with the option disabled");
            player.jumpFromGround();
            Hats.assertDamage(helper, hat, 0, "after jumping with the option disabled");
            Hats.takeOff(player);
        });
        helper.succeed();
    }

    public static void postmanHat(GameTestHelper helper) {
        for (int efficiency : new int[]{0, 4}) {
            ItemStack hat = Hats.stack(helper, Hats.POSTMAN_HAT, efficiency);
            var player = Hats.wearing(helper, hat);
            Hats.tick(player, 30);
            Hats.assertEffect(helper, player, MobEffects.SPEED, 0, "without sprinting");
            Hats.assertDamage(helper, hat, 0, "without sprinting");
            player.setSprinting(true);
            for (int i = 0; i < 40; i++) {
                Hats.tick(player, 1);
                Hats.assertEffect(helper, player, MobEffects.SPEED, efficiency + 1, "while sprinting");
                Hats.assertEffect(helper, player, MobEffects.HUNGER, 1, "while sprinting");
            }
            Hats.assertDamage(helper, hat, 2, "after sprinting for two seconds");
            player.setSprinting(false);
            Hats.tick(player, 1);
            Hats.assertEffect(helper, player, MobEffects.SPEED, 0, "after sprinting");
            Hats.assertEffect(helper, player, MobEffects.HUNGER, 0, "after sprinting");
            player.setSprinting(true);
            Hats.tick(player, 2);
            Hats.takeOff(player);
            Hats.assertEffect(helper, player, MobEffects.SPEED, 0, "after taking off the hat");
            Hats.assertEffect(helper, player, MobEffects.HUNGER, 0, "after taking off the hat");
        }
        helper.succeed();
    }

    public static void postmanHatHungerCanBeDisabled(GameTestHelper helper) {
        Config.with("POSTMAN_HAT_HUNGER_ENABLED", false, () -> {
            var player = Hats.wearing(helper, Hats.stack(Hats.POSTMAN_HAT));
            player.setSprinting(true);
            Hats.tick(player, 2);
            Hats.assertEffect(helper, player, MobEffects.SPEED, 1, "while sprinting");
            Hats.assertEffect(helper, player, MobEffects.HUNGER, 0, "with the option disabled");
            player.setSprinting(false);
            Hats.tick(player, 1);
            Hats.assertEffect(helper, player, MobEffects.SPEED, 0, "after sprinting");
            Hats.takeOff(player);
        });
        helper.succeed();
    }

    /** Air supply for one minute: the effect is renewed out of the water, under water the time runs. */
    public static void aquanautHelmet(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.AQUANAUT_HELMET);
        var player = Hats.wearing(helper, hat);
        Hats.tick(player, 40);
        Hats.assertEffect(helper, player, MobEffects.CONDUIT_POWER, 1, "out of the water");
        int duration = player.getEffect(MobEffects.CONDUIT_POWER).getDuration();
        helper.assertTrue(duration >= 1199 && duration <= 1200, "duration out of the water is " + duration);
        Hats.assertDamage(helper, hat, 0, "out of the water");

        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 0, 3, 3, 2)) {
            helper.setBlock(pos, Blocks.WATER);
        }
        Hats.tick(player, 1);
        int before = player.getEffect(MobEffects.CONDUIT_POWER).getDuration();
        int damage = hat.getDamageValue();
        Hats.tick(player, 100);
        TestUtils.assertEquals(helper, before - player.getEffect(MobEffects.CONDUIT_POWER).getDuration(), 100, "used time under water");
        Hats.assertDamage(helper, hat, damage + 5, "after five seconds under water");
        TestUtils.assertEquals(helper, player.getAirSupply(), player.getMaxAirSupply(), "air supply");
        // after the time is over, the helmet does not help until the player comes up
        player.removeEffect(MobEffects.CONDUIT_POWER);
        Hats.tick(player, 21);
        Hats.assertEffect(helper, player, MobEffects.CONDUIT_POWER, 0, "after the time is over");
        Hats.assertDamage(helper, hat, damage + 5, "after the time is over");

        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 0, 3, 3, 2)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        Hats.tick(player, 2);
        Hats.assertEffect(helper, player, MobEffects.CONDUIT_POWER, 1, "after coming up");
        Hats.takeOff(player);
        Hats.assertEffect(helper, player, MobEffects.CONDUIT_POWER, 0, "after taking off the hat");
        helper.succeed();
    }

    /** The time depends on the enchantment and the config. */
    public static void aquanautHelmetTime(GameTestHelper helper) {
        for (int efficiency = 0; efficiency <= 5; efficiency++) {
            int level = efficiency;
            ItemStack hat = Hats.stack(helper, Hats.AQUANAUT_HELMET, level);
            TestUtils.assertEquals(helper, Hats.wearing(helper, hat).getEffect(MobEffects.CONDUIT_POWER).getDuration(), (level + 1) * 60 * 20, "duration with efficiency " + level);
            Config.with("AQUANAUT_HELMET_EFFECT_TIME_WITH_EFFICIENCY_" + level, 11 + level, () ->
                    TestUtils.assertEquals(helper, Hats.wearing(helper, hat).getEffect(MobEffects.CONDUIT_POWER).getDuration(), (11 + level) * 20, "changed duration with efficiency " + level));
        }
        helper.succeed();
    }

    /** Night vision while holding a pickaxe in dark areas (this test runs at night). */
    public static void miningHatInTheDark(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.MINING_HAT);
        var player = Hats.wearing(helper, hat, new ItemStack(Items.IRON_AXE));
        helper.assertTrue(helper.getLevel().getMaxLocalRawBrightness(player.blockPosition()) < 8, "test setup broken: it is not dark");
        Hats.tick(player, 30);
        Hats.assertEffect(helper, player, MobEffects.NIGHT_VISION, 0, "without pickaxe");
        Hats.assertDamage(helper, hat, 0, "without pickaxe");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.WOODEN_PICKAXE));
        for (int i = 0; i < 40; i++) {
            Hats.tick(player, 1);
            Hats.assertEffect(helper, player, MobEffects.NIGHT_VISION, 1, "with a pickaxe");
            helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION).getDuration() > 200, "the effect starts to flicker"); // the screen flickers in the last 10 seconds
        }
        Hats.assertDamage(helper, hat, 2, "after two seconds with night vision");
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        Hats.tick(player, 1);
        Hats.assertEffect(helper, player, MobEffects.NIGHT_VISION, 0, "after changing the tool");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.WOODEN_PICKAXE));
        Hats.tick(player, 2);
        Hats.takeOff(player);
        Hats.assertEffect(helper, player, MobEffects.NIGHT_VISION, 0, "after taking off the hat");
        Config.with("MINING_HAT_NIGHT_VISION_ENABLED", false, () -> {
            player.setItemSlot(EquipmentSlot.HEAD, hat);
            Hats.tick(player, 2);
            Hats.assertEffect(helper, player, MobEffects.NIGHT_VISION, 0, "with the option disabled");
        });
        helper.succeed();
    }

    public static void miningHatInTheLight(GameTestHelper helper) {
        Day.startSequence(helper).thenExecute(() -> {
            var player = Hats.wearing(helper, Hats.stack(Hats.MINING_HAT), new ItemStack(Items.IRON_PICKAXE));
            helper.assertTrue(helper.getLevel().getMaxLocalRawBrightness(player.blockPosition()) >= 8, "test setup broken: it is dark");
            Hats.tick(player, 5);
            Hats.assertEffect(helper, player, MobEffects.NIGHT_VISION, 0, "in the light");
        }).thenSucceed();
    }

    private static ServerPlayer falling(GameTestHelper helper, ItemStack hat) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        player.snapTo(player.getX(), player.getY() + 1.5, player.getZ());
        player.setOnGround(false);
        return player;
    }

    public static void wingHelmet(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.WING_HELMET);
        var player = falling(helper, hat);
        player.tickCount = 14;
        double y = player.getY();
        Hats.tick(player, 4);
        Hats.assertEffect(helper, player, MobEffects.SLOW_FALLING, 1, "while falling");
        helper.assertTrue(player.getY() < y, "the player does not fall");
        Hats.assertDamage(helper, hat, 0, "before a second is over");
        Hats.tick(player, 2);
        Hats.assertDamage(helper, hat, 1, "while falling");
        for (int i = 0; i < 100 && !player.onGround(); i++) {
            Hats.tick(player, 1);
        }
        helper.assertTrue(player.onGround(), "the player never lands");
        Hats.tick(player, 1);
        Hats.assertEffect(helper, player, MobEffects.SLOW_FALLING, 0, "on the ground");
        TestUtils.assertEquals(helper, player.getHealth(), player.getMaxHealth(), "health after landing");
        int damage = hat.getDamageValue();
        Hats.tick(player, 40);
        Hats.assertDamage(helper, hat, damage, "on the ground");
        // take off while falling
        var other = falling(helper, Hats.stack(Hats.WING_HELMET));
        Hats.tick(other, 3);
        Hats.takeOff(other);
        Hats.assertEffect(helper, other, MobEffects.SLOW_FALLING, 0, "after taking off the hat");
        helper.succeed();
    }

    public static void wingHelmetNotWhileFlying(GameTestHelper helper) {
        var player = falling(helper, Hats.stack(Hats.WING_HELMET));
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.setDeltaMovement(0, -0.2, 0);
        Hats.tick(player, 1);
        Hats.assertEffect(helper, player, MobEffects.SLOW_FALLING, 0, "while flying");
        helper.succeed();
    }

    /** Lets a zombie attack the player and waits until the helmet is afraid (1 % chance every tick). */
    private static boolean scare(GameTestHelper helper, ServerPlayer player, ItemStack hat) {
        var zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, TestUtils.CENTER);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket()); // before that, players are invulnerable
        player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(zombie), 1);
        zombie.discard();
        helper.assertTrue(player.getLastDamageSource() != null, "test setup broken: the player was not attacked");
        for (int i = 0; i < 3000 && !player.hasEffect(MobEffects.LEVITATION); i++) {
            hat.inventoryTick(helper.getLevel(), player, EquipmentSlot.HEAD);
        }
        return player.hasEffect(MobEffects.LEVITATION);
    }

    /** "Sometimes the helmet is afraid of monsters and flies away". */
    public static void wingHelmetIsScared(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.WING_HELMET);
        var player = Hats.wearing(helper, hat);
        for (int i = 0; i < 1000; i++) {
            hat.inventoryTick(helper.getLevel(), player, EquipmentSlot.HEAD);
        }
        Hats.assertEffect(helper, player, MobEffects.LEVITATION, 0, "without an attack");
        Config.with("WING_HELMET_LEVITATION_ENABLED", false, () ->
                helper.assertFalse(scare(helper, player, hat), "the helmet is afraid although the option is disabled"));
        var attacked = Hats.wearing(helper, hat);
        helper.assertTrue(scare(helper, attacked, hat), "the helmet is never afraid");
        Hats.assertEffect(helper, attacked, MobEffects.LEVITATION, 3, "of a scared helmet");
        TestUtils.assertEquals(helper, attacked.getEffect(MobEffects.LEVITATION).getDuration(), 200, "duration");
        Hats.takeOff(attacked);
        Hats.assertEffect(helper, attacked, MobEffects.LEVITATION, 0, "after taking off the hat");
        helper.succeed();
    }

    /** The helmet flies for ten seconds and is damaged every second. */
    public static void wingHelmetFliesAway(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.WING_HELMET);
        var player = Hats.wearing(helper, hat);
        helper.assertTrue(scare(helper, player, hat), "the helmet is never afraid");
        Hats.tick(player, 100);
        Hats.assertEffect(helper, player, MobEffects.LEVITATION, 3, "after five seconds");
        Hats.assertDamage(helper, hat, 5, "after five seconds");
        Hats.tick(player, 95);
        Hats.assertEffect(helper, player, MobEffects.LEVITATION, 3, "shortly before ten seconds");
        // must not be scared again
        Config.with("WING_HELMET_LEVITATION_ENABLED", false, () -> Hats.tick(player, 10));
        Hats.assertEffect(helper, player, MobEffects.LEVITATION, 0, "after ten seconds");
        helper.succeed();
    }

    /** The same hat with another enchantment is another hat, so the effect of the old one ends. */
    public static void swappedHat(GameTestHelper helper) {
        var player = Hats.wearing(helper, Hats.stack(helper, Hats.BUNNY_EARS, 2));
        Hats.tick(player, 5);
        Hats.assertEffect(helper, player, MobEffects.JUMP_BOOST, 3, "with Efficiency II");
        player.setItemSlot(EquipmentSlot.HEAD, Hats.stack(helper, Hats.BUNNY_EARS, 0));
        Hats.tick(player, 5);
        Hats.assertEffect(helper, player, MobEffects.JUMP_BOOST, 1, "after swapping to a hat without enchantment");
        helper.succeed();
    }

    /** Hats in the hand or in the inventory do nothing. */
    public static void onlyWornHatsWork(GameTestHelper helper) {
        Map<String, Holder<MobEffect>> effects = Map.of(Hats.SHULKER_HELMET, MobEffects.LEVITATION, Hats.BUNNY_EARS, MobEffects.JUMP_BOOST, Hats.AQUANAUT_HELMET, MobEffects.CONDUIT_POWER,
                Hats.LUCKY_HAT, MobEffects.LUCK, Hats.POSTMAN_HAT, MobEffects.SPEED, Hats.WING_HELMET, MobEffects.SLOW_FALLING, Hats.MINING_HAT, MobEffects.NIGHT_VISION, Hats.MUSHROOM_HAT, MobEffects.SATURATION);
        effects.forEach((name, effect) -> {
            ItemStack held = Hats.stack(name);
            ItemStack stored = Hats.stack(name);
            var player = TestUtils.player(helper, GameType.SURVIVAL, held);
            player.getInventory().setItem(20, stored);
            player.getFoodData().setFoodLevel(10);
            player.setSprinting(true);
            Hats.tick(player, 60);
            Hats.assertEffect(helper, player, effect, 0, "with " + name + " in the inventory");
            TestUtils.assertEquals(helper, player.getFoodData().getFoodLevel(), 10, "food with " + name + " in the inventory");
            Hats.assertDamage(helper, held, 0, "in the hand");
            Hats.assertDamage(helper, stored, 0, "in the inventory");
        });
        helper.succeed();
    }

    /** Stronger effects of potions are neither replaced nor removed, and the hat is not damaged. */
    public static void potionsHavePriority(GameTestHelper helper) {
        Map<String, Holder<MobEffect>> effects = Map.of(Hats.SHULKER_HELMET, MobEffects.LEVITATION, Hats.BUNNY_EARS, MobEffects.JUMP_BOOST, Hats.AQUANAUT_HELMET, MobEffects.CONDUIT_POWER,
                Hats.LUCKY_HAT, MobEffects.LUCK, Hats.POSTMAN_HAT, MobEffects.SPEED, Hats.WING_HELMET, MobEffects.SLOW_FALLING, Hats.MINING_HAT, MobEffects.NIGHT_VISION);
        effects.forEach((name, effect) -> {
            ItemStack hat = Hats.stack(name);
            var player = TestUtils.player(helper, GameType.SURVIVAL, new ItemStack(Items.IRON_PICKAXE));
            player.setSprinting(true);
            player.addEffect(new MobEffectInstance(effect, 200, 6));
            player.setItemSlot(EquipmentSlot.HEAD, hat);
            Hats.tick(player, 45);
            Hats.assertEffect(helper, player, effect, 7, "of a potion with " + name);
            player.jumpFromGround();
            Hats.assertDamage(helper, hat, 0, "with the effect of a potion");
            Hats.takeOff(player);
            Hats.assertEffect(helper, player, effect, 7, "of a potion after taking off " + name);
            TestUtils.assertEquals(helper, player.getEffect(effect).getDuration(), 200 - 46, "duration of the potion");
        });
        helper.succeed();
    }

    /** Hats also work for mobs, except hats that need a player. */
    public static void mobsCanWearHats(GameTestHelper helper) {
        var zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, TestUtils.CENTER);
        zombie.setItemSlot(EquipmentSlot.HEAD, Hats.stack(Hats.BUNNY_EARS));
        var lucky = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, TestUtils.CENTER);
        lucky.setItemSlot(EquipmentSlot.HEAD, Hats.stack(Hats.LUCKY_HAT));
        helper.runAfterDelay(5, () -> {
            Hats.assertEffect(helper, zombie, MobEffects.JUMP_BOOST, 1, "of a zombie");
            Hats.assertEffect(helper, lucky, MobEffects.LUCK, 0, "of a zombie");
            helper.succeed();
        });
    }

}
