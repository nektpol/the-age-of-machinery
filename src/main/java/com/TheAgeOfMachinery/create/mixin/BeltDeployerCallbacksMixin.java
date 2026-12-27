package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.DeployerProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BeltDeployerCallbacks.class, remap = false)
public abstract class BeltDeployerCallbacksMixin
{
    @WrapMethod(method = "activate")
    private static void tam$observeActivation(TransportedItemStack input, TransportedItemStackHandlerBehaviour handler, DeployerBlockEntity deployer, Recipe<?> recipe, Operation<Void> original)
    {
        DeployerProcessingBridge.activate(deployer, input, () -> original.call(input, handler, deployer, recipe));
    }

    @WrapOperation(method = "activate", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour;handleProcessingOnItem(Lcom/simibubi/create/content/kinetics/belt/transport/TransportedItemStack;Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;)V"))
    private static void tam$expectResult(TransportedItemStackHandlerBehaviour handler, TransportedItemStack input, TransportedResult result, Operation<Void> original)
    {
        DeployerProcessingBridge.expect(result);
        original.call(handler, input, result);
    }
}
