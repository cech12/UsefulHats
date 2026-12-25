package de.cech12.usefulhats;

import de.cech12.usefulhats.compat.TrinketsCompat;
import de.cech12.usefulhats.init.ModCreativeTabs;
import de.cech12.usefulhats.init.ModItems;
import de.cech12.usefulhats.platform.Services;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.EquipmentSlot;

public class UsefulHatsFabricMod implements ModInitializer {

    @Override
    public void onInitialize() {
        CommonLoader.init();
        ModItems.init();
        ModCreativeTabs.init();

        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, from, to) -> {
            if (slot == EquipmentSlot.HEAD) {
                UsefulHatsEventUtils.onHeadEquipmentChange(entity, from, to);
            }
        });

        if (Services.PLATFORM.isModLoaded(TrinketsCompat.MOD_ID)) {
            TrinketsCompat.register();
        }
        //if (Services.PLATFORM.isModLoaded(Constants.ACCESSORIES_MOD_ID)) {
        //    AccessoriesCompat.register();
        //}
    }

}
