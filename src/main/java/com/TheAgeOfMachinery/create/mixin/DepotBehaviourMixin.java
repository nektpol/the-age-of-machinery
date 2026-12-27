package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.DeployerProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = DepotBehaviour.class, remap = false)
public abstract class DepotBehaviourMixin
{
    @WrapOperation(method = "applyToAllItems", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour$TransportedResult;getOutputs()Ljava/util/List;"))
    private List<TransportedItemStack> tam$observeAcceptedOutputs(TransportedResult result, Operation<List<TransportedItemStack>> original)
    {
        return DeployerProcessingBridge.accept(result, original.call(result));
    }

    @WrapOperation(method = "applyToAllItems", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/items/ItemHandlerHelper;insertItemStacked(Lnet/neoforged/neoforge/items/IItemHandler;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack tam$excludeOverflow(IItemHandler inventory, ItemStack output, boolean simulate, Operation<ItemStack> original, @Local TransportedResult result)
    {
        ItemStack remainder = original.call(inventory, output, simulate);
        DeployerProcessingBridge.excludeOverflow(result, remainder);
        return remainder;
    }
}
