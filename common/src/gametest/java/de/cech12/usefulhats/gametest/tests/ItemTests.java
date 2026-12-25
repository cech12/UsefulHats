package de.cech12.usefulhats.gametest.tests;

import de.cech12.usefulhats.Constants;
import de.cech12.usefulhats.UsefulHatsUtils;
import de.cech12.usefulhats.gametest.GameTestPlatform;
import de.cech12.usefulhats.gametest.Hats;
import de.cech12.usefulhats.gametest.KnownIssues;
import de.cech12.usefulhats.gametest.Platforms;
import de.cech12.usefulhats.gametest.Resources;
import de.cech12.usefulhats.gametest.TestUtils;
import de.cech12.usefulhats.gametest.UsefulHatsGameTests;
import de.cech12.usefulhats.platform.Services;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Properties that all hats have in common: registration, wearing, crafting, coloring, repairing, enchanting, resources.
 */
public final class ItemTests {

    private ItemTests() {}

    public static void register(UsefulHatsGameTests.TestCollector tests) {
        tests.add("item/are_registered", ItemTests::areRegistered);
        tests.add("item/are_put_on_by_right_click", ItemTests::arePutOnByRightClick);
        tests.add("item/are_crafted", ItemTests::areCrafted);
        tests.add("item/recipes_are_unlocked", ItemTests::recipesAreUnlocked);
        tests.add("item/can_be_dyed", ItemTests::canBeDyed);
        tests.add("item/can_be_repaired", ItemTests::canBeRepaired);
        tests.add("item/enchantments", ItemTests::enchantments);
        tests.add("item/creative_tab", ItemTests::creativeTab);
        tests.add("item/names_are_translated", ItemTests::namesAreTranslated);
        tests.add("item/models_and_textures_exist", ItemTests::modelsAndTexturesExist);
        tests.add("item/roman_numbers", ItemTests::romanNumbers);
    }

    /** All hats are helmets without protection and do not stack. */
    public static void areRegistered(GameTestHelper helper) {
        List<Item> hats = Hats.ALL.stream().map(Hats::item).toList();
        TestUtils.assertEquals(helper, Services.REGISTRY.getAllHatItems(), hats, "all hats");
        TestUtils.assertEquals(helper, BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(Constants.MOD_ID)).count(), (long) hats.size(), "number of items");
        for (Item item : hats) {
            ItemStack stack = new ItemStack(item);
            TestUtils.assertEquals(helper, stack.getMaxStackSize(), 1, "stack size of " + item);
            var equippable = stack.get(DataComponents.EQUIPPABLE);
            helper.assertTrue(equippable != null && equippable.slot() == EquipmentSlot.HEAD, item + " is no helmet");
            helper.assertFalse(equippable.damageOnHurt(), item + " is damaged by attacks");
            TestUtils.assertEquals(helper, equippable.cameraOverlay().isPresent(), item == Hats.item(Hats.AQUANAUT_HELMET), "camera overlay of " + item);
            stack.forEachModifier(EquipmentSlot.HEAD, (attribute, modifier) -> TestUtils.assertEquals(helper, modifier.amount(), 0.0, item + " changes " + attribute.getRegisteredName()));
        }
        // piglins do not attack players with the golden mining hat
        for (String name : Hats.ALL) {
            var player = TestUtils.player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.HEAD, Hats.stack(name));
            TestUtils.assertEquals(helper, PiglinAi.isWearingSafeArmor(player), name.equals(Hats.MINING_HAT), "piglins like " + name);
        }
        helper.succeed();
    }

    public static void arePutOnByRightClick(GameTestHelper helper) {
        for (String name : Hats.ALL) {
            var player = TestUtils.player(helper, GameType.SURVIVAL, Hats.stack(name));
            TestUtils.use(helper, player);
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Hats.item(name)), name + " was not put on");
            helper.assertTrue(player.getMainHandItem().isEmpty(), name + " is still in the hand");
        }
        helper.succeed();
    }

    private static CraftingInput helmet(Item sides, Item middle) {
        return grid(3, sides, middle, sides, sides, Items.AIR, sides);
    }

    private static CraftingInput grid(int width, Item... items) {
        return CraftingInput.of(width, items.length / width, Arrays.stream(items).map(ItemStack::new).toList());
    }

    public static void areCrafted(GameTestHelper helper) {
        Map<String, CraftingInput> recipes = new LinkedHashMap<>();
        recipes.put(Hats.AQUANAUT_HELMET, grid(3, Items.TURTLE_SCUTE, Items.TURTLE_HELMET, Items.TURTLE_SCUTE, Items.TURTLE_SCUTE, Items.GLASS_PANE, Items.TURTLE_SCUTE));
        recipes.put(Hats.BUNNY_EARS, grid(3, Items.RABBIT_HIDE, Items.AIR, Items.RABBIT_HIDE, Items.RABBIT_HIDE, Items.AIR, Items.RABBIT_HIDE, Items.CARROT, Items.CARROT, Items.CARROT));
        recipes.put(Hats.CHOPPING_HAT, helmet(Items.RABBIT_HIDE, Items.RABBIT_HIDE));
        recipes.put(Hats.ENDER_HELMET, helmet(Items.ENDER_PEARL, Items.ENDER_PEARL));
        recipes.put(Hats.HALO, grid(3, Items.AIR, Items.GLOWSTONE_DUST, Items.AIR, Items.GLOWSTONE_DUST, Items.NETHER_STAR, Items.GLOWSTONE_DUST, Items.AIR, Items.GLOWSTONE_DUST, Items.AIR));
        recipes.put(Hats.LUCKY_HAT, helmet(Items.WOOL.lime(), Items.RABBIT_FOOT));
        recipes.put(Hats.MINING_HAT, helmet(Items.GOLD_INGOT, Items.GLOWSTONE_DUST));
        recipes.put(Hats.MUSHROOM_HAT, helmet(Items.RED_MUSHROOM_BLOCK, Items.BROWN_MUSHROOM_BLOCK));
        recipes.put(Hats.POSTMAN_HAT, helmet(Items.LAPIS_LAZULI, Items.GOLD_NUGGET));
        recipes.put(Hats.SHULKER_HELMET, helmet(Items.PHANTOM_MEMBRANE, Items.SHULKER_SHELL));
        recipes.put(Hats.STOCKING_CAP, helmet(Items.STRING, Items.STRING));
        recipes.put(Hats.STRAW_HAT, helmet(Items.WHEAT, Items.WHEAT));
        recipes.put(Hats.WING_HELMET, grid(3, Items.FEATHER, Items.PHANTOM_MEMBRANE, Items.FEATHER, Items.PHANTOM_MEMBRANE, Items.AIR, Items.PHANTOM_MEMBRANE));
        TestUtils.assertEquals(helper, List.copyOf(recipes.keySet()), Hats.ALL, "tested recipes");
        recipes.forEach((name, input) -> {
            ItemStack result = TestUtils.craft(helper, input);
            helper.assertTrue(result.is(Hats.item(name)) && result.getCount() == 1, "the recipe of " + name + " crafts " + result);
        });
        helper.succeed();
    }

    public static void recipesAreUnlocked(GameTestHelper helper) {
        Map<String, List<Item>> unlocking = new LinkedHashMap<>();
        unlocking.put(Hats.AQUANAUT_HELMET, List.of(Items.TURTLE_HELMET));
        unlocking.put(Hats.BUNNY_EARS, List.of(Items.RABBIT_HIDE, Items.CARROT));
        unlocking.put(Hats.CHOPPING_HAT, List.of(Items.RABBIT_HIDE));
        unlocking.put(Hats.ENDER_HELMET, List.of(Items.ENDER_PEARL));
        unlocking.put(Hats.HALO, List.of(Items.NETHER_STAR));
        unlocking.put(Hats.LUCKY_HAT, List.of(Items.RABBIT_FOOT));
        unlocking.put(Hats.MINING_HAT, List.of(Items.GOLD_INGOT, Items.GLOWSTONE_DUST));
        unlocking.put(Hats.MUSHROOM_HAT, List.of(Items.RED_MUSHROOM_BLOCK, Items.BROWN_MUSHROOM_BLOCK, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM));
        unlocking.put(Hats.POSTMAN_HAT, List.of(Items.LAPIS_LAZULI, Items.GOLD_NUGGET));
        unlocking.put(Hats.SHULKER_HELMET, List.of(Items.SHULKER_SHELL));
        unlocking.put(Hats.STOCKING_CAP, List.of(Items.STRING));
        unlocking.put(Hats.STRAW_HAT, List.of(Items.WHEAT));
        unlocking.put(Hats.WING_HELMET, List.of(Items.FEATHER, Items.PHANTOM_MEMBRANE));
        unlocking.forEach((name, items) -> items.forEach(item ->
                TestUtils.assertUnlockedBy(helper, Constants.id("recipes/combat/" + name), Constants.id(name), new ItemStack(item), new ItemStack(Items.COBBLESTONE))));
        TestUtils.assertEquals(helper, List.copyOf(unlocking.keySet()), Hats.ALL, "tested recipes");
        helper.succeed();
    }

    /** Like leather armor: dyes color the hat, a cauldron removes the color. */
    public static void canBeDyed(GameTestHelper helper) {
        for (String name : Hats.ALL) {
            ItemStack hat = Hats.stack(helper, name, 2);
            hat.setDamageValue(7);
            helper.assertFalse(hat.has(DataComponents.DYED_COLOR), name + " is colored by default");
            ItemStack red = TestUtils.craft(helper, CraftingInput.of(2, 1, List.of(hat, new ItemStack(Items.DYE.red()))));
            ItemStack blue = TestUtils.craft(helper, CraftingInput.of(2, 1, List.of(hat, new ItemStack(Items.DYE.blue()))));
            helper.assertTrue(red.is(hat.getItem()) && red.has(DataComponents.DYED_COLOR), "coloring " + name + " gives " + TestUtils.describe(red));
            helper.assertFalse(red.get(DataComponents.DYED_COLOR).equals(blue.get(DataComponents.DYED_COLOR)), name + ": red and blue are the same color");
            TestUtils.assertEquals(helper, red.getDamageValue(), 7, "damage of " + name + " after coloring");
            TestUtils.assertEquals(helper, red.getEnchantments(), hat.getEnchantments(), "enchantments of " + name + " after coloring");
            helper.assertTrue(red.is(ItemTags.CAULDRON_CAN_REMOVE_DYE), "a cauldron does not remove the color of " + name);
        }
        helper.succeed();
    }

    /** Repair items for the anvil. */
    public static void canBeRepaired(GameTestHelper helper) {
        Map<String, List<Item>> materials = new LinkedHashMap<>();
        materials.put(Hats.AQUANAUT_HELMET, List.of(Items.TURTLE_SCUTE));
        materials.put(Hats.BUNNY_EARS, List.of(Items.CARROT, Items.RABBIT_HIDE));
        materials.put(Hats.CHOPPING_HAT, List.of(Items.RABBIT_HIDE));
        materials.put(Hats.ENDER_HELMET, List.of(Items.ENDER_PEARL));
        materials.put(Hats.HALO, List.of(Items.GLOWSTONE_DUST));
        materials.put(Hats.LUCKY_HAT, List.of(Items.RABBIT_FOOT));
        materials.put(Hats.MUSHROOM_HAT, List.of(Items.BROWN_MUSHROOM_BLOCK, Items.RED_MUSHROOM_BLOCK));
        materials.put(Hats.POSTMAN_HAT, List.of(Items.LAPIS_LAZULI));
        materials.put(Hats.SHULKER_HELMET, List.of(Items.SHULKER_SHELL, Items.PHANTOM_MEMBRANE));
        materials.put(Hats.STOCKING_CAP, List.of(Items.STRING));
        materials.put(Hats.STRAW_HAT, List.of(Items.WHEAT));
        materials.put(Hats.WING_HELMET, List.of(Items.FEATHER, Items.PHANTOM_MEMBRANE));
        materials.forEach((name, items) -> assertRepairedBy(helper, name, items));
        KnownIssues.run(helper, "KI-1: the mining hat cannot be repaired", Platforms.ALL, () -> assertRepairedBy(helper, Hats.MINING_HAT, List.of(Items.GOLD_INGOT)));
    }

    private static void assertRepairedBy(GameTestHelper helper, String name, List<Item> items) {
        for (Item item : items) {
            helper.assertTrue(Hats.stack(name).isValidRepairItem(new ItemStack(item)), item + " does not repair " + name);
        }
        helper.assertFalse(Hats.stack(name).isValidRepairItem(new ItemStack(Items.COBBLESTONE)), "cobblestone repairs " + name);
    }

    /** The effect of some hats can be increased with Efficiency. */
    public static void enchantments(GameTestHelper helper) {
        Set<String> efficiency = Set.of(Hats.AQUANAUT_HELMET, Hats.BUNNY_EARS, Hats.CHOPPING_HAT, Hats.LUCKY_HAT, Hats.MINING_HAT, Hats.POSTMAN_HAT, Hats.SHULKER_HELMET, Hats.STRAW_HAT);
        for (String name : Hats.ALL) {
            for (var enchantment : List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.VANISHING_CURSE, Enchantments.BINDING_CURSE)) {
                assertEnchantable(helper, name, enchantment, true);
            }
            assertEnchantable(helper, name, Enchantments.EFFICIENCY, efficiency.contains(name));
            for (var enchantment : List.of(Enchantments.PROTECTION, Enchantments.SHARPNESS, Enchantments.RESPIRATION)) {
                assertEnchantable(helper, name, enchantment, false);
            }
        }
        helper.succeed();
    }

    private static void assertEnchantable(GameTestHelper helper, String name, ResourceKey<Enchantment> enchantment, boolean expected) {
        var holder = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
        TestUtils.assertEquals(helper, GameTestPlatform.INSTANCE.canEnchant(Hats.stack(name), holder), expected, name + " can get " + enchantment.identifier());
    }

    /** The own creative tab contains all hats and shows a stocking cap. */
    public static void creativeTab(GameTestHelper helper) {
        TestUtils.creativeTab(helper, "combat"); // builds all tabs
        ResourceKey<CreativeModeTab> key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Constants.id("main_tab"));
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(key);
        TestUtils.assertEquals(helper, tab.getDisplayItems().stream().map(ItemStack::getItem).toList(), Hats.ALL.stream().map(Hats::item).toList(), "items of the tab");
        helper.assertTrue(tab.getIconItem().is(Hats.item(Hats.STOCKING_CAP)), "icon is " + tab.getIconItem());
        TestUtils.assertEquals(helper, Resources.english(tab.getDisplayName()), "Useful Hats", "name of the tab");
        helper.succeed();
    }

    public static void namesAreTranslated(GameTestHelper helper) {
        for (String name : Hats.ALL) {
            Resources.assertTranslated(helper, List.of(Hats.item(name).getDescriptionId()));
        }
        Resources.assertTranslated(helper, List.of("tabs.usefulhats.main_tab", "item.usefulhats.ender_helmet.message.position_saved",
                "item.usefulhats.ender_helmet.message.position_obstructed", "item.usefulhats.ender_helmet.message.wrong_dimension"));
        TestUtils.assertEquals(helper, Resources.english(Hats.stack(Hats.AQUANAUT_HELMET).getItemName()), "Aquanaut Helmet", "english name");
        helper.succeed();
    }

    /** Item models and the textures of the worn hats. The stocking cap looks different in December. */
    public static void modelsAndTexturesExist(GameTestHelper helper) {
        for (String name : Hats.ALL) {
            Resources.assertAllModels(helper, Resources.readAsset(helper, "items/" + name + ".json"));
            var asset = Hats.stack(name).get(DataComponents.EQUIPPABLE).assetId().orElseThrow().identifier().getPath();
            helper.assertTrue(asset.equals(name) || asset.equals("stocking_cap_xmas") && name.equals(Hats.STOCKING_CAP), name + " looks like " + asset);
            assertEquipmentTextures(helper, asset);
        }
        assertEquipmentTextures(helper, "stocking_cap");
        assertEquipmentTextures(helper, "stocking_cap_xmas");
        Resources.assertTexture(helper, Hats.stack(Hats.AQUANAUT_HELMET).get(DataComponents.EQUIPPABLE).cameraOverlay().orElseThrow().toString());
        helper.succeed();
    }

    private static void assertEquipmentTextures(GameTestHelper helper, String asset) {
        var layers = Resources.readAsset(helper, "equipment/" + asset + ".json").getAsJsonObject("layers").getAsJsonArray("humanoid");
        helper.assertFalse(layers.isEmpty(), asset + " has no layers");
        for (var layer : layers) {
            String[] texture = layer.getAsJsonObject().get("texture").getAsString().split(":");
            Resources.assertTexture(helper, texture[0] + ":entity/equipment/humanoid/" + texture[1]);
        }
    }

    /** Effect levels in the tooltips, level I is usually not shown. */
    public static void romanNumbers(GameTestHelper helper) {
        TestUtils.assertEquals(helper, UsefulHatsUtils.getRomanNumber(1, false), "", "level 1");
        TestUtils.assertEquals(helper, UsefulHatsUtils.getRomanNumber(1, true), " I", "level 1");
        List<String> numbers = List.of("II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X");
        for (int i = 0; i < numbers.size(); i++) {
            TestUtils.assertEquals(helper, UsefulHatsUtils.getRomanNumber(i + 2, false), " " + numbers.get(i), "level " + (i + 2));
        }
        TestUtils.assertEquals(helper, UsefulHatsUtils.getRomanNumber(11, false), " ?", "level 11");
        helper.succeed();
    }

}
