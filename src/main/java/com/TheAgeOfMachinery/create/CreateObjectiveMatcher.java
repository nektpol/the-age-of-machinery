package com.TheAgeOfMachinery.create;

import com.TheAgeOfMachinery.quest.ObjectiveTrigger;
import com.TheAgeOfMachinery.quest.ObjectiveTriggerType;

final class CreateObjectiveMatcher
{
    private CreateObjectiveMatcher()
    {
    }

    static int matchingAmount(ObjectiveTrigger trigger, CreateMachineEvent event, int remaining)
    {
        if (remaining <= 0 || !trigger.machineId().equals(event.machineBlockId().toString())) return 0;

        if (event instanceof KineticPowerEvent kinetic && trigger.type() == ObjectiveTriggerType.KINETIC_ACTIVE)
        {
            return !kinetic.overstressed() && Math.abs(kinetic.speed()) >= trigger.minSpeed() ? 1 : 0;
        }

        if (event instanceof ProcessingCompletedEvent processing && trigger.type() == ObjectiveTriggerType.MACHINE_PROCESS)
        {
            return trigger.itemId().equals(processing.outputItemId().toString()) ? Math.min(processing.outputAmount(), remaining) : 0;
        }

        if (event instanceof FluidTransferCompletedEvent transfer && trigger.type() == ObjectiveTriggerType.MACHINE_FLUID_TRANSFER)
        {
            return trigger.itemId().equals(transfer.fluidId().toString()) ? Math.min(transfer.millibuckets(), remaining) : 0;
        }

        if (event instanceof MachineTransferCompletedEvent transfer && trigger.type() == ObjectiveTriggerType.MACHINE_TRANSFER)
        {
            return trigger.itemId().equals(transfer.itemId().toString()) ? Math.min(transfer.amount(), remaining) : 0;
        }

        return 0;
    }
}
