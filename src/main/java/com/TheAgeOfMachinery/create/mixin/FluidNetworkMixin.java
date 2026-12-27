package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.PumpTransferBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.fluids.FlowSource;
import com.simibubi.create.content.fluids.FluidNetwork;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = FluidNetwork.class, remap = false)
public abstract class FluidNetworkMixin
{
    @Shadow
    Level world;

    @Shadow
    BlockFace start;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int tam$observeFill(IFluidHandler handler, FluidStack offered, IFluidHandler.FluidAction action, Operation<Integer> original, @Local Pair<BlockFace, FlowSource> pair)
    {
        if (action != IFluidHandler.FluidAction.EXECUTE || !(world instanceof ServerLevel level) || offered.isEmpty()) return original.call(handler, offered, action);

        List<PumpBlockEntity> pumps = PumpTransferBridge.trace(level, start, pair.getFirst(), offered);
        FluidStack snapshot = pumps.isEmpty() ? FluidStack.EMPTY : offered.copy();
        int accepted = original.call(handler, offered, action);

        PumpTransferBridge.publish(level, pumps, snapshot, accepted);
        return accepted;
    }
}
