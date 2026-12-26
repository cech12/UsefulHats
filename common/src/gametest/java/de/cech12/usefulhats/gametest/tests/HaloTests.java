package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Halo: mobs do not attack its owner, except bosses and in the Nether.
 */
public final class HaloTests {

    private HaloTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("halo/mobs_do_not_attack", HaloTests::mobsDoNotAttack);
        tests.add("halo/bosses_attack", HaloTests::bossesAttack);
        tests.add("halo/mobs_forget_their_target", HaloTests::mobsForgetTheirTarget);
        tests.add("halo/far_mobs_forget_their_target", HaloTests::farMobsForgetTheirTarget);
        tests.add("halo/in_the_hand", HaloTests::inTheHand);
        tests.add("halo/is_damaged", HaloTests::isDamaged);
        tests.add("halo/is_damaged_after_respawn", HaloTests::isDamagedAfterRespawn);
        tests.add("halo/nether", HaloTests::noProtectionInTheNether);
        tests.add("halo/zombified_piglins", HaloTests::zombifiedPiglins);
    }

    private static Mob zombie(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, TestUtils.CENTER);
    }

    public static void mobsDoNotAttack(GameTestHelper helper) {
        Mob zombie = zombie(helper);
        var player = Hats.wearing(helper, Hats.stack(Hats.HALO));
        zombie.setTarget(player);
        TestUtils.assertEquals(helper, zombie.getTarget(), null, "target of a zombie");
        // other players and other hats are not protected
        for (String hat : List.of(Hats.LUCKY_HAT, Hats.WING_HELMET)) {
            var other = Hats.wearing(helper, Hats.stack(hat));
            zombie.setTarget(other);
            TestUtils.assertEquals(helper, zombie.getTarget(), other, "target with " + hat);
        }
        zombie.setTarget(null);
        TestUtils.assertEquals(helper, zombie.getTarget(), null, "removed target");
        helper.succeed();
    }

    public static void bossesAttack(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.HALO);
        var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        Mob wither = helper.spawnWithNoFreeWill(EntityTypes.WITHER, TestUtils.CENTER);
        wither.setTarget(player);
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        Hats.tick(player, 1);
        TestUtils.assertEquals(helper, wither.getTarget(), player, "target of a wither after putting on the halo");
        wither.setTarget(null);
        wither.setTarget(player);
        TestUtils.assertEquals(helper, wither.getTarget(), player, "target of a wither");
        Hats.assertDamage(helper, hat, 0, "when a boss attacks");
        wither.discard();
        helper.succeed();
    }

    /** Putting on the halo stops the attacks of all mobs around. */
    public static void mobsForgetTheirTarget(GameTestHelper helper) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        var other = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        Mob zombie = zombie(helper);
        Mob busy = zombie(helper);
        zombie.setTarget(player);
        busy.setTarget(other);
        Hats.tick(player, 2);
        TestUtils.assertEquals(helper, zombie.getTarget(), player, "target before putting on the halo");
        player.setItemSlot(EquipmentSlot.HEAD, Hats.stack(Hats.HALO));
        Hats.tick(player, 1);
        TestUtils.assertEquals(helper, zombie.getTarget(), null, "target after putting on the halo");
        TestUtils.assertEquals(helper, busy.getTarget(), other, "target of a zombie that attacks somebody else");
        helper.succeed();
    }

    /** A mob that was too far away when the halo was put on forgets its target when it tries to keep it. */
    public static void farMobsForgetTheirTarget(GameTestHelper helper) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        Mob zombie = zombie(helper);
        zombie.setTarget(player);
        TestUtils.assertEquals(helper, zombie.getTarget(), player, "target before putting on the halo");
        // without a tick, the player does not react to the new hat
        player.setItemSlot(EquipmentSlot.HEAD, Hats.stack(Hats.HALO));
        zombie.setTarget(player);
        TestUtils.assertEquals(helper, zombie.getTarget(), null, "target after trying to keep it");
        helper.succeed();
    }

    /** A halo in the hand must not have an effect. */
    public static void inTheHand(GameTestHelper helper) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        Hats.tick(player, 1);
        Mob zombie = zombie(helper);
        zombie.setTarget(player);
        player.setItemSlot(EquipmentSlot.MAINHAND, Hats.stack(Hats.HALO));
        Hats.tick(player, 1);
        TestUtils.assertEquals(helper, zombie.getTarget(), player, "target after taking the halo into the hand");
        helper.succeed();
    }

    /** At most one damage per second, no matter how many mobs want to attack. */
    public static void isDamaged(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.HALO);
        var player = Hats.wearing(helper, hat);
        List<Mob> zombies = List.of(zombie(helper), zombie(helper), zombie(helper));
        zombies.forEach(zombie -> zombie.setTarget(player));
        Hats.assertDamage(helper, hat, 1, "after the first attack");
        player.tickCount += 19;
        zombies.forEach(zombie -> zombie.setTarget(player));
        Hats.assertDamage(helper, hat, 1, "after 19 ticks");
        player.tickCount += 1;
        zombies.forEach(zombie -> zombie.setTarget(player));
        Hats.assertDamage(helper, hat, 2, "after 20 ticks");
        Config.with("HALO_DAMAGE_ENABLED", false, () -> {
            player.tickCount += 100;
            zombies.forEach(zombie -> zombie.setTarget(player));
            zombies.forEach(zombie -> TestUtils.assertEquals(helper, zombie.getTarget(), null, "target with the option disabled"));
        });
        Hats.assertDamage(helper, hat, 2, "with the option disabled");
        helper.succeed();
    }

    /** A respawned player is a new entity with the same id that starts with tick 0. */
    public static void isDamagedAfterRespawn(GameTestHelper helper) {
        Mob zombie = zombie(helper);
        var player = Hats.wearing(helper, Hats.stack(Hats.HALO));
        player.tickCount = 5000;
        zombie.setTarget(player);
        ItemStack hat = Hats.stack(Hats.HALO);
        ServerPlayer respawned = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        respawned.setId(player.getId());
        respawned.setItemSlot(EquipmentSlot.HEAD, hat);
        Hats.tick(respawned, 100);
        zombie.setTarget(respawned);
        Hats.assertDamage(helper, hat, 1, "after a respawn");
        helper.succeed();
    }

    /** @return player with a halo high above the ground of the Nether */
    private static ServerPlayer playerInTheNether(GameTestHelper helper, ServerLevel nether, ItemStack hat) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        player.setServerLevel(nether);
        player.snapTo(8.5, 200, 8.5);
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        return player;
    }

    private static ServerLevel nether(GameTestHelper helper) {
        return helper.getLevel().getServer().getLevel(Level.NETHER);
    }

    public static void noProtectionInTheNether(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.HALO);
        var player = playerInTheNether(helper, nether(helper), hat);
        Mob zombie = EntityTypes.ZOMBIE.create(nether(helper), EntitySpawnReason.COMMAND);
        zombie.snapTo(player.position());
        zombie.setTarget(player);
        TestUtils.assertEquals(helper, zombie.getTarget(), player, "target in the nether");
        // putting on the halo does not help
        Hats.tick(player, 1);
        TestUtils.assertEquals(helper, zombie.getTarget(), player, "target in the nether after putting on the halo");
        Hats.assertDamage(helper, hat, 0, "in the nether");
        helper.succeed();
    }

    /** @return search conditions of the additional goal, null if the mob does not have it */
    private static TargetingConditions haloGoal(Mob mob) {
        for (var goal : mob.targetSelector.getAvailableGoals()) {
            Goal inner = goal.getGoal();
            if (inner.getClass().getName().contains("NearestHaloTargetGoal")) {
                try {
                    var field = NearestAttackableTargetGoal.class.getDeclaredField("targetConditions");
                    field.setAccessible(true);
                    return (TargetingConditions) field.get(inner);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("test setup broken: " + e, e);
                }
            }
        }
        return null;
    }

    /** "Beware of the Nether": zombified piglins hate halos there. */
    public static void zombifiedPiglins(GameTestHelper helper) {
        Mob piglin = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIFIED_PIGLIN, TestUtils.CENTER);
        TargetingConditions conditions = haloGoal(piglin);
        helper.assertTrue(conditions != null, "zombified piglins do not look for halos");
        TestUtils.assertEquals(helper, haloGoal(zombie(helper)), null, "goal of other mobs");
        var player = Hats.wearing(helper, Hats.stack(Hats.HALO));
        helper.assertFalse(conditions.test(helper.getLevel(), null, player), "a zombified piglin attacks in the overworld");
        var nether = nether(helper);
        helper.assertTrue(conditions.test(nether, null, playerInTheNether(helper, nether, Hats.stack(Hats.HALO))), "a zombified piglin ignores the halo in the nether");
        helper.assertFalse(conditions.test(nether, null, playerInTheNether(helper, nether, Hats.stack(Hats.LUCKY_HAT))), "a zombified piglin attacks other hats in the nether");
        helper.assertFalse(conditions.test(nether, null, playerInTheNether(helper, nether, ItemStack.EMPTY)), "a zombified piglin attacks without a hat in the nether");
        helper.succeed();
    }

}
