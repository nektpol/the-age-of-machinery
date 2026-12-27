package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.ArmTransferBridge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ArmBlockEntity.class, remap = false)
public abstract class ArmBlockEntityMixin
{
    @Shadow
    ItemStack heldItem;

    @Shadow
    ArmBlockEntity.Phase phase;

    @WrapMethod(method = "depositItem")
    private void tam$observeDeposit(Operation<Void> original)
    {
        ArmBlockEntity arm = (ArmBlockEntity) (Object) this;
        boolean eligible = phase == ArmBlockEntity.Phase.MOVE_TO_OUTPUT && !heldItem.isEmpty() && ArmTransferBridge.canObserve(arm);
        ItemStack offered = eligible ? heldItem.copy() : ItemStack.EMPTY;

        original.call();

        // Create has committed the real insertion remainder to heldItem and reset the movement phase.
        if (eligible && (phase == ArmBlockEntity.Phase.SEARCH_INPUTS || phase == ArmBlockEntity.Phase.SEARCH_OUTPUTS)) ArmTransferBridge.onDepositCompleted(arm, offered, heldItem);
    }
}
