package net.phoenix.phoenix_fission;

import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

@GTAddon
public class PhoenixGTAddon implements IGTAddon {
   public GTRegistrate getRegistrate() {
      return PhoenixFission.PHOENIX_REGISTRATE;
   }

   public void initializeAddon() {
   }

   public String addonModId() {
      return "phoenix_fission";
   }

   public void registerElements() {
      IGTAddon.super.registerElements();
   }
}
