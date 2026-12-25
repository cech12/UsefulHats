package de.cech12.usefulhats.item;

import de.cech12.usefulhats.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

public class HaloItem extends AbstractHatItem implements IAttackTargetChanger, IMobEntityChanger, IEquipmentChangeListener {

    private static final Map<LivingEntity, Integer> PREVIOUS_DAMAGE_TICK_OF_ENTITY = new WeakHashMap<>();

    public HaloItem(String name) {
        super(name, HatArmorMaterials.HALO, Services.CONFIG::getHaloDurability, Services.CONFIG::isHaloDamageEnabled);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull TooltipDisplay display, @NotNull Consumer<Component> tooltip, @NotNull TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        tooltip.accept(Component.translatable("item.usefulhats.halo.desc.no_attack").withStyle(ChatFormatting.BLUE));
        tooltip.accept(Component.translatable("item.usefulhats.halo.desc.beware_of_nether").withStyle(ChatFormatting.RED));
    }

    private static boolean isNether(Level level, Vec3 pos) {
        return level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)
                && !level.environmentAttributes().getValue(EnvironmentAttributes.PIGLINS_ZOMBIFY, pos);
    }

    @Override
    public void onEntityJoinWorldEvent(LivingEntity entity) {
        // add attack goal to all neutral nether mobs against living entities wearing a halo (only in nether)
        // - Hoglins/Zoglins (hostile) - nothing to do
        // - Piglins (hostile except golden armor) - TODO add the goal unrelated to golden armor - difficult because of its brain implementation
        // - Zombified Piglins (neutral) - add the goal
        if (entity instanceof ZombifiedPiglin zombifiedPiglin) {
            Services.REGISTRY.addGoalToMob(zombifiedPiglin, 1, new NearestHaloTargetGoal(zombifiedPiglin, this));
        }
    }

    @Override
    public boolean avoidMobChangingTarget(ItemStack stack, LivingEntity entity, LivingEntity target) {
        // avoid to get attacked from non-boss mob entities outside the nether
        if (Services.REGISTRY.isBossEntity(entity) || isNether(target.level(), target.position())) return false;
        if (this.enabledDamageConfig.get()) {
            //damage stack each second
            Integer previousDamageTick = PREVIOUS_DAMAGE_TICK_OF_ENTITY.get(target);
            //a respawned player has the same id, but its tick count starts at 0
            if (previousDamageTick == null || previousDamageTick > target.tickCount || previousDamageTick + 20 <= target.tickCount) {
                this.damageHatItemByOne(stack, target);
                PREVIOUS_DAMAGE_TICK_OF_ENTITY.put(target, target.tickCount);
            }
        }
        //mobs that were too far away when the halo was equipped still have their target
        if (entity instanceof Mob mob && mob.getTarget() == target) {
            mob.setTarget(null);
        }
        return true;
    }

    @Override
    public void onEquippedHatItem(LivingEntity entity, ItemStack newStack) {
        if (isNether(entity.level(), entity.position())) return;
        //all aggressive entities in range should forget their targets, when halo is equipped
        Vec3 entityPos = entity.position();
        int range = 32;
        AABB radius = new AABB(entityPos.x()-range, entityPos.y()-range, entityPos.z()-range, entityPos.x()+range, entityPos.y()+range, entityPos.z()+range);
        entity.level().getEntitiesOfClass(Mob.class, radius, mob -> mob.getTarget() == entity && !Services.REGISTRY.isBossEntity(mob))
                .forEach(mob -> mob.setTarget(null));
    }

    private static class NearestHaloTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {
        NearestHaloTargetGoal(Mob mobEntity, IMobEntityChanger hatItem) {
            super(mobEntity, LivingEntity.class, 0, true, false,
                    (entity, level) -> {
                        if (isNether(level, entity.position())) {
                            for (ItemStack headSlotItemStack : Services.REGISTRY.getEquippedHatItemStacks(entity)) {
                                if (headSlotItemStack.getItem() == hatItem) {
                                    return true;
                                }
                            }
                        }
                        return false;
                    });
        }
    }
}
