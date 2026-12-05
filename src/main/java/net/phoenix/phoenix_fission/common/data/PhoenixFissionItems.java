package net.phoenix.phoenix_fission.common.data;

import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.world.item.Item;
import static net.phoenix.phoenix_fission.PhoenixFission.PHOENIX_REGISTRATE;

public class PhoenixFissionItems {
    public static ItemEntry<Item> SPENT_FUEL_ASSEMBLY;
    public static ItemEntry<Item> COOLED_SPENT_FUEL_ASSEMBLY;

    public static void init() {
        SPENT_FUEL_ASSEMBLY = PHOENIX_REGISTRATE
                .item("spent_fuel_assembly", Item::new)
                .register();

        COOLED_SPENT_FUEL_ASSEMBLY = PHOENIX_REGISTRATE
                .item("cooled_spent_fuel_assembly", Item::new)
                .register();
    }
}
