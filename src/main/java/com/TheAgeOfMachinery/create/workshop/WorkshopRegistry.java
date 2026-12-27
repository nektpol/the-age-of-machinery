package com.TheAgeOfMachinery.create.workshop;

import com.TheAgeOfMachinery.create.ownership.MachineOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Set;
import java.util.UUID;

public final class WorkshopRegistry
{
    private WorkshopRegistry()
    {
    }

    // Only call after the machine registry has validated the installation at this location.
    public static Set<UUID> effectiveOwners(ServerLevel level, MachineOwnership installation)
    {
        if (!level.dimension().equals(installation.location().dimension())) throw new IllegalArgumentException("Machine belongs to another dimension.");
        BlockPos pos = installation.location().position();
        String dimension = level.dimension().location().toString();
        return WorkshopSavedData.get(level.getServer()).effectiveOwners(dimension, pos.getX(), pos.getY(), pos.getZ(), installation.owners());
    }
}
