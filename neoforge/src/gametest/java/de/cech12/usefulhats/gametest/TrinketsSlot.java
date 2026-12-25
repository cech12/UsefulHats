package de.cech12.usefulhats.gametest;

import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Hat slot of Trinkets.
 */
public final class TrinketsSlot implements AccessorySlot {

    private static TrinketSlotAccess slot(ServerPlayer player) {
        var inventory = TrinketsApi.getAttachment(player).getInventory("head/hat");
        return inventory == null ? null : inventory.getSlotAccess(0);
    }

    @Override
    public boolean set(ServerPlayer player, ItemStack stack) {
        TrinketSlotAccess slot = slot(player);
        return slot != null && slot.set(stack);
    }

    @Override
    public ItemStack get(ServerPlayer player) {
        return slot(player).get();
    }

}
