package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.DeployerProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = BeltInventory.class, remap = false)
public abstract class BeltInventoryMixin
{
    @WrapOperation(method = "applyToEachWithin", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;getOutputs()Ljava/util/List;"))
    private List<TransportedItemStack> tam$observeAcceptedOutputs(TransportedResult result, Operation<List<TransportedItemStack>> original)
    {
        return DeployerProcessingBridge.accept(result, original.call(result));
    }
}
