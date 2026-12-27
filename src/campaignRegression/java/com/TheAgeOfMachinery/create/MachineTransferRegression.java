package com.TheAgeOfMachinery.create;

import com.TheAgeOfMachinery.quest.ObjectiveTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class MachineTransferRegression
{
    public static void main(String[] args)
    {
        MachineLocation location = new MachineLocation(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("minecraft:overworld")), BlockPos.ZERO);
        ResourceLocation arm = ResourceLocation.parse("create:mechanical_arm");
        ResourceLocation iron = ResourceLocation.parse("minecraft:iron_ingot");
        ResourceLocation gold = ResourceLocation.parse("minecraft:gold_ingot");
        UUID operation = UUID.randomUUID();

        ObjectiveTrigger transfer = ObjectiveTrigger.machineTransfer(arm.toString(), iron.toString());
        MachineTransferCompletedEvent delivery = new MachineTransferCompletedEvent(location, arm, operation, iron, 8);

        require(CreateObjectiveMatcher.matchingAmount(transfer, delivery, 32) == 8, "Actual delivery not counted.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, delivery, 3) == 3, "Progress was not capped.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, delivery, 0) == 0, "Completed objective credited.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, new MachineTransferCompletedEvent(location, arm, operation, gold, 8), 32) == 0, "Wrong deposited item credited.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, new MachineTransferCompletedEvent(location, ResourceLocation.parse("create:mechanical_press"), operation, iron, 8), 32) == 0, "Wrong machine credited.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, new KineticPowerEvent(location, arm, 32, false), 32) == 0, "Rotation counted as delivery.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, new ProcessingCompletedEvent(location, arm, operation, iron, 8), 32) == 0, "Processing counted as delivery.");
        require(CreateObjectiveMatcher.matchingAmount(ObjectiveTrigger.machineProcess(arm.toString(), iron.toString()), delivery, 32) == 0, "Delivery counted as production.");
        require(CreateObjectiveMatcher.matchingAmount(ObjectiveTrigger.pickupItem(iron.toString()), delivery, 32) == 0, "Delivery counted as player pickup.");
        require(CreateObjectiveMatcher.matchingAmount(ObjectiveTrigger.kineticActive(arm.toString(), 16), delivery, 32) == 0, "Delivery counted as rotation.");

        ResourceLocation pump = ResourceLocation.parse("create:mechanical_pump");
        ResourceLocation water = ResourceLocation.parse("minecraft:water");
        ObjectiveTrigger fluid = ObjectiveTrigger.machineFluidTransfer(pump.toString(), water.toString());
        FluidTransferCompletedEvent accepted = new FluidTransferCompletedEvent(location, pump, operation, water, 250);

        require(CreateObjectiveMatcher.matchingAmount(fluid, accepted, 1000) == 250, "Millibuckets were not counted.");
        require(CreateObjectiveMatcher.matchingAmount(fluid, accepted, 100) == 100, "Fluid progress was not capped.");
        require(CreateObjectiveMatcher.matchingAmount(fluid, new FluidTransferCompletedEvent(location, pump, operation, ResourceLocation.parse("minecraft:lava"), 250), 1000) == 0, "Wrong fluid credited.");
        require(CreateObjectiveMatcher.matchingAmount(fluid, new KineticPowerEvent(location, pump, 32, false), 1000) == 0, "Rotation counted as fluid transfer.");
        require(CreateObjectiveMatcher.matchingAmount(fluid, new MachineTransferCompletedEvent(location, pump, operation, water, 8), 1000) == 0, "Item transfer counted as fluid.");
        require(CreateObjectiveMatcher.matchingAmount(ObjectiveTrigger.machineProcess(pump.toString(), water.toString()), accepted, 1000) == 0, "Fluid transfer counted as item output.");
        require(CreateObjectiveMatcher.matchingAmount(transfer, accepted, 1000) == 0, "Fluid transfer counted as arm delivery.");

        System.out.println("PASS: item/fluid transfer quantities, progress caps, machine/resource matching and trigger isolation.");
    }

    private static void require(boolean valid, String message)
    {
        if (!valid) throw new AssertionError(message);
    }
}
