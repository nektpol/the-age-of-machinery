package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.SpoutProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SpoutBlockEntity.class, remap = false)
public abstract class SpoutBlockEntityMixin
{
    @Shadow
    private FluidStack getCurrentFluidInTank()
    {
        throw new AssertionError();
    }

    @WrapMethod(method = "whenItemHeld")
    private ProcessingResult tam$observeFilling(TransportedItemStack input, TransportedItemStackHandlerBehaviour handler, Operation<ProcessingResult> original)
    {
        SpoutBlockEntity spout = (SpoutBlockEntity) (Object) this;
        return SpoutProcessingBridge.observe(spout, input, this::getCurrentFluidInTank, () -> original.call(input, handler));
    }

    @WrapOperation(method = "whenItemHeld", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour;handleProcessingOnItem(Lcom/simibubi/create/content/kinetics/belt/transport/TransportedItemStack;Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;)V"))
    private void tam$expectResult(TransportedItemStackHandlerBehaviour handler, TransportedItemStack input, TransportedResult result, Operation<Void> original)
    {
        SpoutProcessingBridge.expect(result);
        original.call(handler, input, result);
    }
}
