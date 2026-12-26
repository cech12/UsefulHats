package de.cech12.usefulhats.gametest;

import de.cech12.usefulhats.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

import java.util.List;

/**
 * All hats by name, and players that wear them. The players are not part of the level, so the tests tick them on their
 * own: {@link #tick} runs everything that the game does in one tick (effects, movement, equipment changes, hats).
 */
public final class Hats {

    public static final String AQUANAUT_HELMET = "aquanaut_helmet";
    public static final String BUNNY_EARS = "bunny_ears";
    public static final String CHOPPING_HAT = "chopping_hat";
    public static final String ENDER_HELMET = "ender_helmet";
    public static final String HALO = "halo";
    public static final String LUCKY_HAT = "lucky_hat";
    public static final String MINING_HAT = "mining_hat";
    public static final String MUSHROOM_HAT = "mushroom_hat";
    public static final String POSTMAN_HAT = "postman_hat";
    public static final String SHULKER_HELMET = "shulker_helmet";
    public static final String STOCKING_CAP = "stocking_cap";
    public static final String STRAW_HAT = "straw_hat";
    public static final String WING_HELMET = "wing_helmet";

    /** All hats in the order of the creative tab. */
    public static final List<String> ALL = List.of(AQUANAUT_HELMET, BUNNY_EARS, CHOPPING_HAT, ENDER_HELMET, HALO, LUCKY_HAT,
            MINING_HAT, MUSHROOM_HAT, POSTMAN_HAT, SHULKER_HELMET, STOCKING_CAP, STRAW_HAT, WING_HELMET);

    private Hats() {}

    public static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Constants.id(name)).orElseThrow(() -> new IllegalArgumentException("Unknown hat " + name));
    }

    public static ItemStack stack(String name) {
        return new ItemStack(item(name));
    }

    /** @return hat with the given level of the enchantment Efficiency (0: not enchanted) */
    public static ItemStack stack(GameTestHelper helper, String name, int efficiency) {
        ItemStack stack = stack(name);
        if (efficiency > 0) {
            stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), efficiency);
        }
        return stack;
    }

    /** @return survival player that has been wearing the hat for one tick */
    public static ServerPlayer wearing(GameTestHelper helper, ItemStack hat) {
        return wearing(helper, hat, ItemStack.EMPTY);
    }

    /** @return survival player that holds an item and has been wearing the hat for one tick */
    public static ServerPlayer wearing(GameTestHelper helper, ItemStack hat, ItemStack mainHand) {
        ServerPlayer player = TestUtils.player(helper, GameType.SURVIVAL, mainHand);
        player.setItemSlot(EquipmentSlot.HEAD, hat);
        tick(player, 1);
        return player;
    }

    /** Ticks a player that is not part of the level. */
    public static void tick(ServerPlayer player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            player.tickCount++;
            player.doTick();
            if (AccessorySlot.INSTANCE != null) {
                AccessorySlot.INSTANCE.tick(player);
            }
        }
    }

    /** Takes off the hat. */
    public static void takeOff(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        tick(player, 1);
    }

    /** @return effect with its amplifier as text, "none" without this effect */
    public static String effect(LivingEntity entity, Holder<MobEffect> effect) {
        MobEffectInstance instance = entity.getEffect(effect);
        return instance == null ? "none" : "level " + (instance.getAmplifier() + 1);
    }

    public static void assertEffect(GameTestHelper helper, LivingEntity entity, Holder<MobEffect> effect, int level, String situation) {
        TestUtils.assertEquals(helper, effect(entity, effect), level == 0 ? "none" : "level " + level, effect.getRegisteredName() + " " + situation);
    }

    public static void assertDamage(GameTestHelper helper, ItemStack hat, int damage, String situation) {
        TestUtils.assertEquals(helper, hat.getDamageValue(), damage, "damage of the hat " + situation);
    }

    /** Raw option name of a hat, e.g. {@code option("halo", "DURABILITY")} is HALO_DURABILITY. */
    public static String option(String hat, String option) {
        return hat.toUpperCase(java.util.Locale.ROOT) + "_" + option;
    }

}
