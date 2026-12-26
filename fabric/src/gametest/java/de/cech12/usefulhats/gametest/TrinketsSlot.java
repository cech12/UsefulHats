package de.cech12.usefulhats.gametest;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Hat slot of Trinkets.
 */
public final class TrinketsSlot implements AccessorySlot {

    private static TrinketInventory slot(ServerPlayer player) {
        var head = TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory().get("head");
        return head == null ? null : head.get("hat");
    }

    @Override
    public boolean set(ServerPlayer player, ItemStack stack) {
        TrinketInventory slot = slot(player);
        if (slot == null || !stack.isEmpty() && !TrinketsApi.evaluatePredicateSet(slot.getSlotType().getValidatorPredicates(), stack, new SlotReference(slot, 0), player)) {
            return false;
        }
        slot.setItem(0, stack);
        return true;
    }

    @Override
    public ItemStack get(ServerPlayer player) {
        return slot(player).getItem(0);
    }

}
