package de.cech12.usefulhats.gametest;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ServiceLoader;

/**
 * The hat slot of Trinkets (Fabric) or Curios (NeoForge). These mods are part of the test runtime. The implementation is
 * in the gametest source set of the loader (see META-INF/services), Forge has none.
 */
public interface AccessorySlot {

    /** Null if there is no accessory mod for this loader. */
    AccessorySlot INSTANCE = ServiceLoader.load(AccessorySlot.class, AccessorySlot.class.getClassLoader()).findFirst().orElse(null);

    /**
     * Puts the stack into the hat slot.
     *
     * @return false if the slot does not exist or does not accept the stack
     */
    boolean set(ServerPlayer player, ItemStack stack);

    ItemStack get(ServerPlayer player);

    /** Called after every tick of a mock player, which is not ticked by the world. */
    default void tick(ServerPlayer player) {}

}
