package fr.reluo.metro.registry;

import fr.reluo.metro.MetroMod;
import fr.reluo.metro.item.MetroSpawnItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Enregistrement des items du mod. */
public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MetroMod.MOD_ID);

    /** Item qui fait apparaître le métro (façon item minecart). */
    public static final DeferredItem<Item> METRO_TRAIN_ITEM = ITEMS.registerItem(
            "metro_train",
            MetroSpawnItem::new,
            props -> props.stacksTo(1)
    );

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(METRO_TRAIN_ITEM.get());
        }
    }

    private ModItems() {
    }
}
