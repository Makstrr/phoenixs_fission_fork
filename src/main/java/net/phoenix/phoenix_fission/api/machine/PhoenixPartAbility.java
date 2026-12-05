package net.phoenix.phoenix_fission.api.machine;

import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;

public class PhoenixPartAbility extends PartAbility {
   public static final PartAbility FISSION_SCRAM = new PartAbility("fission_scram");
   public static final PartAbility FISSION_SENSOR = new PartAbility("fission_sensor");
   public static final PartAbility FISSION_REDSTONE_IN = new PartAbility("fission_redstone_in");
   public static final PartAbility FISSION_REDSTONE_OUT = new PartAbility("fission_redstone_out");
   public static final PartAbility FISSION_PRESSURE_VALVE = new PartAbility("fission_pressure_valve");

   private PhoenixPartAbility() {
      super("");
   }
}
