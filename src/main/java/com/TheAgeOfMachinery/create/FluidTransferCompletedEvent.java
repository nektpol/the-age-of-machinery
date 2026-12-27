package com.TheAgeOfMachinery.create;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.UUID;

public record FluidTransferCompletedEvent(MachineLocation location, ResourceLocation machineBlockId, UUID operationId, ResourceLocation fluidId, int millibuckets) implements CreateMachineEvent
{
    public FluidTransferCompletedEvent
    {
        Objects.requireNonNull(location);
        Objects.requireNonNull(machineBlockId);
        Objects.requireNonNull(operationId);
        Objects.requireNonNull(fluidId);

        if (millibuckets <= 0) throw new IllegalArgumentException("Fluid transfer must be positive.");
    }
}
