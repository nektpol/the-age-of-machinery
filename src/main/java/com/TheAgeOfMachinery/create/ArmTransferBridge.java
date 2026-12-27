package com.TheAgeOfMachinery.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.UUID;

public final class ArmTransferBridge
{
    private ArmTransferBridge()
    {
    }

    public static boolean canObserve(ArmBlockEntity arm)
    {
        if (!(arm.getLevel() instanceof ServerLevel level) || !level.getServer().isSameThread()) return false;

        BlockPos position = arm.getBlockPos();
        return level.getChunkSource().hasChunk(position.getX() >> 4, position.getZ() >> 4) && !arm.isRemoved() && level.getBlockEntity(position) == arm && AllBlocks.MECHANICAL_ARM.has(arm.getBlockState());
    }

    public static void onDepositCompleted(ArmBlockEntity arm, ItemStack offered, ItemStack remainder)
    {
        if (offered.isEmpty() || !canObserve(arm)) return;
        if (!(arm.getLevel() instanceof ServerLevel level)) return;

        int accepted = TransferQuantity.accepted(offered.getCount(), remainder.isEmpty() ? 0 : remainder.getCount(), ItemStack.isSameItemSameComponents(offered, remainder));

        if (accepted <= 0) return;

        MachineLocation location = new MachineLocation(level.dimension(), arm.getBlockPos());
        ResourceLocation machineId = BuiltInRegistries.BLOCK.getKey(Objects.requireNonNull(arm.getBlockState().getBlock()));
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(Objects.requireNonNull(offered.getItem()));
        CreateObjectiveRouter.route(level, new MachineTransferCompletedEvent(location, machineId, UUID.randomUUID(), itemId, accepted));
    }
}
