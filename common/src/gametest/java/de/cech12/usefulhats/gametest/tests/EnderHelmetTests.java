package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.Constants;
import de.cech12.usefulhats.gametest.Config;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.KnownIssues;
import de.cech12.usefulhats.gametest.Platforms;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import de.cech12.usefulhats.item.EnderHelmetItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Set;

/**
 * Ender helmet: ender pearls teleport to a stored position.
 */
public final class EnderHelmetTests {

    private static final BlockPos TARGET = TestUtils.CENTER.offset(1, 0, 1);

    private EnderHelmetTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("ender_helmet/stores_the_position", EnderHelmetTests::storesThePosition);
        tests.add("ender_helmet/teleports", EnderHelmetTests::teleports);
        tests.add("ender_helmet/other_hand", EnderHelmetTests::otherHand);
        tests.add("ender_helmet/creative_mode", EnderHelmetTests::creativeMode);
        tests.add("ender_helmet/without_position", EnderHelmetTests::withoutPosition);
        tests.add("ender_helmet/other_items", EnderHelmetTests::otherItems);
        tests.add("ender_helmet/obstructed_position", EnderHelmetTests::obstructedPosition);
        tests.add("ender_helmet/other_dimension", EnderHelmetTests::otherDimension);
        tests.add("ender_helmet/other_dimension_can_be_disabled", EnderHelmetTests::otherDimensionCanBeDisabled);
        tests.add("ender_helmet/unknown_dimension", EnderHelmetTests::unknownDimension);
        tests.add("ender_helmet/position_is_saved", EnderHelmetTests::positionIsSaved);
    }

    private static ItemStack helmet(ResourceKey<Level> dimension, BlockPos pos) {
        ItemStack hat = Hats.stack(Hats.ENDER_HELMET);
        hat.set(Constants.ENDER_HELMET_POSITION.get(), new EnderHelmetItem.Position(dimension.registry(), dimension.identifier(), pos));
        return hat;
    }

    private static ItemStack helmet(GameTestHelper helper) {
        return helmet(helper.getLevel().dimension(), helper.absolutePos(TARGET));
    }

    private static ServerPlayer player(GameTestHelper helper, GameType gameType, ItemStack hat) {
        var player = TestUtils.player(helper, gameType, new ItemStack(Items.ENDER_PEARL, 5));
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        return player;
    }

    /** Sneaking and right-clicking with the helmet in the hand. */
    public static void storesThePosition(GameTestHelper helper) {
        var player = TestUtils.player(helper, GameType.SURVIVAL, Hats.stack(Hats.ENDER_HELMET));
        player.setShiftKeyDown(true);
        TestUtils.use(helper, player);
        ItemStack hat = player.getMainHandItem();
        helper.assertTrue(hat.is(Hats.item(Hats.ENDER_HELMET)) && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "the helmet was put on while sneaking");
        TestUtils.assertEquals(helper, hat.get(Constants.ENDER_HELMET_POSITION.get()), helmet(Level.OVERWORLD, player.blockPosition()).get(Constants.ENDER_HELMET_POSITION.get()), "stored position");
        BlockPos pos = player.blockPosition();
        TestUtils.assertEquals(helper, TooltipTests.tooltip(helper, hat), List.of("Use an Ender Pearl to teleport to the defined position.",
                "Position: X: " + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ(), "minecraft:overworld"), "tooltip");
        // the position can be changed
        player.snapTo(player.getX() + 1, player.getY(), player.getZ());
        TestUtils.use(helper, player);
        TestUtils.assertEquals(helper, player.getMainHandItem().get(Constants.ENDER_HELMET_POSITION.get()).pos(), pos.east(), "changed position");
        helper.succeed();
    }

    private static boolean isAtTarget(GameTestHelper helper, ServerPlayer player) {
        return player.blockPosition().equals(helper.absolutePos(TARGET));
    }

    private static int pearls(GameTestHelper helper) {
        return helper.getEntities(EntityTypes.ENDER_PEARL).size();
    }

    public static void teleports(GameTestHelper helper) {
        ItemStack hat = helmet(helper);
        var player = player(helper, GameType.SURVIVAL, hat);
        player.fallDistance = 10;
        TestUtils.use(helper, player);
        helper.assertTrue(isAtTarget(helper, player), "the player is at " + player.position() + " instead of " + helper.absolutePos(TARGET));
        TestUtils.assertEquals(helper, player.fallDistance, 0.0, "fall distance");
        TestUtils.assertEquals(helper, player.getMainHandItem().getCount(), 4, "remaining ender pearls");
        helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "the ender pearls have no cooldown");
        TestUtils.assertEquals(helper, pearls(helper), 0, "thrown ender pearls");
        TestUtils.assertEquals(helper, player.getHealth(), player.getMaxHealth(), "health");
        Hats.assertDamage(helper, hat, 1, "after teleporting");
        helper.succeed();
    }

    /** The game also uses the item in the other hand if the first one reports that it did nothing. */
    public static void otherHand(GameTestHelper helper) {
        KnownIssues.run(helper, "KI-8: teleporting with the ender helmet also uses the item in the other hand", Set.of(Platforms.FORGE, Platforms.NEOFORGE), () -> {
            var player = player(helper, GameType.SURVIVAL, helmet(helper));
            var result = TestUtils.use(helper, player);
            helper.assertTrue(isAtTarget(helper, player), "the player was not teleported");
            helper.assertTrue(result.consumesAction(), "result of using the ender pearl is " + result);
        });
    }

    public static void creativeMode(GameTestHelper helper) {
        ItemStack hat = helmet(helper);
        var player = player(helper, GameType.CREATIVE, hat);
        TestUtils.use(helper, player);
        helper.assertTrue(isAtTarget(helper, player), "the player was not teleported");
        TestUtils.assertEquals(helper, player.getMainHandItem().getCount(), 5, "remaining ender pearls");
        Hats.assertDamage(helper, hat, 0, "in creative mode");
        helper.succeed();
    }

    /** Without a stored position ender pearls are thrown as usual. */
    public static void withoutPosition(GameTestHelper helper) {
        ItemStack hat = Hats.stack(Hats.ENDER_HELMET);
        var player = player(helper, GameType.SURVIVAL, hat);
        TestUtils.use(helper, player);
        helper.assertFalse(isAtTarget(helper, player), "the player was teleported");
        TestUtils.assertEquals(helper, pearls(helper), 1, "thrown ender pearls");
        TestUtils.assertEquals(helper, player.getMainHandItem().getCount(), 4, "remaining ender pearls");
        Hats.assertDamage(helper, hat, 0, "without position");
        helper.killAllEntities();
        helper.succeed();
    }

    /** Also a helmet that is not worn has no effect. */
    public static void otherItems(GameTestHelper helper) {
        ItemStack hat = helmet(helper);
        var player = player(helper, GameType.SURVIVAL, hat);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SNOWBALL, 5));
        TestUtils.use(helper, player);
        helper.assertFalse(isAtTarget(helper, player), "a snowball teleports the player");
        TestUtils.assertEquals(helper, helper.getEntities(EntityTypes.SNOWBALL).size(), 1, "thrown snowballs");
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.ENDER_PEARL, 5));
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.OFFHAND, hat);
        TestUtils.use(helper, player);
        helper.assertFalse(isAtTarget(helper, player), "the helmet works although it is not worn");
        Hats.assertDamage(helper, hat, 0, "after using other items");
        helper.killAllEntities();
        helper.succeed();
    }

    /** Nothing is consumed if the teleport is not possible, and the pearl is not thrown by mistake. */
    private static void assertNotTeleported(GameTestHelper helper, ItemStack hat, String reason) {
        var player = player(helper, GameType.SURVIVAL, hat);
        var position = player.position();
        TestUtils.use(helper, player);
        TestUtils.assertEquals(helper, player.position(), position, "position (" + reason + ")");
        TestUtils.assertEquals(helper, player.level(), helper.getLevel(), "level (" + reason + ")");
        TestUtils.assertEquals(helper, player.getMainHandItem().getCount(), 5, "remaining ender pearls (" + reason + ")");
        TestUtils.assertEquals(helper, pearls(helper), 0, "thrown ender pearls (" + reason + ")");
        Hats.assertDamage(helper, hat, 0, reason);
    }

    public static void obstructedPosition(GameTestHelper helper) {
        helper.setBlock(TARGET, Blocks.STONE);
        assertNotTeleported(helper, helmet(helper), "with a block at the feet");
        helper.setBlock(TARGET, Blocks.AIR);
        helper.setBlock(TARGET.above(), Blocks.STONE);
        assertNotTeleported(helper, helmet(helper), "with a block at the head");
        // blocks like grass or glass do not obstruct the position
        helper.setBlock(TARGET.above(), Blocks.AIR);
        helper.setBlock(TARGET, Blocks.SHORT_GRASS);
        var player = player(helper, GameType.SURVIVAL, helmet(helper));
        TestUtils.use(helper, player);
        helper.assertTrue(isAtTarget(helper, player), "grass obstructs the position");
        helper.succeed();
    }

    /** By default the helmet also works between dimensions. */
    public static void otherDimension(GameTestHelper helper) {
        var nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos pos = new BlockPos(8, 200, 8);
        ItemStack hat = helmet(Level.NETHER, pos);
        var player = player(helper, GameType.SURVIVAL, hat);
        try {
            TestUtils.use(helper, player);
            TestUtils.assertEquals(helper, player.level().dimension(), Level.NETHER, "dimension after teleporting");
            TestUtils.assertEquals(helper, player.blockPosition(), pos, "position after teleporting");
            TestUtils.assertEquals(helper, player.getMainHandItem().getCount(), 4, "remaining ender pearls");
            Hats.assertDamage(helper, hat, 1, "after teleporting");
        } finally {
            nether.removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    public static void otherDimensionCanBeDisabled(GameTestHelper helper) {
        Config.with("ENDER_HELMET_INTERDIMENSIONAL_ENABLED", false, () -> {
            assertNotTeleported(helper, helmet(Level.NETHER, new BlockPos(8, 200, 8)), "with the option disabled");
            // the same dimension is still possible
            var player = player(helper, GameType.SURVIVAL, helmet(helper));
            TestUtils.use(helper, player);
            helper.assertTrue(isAtTarget(helper, player), "the option also disables the own dimension");
        });
        helper.succeed();
    }

    /** E.g. a dimension of a removed mod. */
    public static void unknownDimension(GameTestHelper helper) {
        var unknown = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("removed_mod", "dimension"));
        assertNotTeleported(helper, helmet(unknown, helper.absolutePos(TARGET)), "with an unknown dimension");
        helper.succeed();
    }

    /** The position is saved with the item and is sent to the client. */
    public static void positionIsSaved(GameTestHelper helper) {
        ItemStack hat = helmet(helper);
        var access = helper.getLevel().registryAccess();
        var tag = ItemStack.CODEC.encodeStart(access.createSerializationContext(NbtOps.INSTANCE), hat).getOrThrow();
        ItemStack loaded = ItemStack.CODEC.parse(access.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow();
        helper.assertTrue(ItemStack.matches(loaded, hat), "loaded " + TestUtils.describe(loaded) + " instead of " + TestUtils.describe(hat));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), access);
        var type = Constants.ENDER_HELMET_POSITION.get();
        type.streamCodec().encode(buffer, hat.get(type));
        TestUtils.assertEquals(helper, type.streamCodec().decode(buffer), hat.get(type), "position on the client");
        helper.succeed();
    }

}
