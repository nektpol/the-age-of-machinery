package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.FanProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.IAirCurrentSource;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Function;

@Mixin(value = AirCurrent.class, remap = false)
public abstract class AirCurrentMixin
{
    @Shadow
    @Final
    public IAirCurrentSource source;

    @WrapOperation(method = "tickAffectedEntities", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessing;applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z"))
    private boolean tam$observeLooseProcessing(ItemEntity input, FanProcessingType type, Operation<Boolean> original)
    {
        return FanProcessingBridge.observeLoose(source, input, () -> original.call(input, type));
    }

    @WrapOperation(method = "tickAffectedHandlers", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour;handleProcessingOnAllItems(Ljava/util/function/Function;)V"))
    private void tam$observeTransportedProcessing(TransportedItemStackHandlerBehaviour handler, Function<TransportedItemStack, TransportedResult> processor, Operation<Void> original)
    {
        FanProcessingBridge.observeTransported(source, processor, wrapped -> original.call(handler, wrapped));
    }
}
