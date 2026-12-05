package net.phoenix.phoenix_fission.datagen;

import com.tterrag.registrate.providers.ProviderType;
import net.phoenix.phoenix_fission.PhoenixFission;
import net.phoenix.phoenix_fission.datagen.lang.PhoenixMachineLangHandler;

public class PhoenixDatagen {
   public static void init() {
      PhoenixFission.PHOENIX_REGISTRATE.addDataGenerator(ProviderType.LANG, PhoenixMachineLangHandler::init);
   }
}
