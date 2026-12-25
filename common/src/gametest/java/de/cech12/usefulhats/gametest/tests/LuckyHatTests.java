package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.KnownIssues;
import de.cech12.usefulhats.gametest.Platforms;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Set;

/**
 * Lucky hat: Luck until something was fished or killed, then ten seconds of Bad Luck.
 */
public final class LuckyHatTests {

    private LuckyHatTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("lucky_hat/gives_luck", LuckyHatTests::givesLuck);
        tests.add("lucky_hat/bad_luck_after_killing", LuckyHatTests::badLuckAfterKilling);
        tests.add("lucky_hat/bad_luck_after_shooting", LuckyHatTests::badLuckAfterShooting);
        tests.add("lucky_hat/bad_luck_after_fishing", LuckyHatTests::badLuckAfterFishing);
        tests.add("lucky_hat/bad_luck_can_be_disabled", LuckyHatTests::badLuckCanBeDisabled);
        tests.add("lucky_hat/potions", LuckyHatTests::potions);
    }

    public static void givesLuck(GameTestHelper helper) {
        for (int efficiency : new int[]{0, 5}) {
            ItemStack hat = Hats.stack(helper, Hats.LUCKY_HAT, efficiency);
            var player = Hats.wearing(helper, hat);
            for (int i = 0; i < 50; i++) {
                Hats.assertEffect(helper, player, MobEffects.LUCK, efficiency + 1, "while wearing the hat");
                Hats.tick(player, 1);
            }
            TestUtils.assertEquals(helper, player.getLuck(), efficiency + 1F, "luck");
            Hats.assertDamage(helper, hat, 0, "without fishing or killing");
            Hats.takeOff(player);
            Hats.assertEffect(helper, player, MobEffects.LUCK, 0, "after taking off the hat");
        }
        helper.succeed();
    }

    /** Kills a pig. */
    private static void kill(GameTestHelper helper, DamageSource source) {
        var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, TestUtils.CENTER);
        pig.hurtServer(helper.getLevel(), source, 1000);
        helper.assertTrue(pig.isDeadOrDying(), "test setup broken: the pig is still alive");
    }

    private static void assertBadLuck(GameTestHelper helper, ServerPlayer player, ItemStack hat, String situation) {
        Hats.assertEffect(helper, player, MobEffects.UNLUCK, 1, situation);
        Hats.assertEffect(helper, player, MobEffects.LUCK, 0, situation);
        TestUtils.assertEquals(helper, player.getEffect(MobEffects.UNLUCK).getDuration(), 200, "duration of the bad luck");
        Hats.assertDamage(helper, hat, 1, situation);
    }

    public static void badLuckAfterKilling(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.LUCKY_HAT);
        var player = Hats.wearing(helper, hat);
        Hats.tick(player, 3);
        kill(helper, helper.getLevel().damageSources().playerAttack(player));
        assertBadLuck(helper, player, hat, "after killing a pig");
        Hats.tick(player, 199);
        Hats.assertEffect(helper, player, MobEffects.UNLUCK, 1, "after 199 ticks");
        Hats.assertEffect(helper, player, MobEffects.LUCK, 0, "after 199 ticks");
        Hats.tick(player, 2);
        Hats.assertEffect(helper, player, MobEffects.UNLUCK, 0, "after 201 ticks");
        Hats.assertEffect(helper, player, MobEffects.LUCK, 1, "after 201 ticks");
        // without a killer nothing happens
        kill(helper, helper.getLevel().damageSources().lava());
        Hats.assertDamage(helper, hat, 1, "after another pig died");
        helper.succeed();
    }

    public static void badLuckAfterShooting(GameTestHelper helper) {
        KnownIssues.run(helper, "KI-3: the lucky hat ignores mobs that are killed by arrows", Set.of(Platforms.FORGE), () -> {
            ItemStack hat = Hats.stack(Hats.LUCKY_HAT);
            var player = Hats.wearing(helper, hat);
            Hats.tick(player, 3);
            Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            kill(helper, helper.getLevel().damageSources().arrow(arrow, player));
            assertBadLuck(helper, player, hat, "after shooting a pig");
        });
    }

    /** Retrieves a fishing hook with a biting fish, or with a hooked pig. */
    private static void fish(GameTestHelper helper, ServerPlayer player, boolean bite) {
        FishingHook hook = new FishingHook(player, helper.getLevel(), 0, 0);
        helper.getLevel().addFreshEntity(hook);
        try {
            var field = FishingHook.class.getDeclaredField(bite ? "nibble" : "hookedIn");
            field.setAccessible(true);
            field.set(hook, bite ? (Object) 20 : helper.spawnWithNoFreeWill(EntityTypes.PIG, TestUtils.CENTER));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("test setup broken: " + e, e);
        }
        TestUtils.assertEquals(helper, hook.retrieve(player.getMainHandItem()), bite ? 1 : 5, "damage of the fishing rod (test setup)");
    }

    public static void badLuckAfterFishing(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.LUCKY_HAT);
        var player = Hats.wearing(helper, hat, new ItemStack(Items.FISHING_ROD));
        Hats.tick(player, 3);
        fish(helper, player, false);
        Hats.assertEffect(helper, player, MobEffects.LUCK, 1, "after hooking a pig");
        Hats.assertDamage(helper, hat, 0, "after hooking a pig");
        fish(helper, player, true);
        assertBadLuck(helper, player, hat, "after fishing");
        helper.succeed();
    }

    /** The hat is damaged nevertheless. */
    public static void badLuckCanBeDisabled(GameTestHelper helper) {
        Config.with("LUCKY_HAT_UNLUCK_ENABLED", false, () -> {
            ItemStack hat = Hats.stack(Hats.LUCKY_HAT);
            var player = Hats.wearing(helper, hat, new ItemStack(Items.FISHING_ROD));
            Hats.tick(player, 3);
            kill(helper, helper.getLevel().damageSources().playerAttack(player));
            Hats.assertDamage(helper, hat, 1, "after killing");
            fish(helper, player, true);
            Hats.assertDamage(helper, hat, 2, "after fishing");
            Hats.assertEffect(helper, player, MobEffects.UNLUCK, 0, "with the option disabled");
            Hats.assertEffect(helper, player, MobEffects.LUCK, 1, "with the option disabled");
        });
        helper.succeed();
    }

    /** The hat does nothing while a potion gives luck. */
    public static void potions(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.LUCKY_HAT);
        var player = Hats.wearing(helper, hat, new ItemStack(Items.FISHING_ROD));
        player.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 0));
        kill(helper, helper.getLevel().damageSources().playerAttack(player));
        fish(helper, player, true);
        Hats.assertEffect(helper, player, MobEffects.UNLUCK, 0, "with a potion of luck");
        Hats.assertDamage(helper, hat, 0, "with a potion of luck");
        helper.succeed();
    }

}
