package net.phoenix.phoenix_fission.common.data;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.fluids.FluidBuilder;
import com.gregtechceu.gtceu.api.fluids.FluidState;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import net.minecraft.resources.ResourceLocation;
import net.phoenix.phoenix_fission.PhoenixFission;

public class PhoenixFissionMaterials {
    public static Material STEAM_WATER_MIXTURE;

    public static void init() {
        STEAM_WATER_MIXTURE = new Material.Builder(PhoenixFission.id("steam_water_mixture"))
                .fluid(FluidStorageKeys.LIQUID, new FluidBuilder()
                        .temperature(558)
                        .state(FluidState.LIQUID)
                        .density(700)
                        .viscosity(300)
                        .disableBucket()
                        .still(new ResourceLocation("gtceu", "block/fluids/fluid.steam.still"))
                        .flowing(new ResourceLocation("gtceu", "block/fluids/fluid.steam.flowing")))
                .color(0xFFE6F0F5)
                .buildAndRegister();
    }
}
