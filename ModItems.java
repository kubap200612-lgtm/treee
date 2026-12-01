package pl.creators.realtrees;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistryEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import pl.creators.realtrees.item.AcornItem;

import java.util.function.Function;

public final class ModItems {
    private ModItems() {}

    public static final Item BARK = register("bark", Item::new, new Item.Settings());

    public static final Item ACORN = register("acorn", AcornItem::new, new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(1).saturationModifier(0.1f).build()));

    public static final Item HAZELNUT = register("hazelnut", Item::new, new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(2).saturationModifier(0.4f).build()));

    private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, RealTrees.id(name));
        return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
    }

    public static void init() {
        Registry.register(Registries.ITEM_GROUP, RealTrees.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(ModBlocks.BARK_BLOCK))
                .displayName(Text.translatable("itemGroup.realtrees"))
                .entries((ctx, e) -> {
                    e.add(ModBlocks.BARK_BLOCK);
                    e.add(ModBlocks.MOSSY_BARK_BLOCK);
                    e.add(BARK);
                    e.add(ModBlocks.OAK_HOLLOW);
                    e.add(ModBlocks.BIRCH_HOLLOW);
                    e.add(ModBlocks.SPRUCE_HOLLOW);
                    e.add(ModBlocks.BRACKET_FUNGUS);
                    e.add(ACORN);
                    e.add(HAZELNUT);
                })
                .build());

        CompostingChanceRegistry.INSTANCE.add(ACORN, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(HAZELNUT, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(BARK, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(ModBlocks.BRACKET_FUNGUS, 0.65f);

        FuelRegistryEvents.BUILD.register((builder, context) -> builder.add(BARK, 100));
    }
}
