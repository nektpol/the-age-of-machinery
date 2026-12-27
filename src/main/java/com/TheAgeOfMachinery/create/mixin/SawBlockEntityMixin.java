package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.MachineProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Mixin(value = SawBlockEntity.class, remap = false)
public abstract class SawBlockEntityMixin
{
    @WrapMethod(method = "applyRecipe")
    private void tam$observeRecipe(Operation<Void> original)
    {
        SawBlockEntity saw = (SawBlockEntity) (Object) this;
        ItemStack input = saw.inventory.getStackInSlot(0);
        boolean eligible = saw.getLevel() instanceof ServerLevel level && level.getServer().isSameThread() && !saw.inventory.appliedRecipe && !input.isEmpty() && !PackageItem.isPackage(input) && !input.hasCraftingRemainingItem();

        for (int slot = 1; eligible && slot < saw.inventory.getSlots(); slot++)
        {
            if (!saw.inventory.getStackInSlot(slot).isEmpty()) eligible = false;
        }

        original.call();

        if (!eligible || !saw.inventory.getStackInSlot(0).isEmpty()) return;

        List<ItemStack> outputs = new ArrayList<>();

        for (int slot = 1; slot < saw.inventory.getSlots(); slot++)
        {
            outputs.add(saw.inventory.getStackInSlot(slot));
        }

        MachineProcessingBridge.publish(saw, MachineProcessingBridge.countFinishedOutputs(outputs), UUID.randomUUID(), Set.of());
    }
}
