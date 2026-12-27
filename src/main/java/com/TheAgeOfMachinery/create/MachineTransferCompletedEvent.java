package com.TheAgeOfMachinery.create;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.UUID;

public record MachineTransferCompletedEvent(MachineLocation location, ResourceLocation machineBlockId, UUID operationId, ResourceLocation itemId, int amount) implements CreateMachineEvent
{
    public MachineTransferCompletedEvent
    {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(machineBlockId, "machineBlockId");
        Objects.requireNonNull(operationId, "operationId");
        Objects.requireNonNull(itemId, "itemId");

        if (amount <= 0) throw new IllegalArgumentException("Transferred amount must be positive");
    }
}
