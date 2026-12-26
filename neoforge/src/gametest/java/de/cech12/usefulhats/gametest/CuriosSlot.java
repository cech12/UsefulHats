package de.cech12.usefulhats.gametest;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.EventHooks;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.common.data.CuriosSlotResources;

/**
 * Head slot of Curios.
 */
public final class CuriosSlot implements AccessorySlot {

    private static final String SLOT = "head";

    @Override
    public boolean set(ServerPlayer player, ItemStack stack) {
        ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        if (inventory.getCurios().isEmpty()) {
            inventory.reset(); // Curios does this when the player joins the world
        }
        if (inventory.getStacksHandler(SLOT).isEmpty()
                || !stack.isEmpty() && !CuriosApi.isStackValid(new SlotContext(SLOT, player, 0, false, true), stack)) {
            return false;
        }
        inventory.setEquippedCurio(SLOT, 0, stack);
        return true;
    }

    @Override
    public void tick(ServerPlayer player) {
        if (CuriosSlotResources.CLIENT.getSlots().isEmpty()) {
            // without a dedicated server Curios waits for the client that receives the slots, which does not exist here
            CuriosSlotResources.CLIENT.setSlots(CuriosSlotResources.SERVER.getSlots());
        }
        EventHooks.fireEntityTickPost(player); // Curios uses this event
    }

    @Override
    public ItemStack get(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler(SLOT).orElseThrow().getStacks().getStackInSlot(0);
    }

}
