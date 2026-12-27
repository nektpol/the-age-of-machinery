package com.TheAgeOfMachinery.create;

import com.TheAgeOfMachinery.create.ownership.MachineOwnershipRegistry;
import com.TheAgeOfMachinery.create.workshop.WorkshopRegistry;
import com.TheAgeOfMachinery.runtime.CampaignRuntime;
import com.TheAgeOfMachinery.quest.ObjectiveTriggerType;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class PumpTransferBridge
{
    private static final int MAX_PATH = 256;

    private PumpTransferBridge()
    {
    }

    public static List<PumpBlockEntity> trace(ServerLevel level, BlockFace source, BlockFace destination, FluidStack fluid)
    {
        if (!level.getServer().isSameThread() || fluid.isEmpty()) return List.of();
        if (!hasActiveObjective(level, fluid)) return List.of();
        if (!loaded(level, source.getConnectedPos()) || !loaded(level, destination.getConnectedPos())) return List.of();

        List<BlockFace> path = FluidPathTrace.trace(destination, MAX_PATH, face -> upstream(level, source, face, fluid));
        List<PumpBlockEntity> pumps = new ArrayList<>();

        for (BlockFace face : path)
        {
            if (!(level.getBlockEntity(face.getPos()) instanceof PumpBlockEntity pump)) continue;
            if (!working(level, pump) || pump.getBlockState().getValue(PumpBlock.FACING) != face.getFace()) return List.of();

            pumps.add(pump);
        }

        return List.copyOf(pumps);
    }

    private static boolean hasActiveObjective(ServerLevel level, FluidStack fluid)
    {
        var runtime = CampaignRuntime.findIfStarted(level.getServer());

        if (runtime.isEmpty()) return false;

        String fluidId = BuiltInRegistries.FLUID.getKey(Objects.requireNonNull(fluid.getFluid())).toString();

        for (var player : level.getServer().getPlayerList().getPlayers())
        {
            var definition = runtime.get().getActiveQuestDefinition(player);

            if (definition.isPresent() && definition.get().objectives().stream().anyMatch(objective -> objective.trigger().type() == ObjectiveTriggerType.MACHINE_FLUID_TRANSFER && objective.trigger().itemId().equals(fluidId))) return true;
        }

        return false;
    }

    private static FluidPathTrace.Hop<BlockFace> upstream(ServerLevel level, BlockFace source, BlockFace outgoing, FluidStack fluid)
    {
        BlockPos position = outgoing.getPos();

        if (!loaded(level, position) || outgoing.equals(source)) return null;

        FluidTransportBehaviour pipe = BlockEntityBehaviour.get(level, position, FluidTransportBehaviour.TYPE);

        if (pipe == null || !matches(pipe.getFlow(outgoing.getFace()), fluid, false)) return null;

        Direction incoming = null;

        for (Direction side : Direction.values())
        {
            if (side == outgoing.getFace()) continue;

            PipeConnection.Flow flow = pipe.getFlow(side);

            if (flow == null || !flow.inbound) continue;
            if (incoming != null || !matches(flow, fluid, true)) return null;

            incoming = side;
        }

        if (incoming == null) return null;

        BlockFace inbound = new BlockFace(position, incoming);

        if (inbound.equals(source)) return new FluidPathTrace.Hop<>(null, true);

        return new FluidPathTrace.Hop<>(inbound.getOpposite(), false);
    }

    private static boolean matches(PipeConnection.Flow flow, FluidStack fluid, boolean inbound)
    {
        return flow != null && flow.complete && flow.inbound == inbound && FluidStack.isSameFluidSameComponents(flow.fluid, fluid);
    }

    private static boolean loaded(ServerLevel level, BlockPos position)
    {
        return level.getChunkSource().hasChunk(position.getX() >> 4, position.getZ() >> 4);
    }

    private static boolean working(ServerLevel level, PumpBlockEntity pump)
    {
        BlockPos position = pump.getBlockPos();
        return loaded(level, position) && !pump.isRemoved() && level.getBlockEntity(position) == pump && AllBlocks.MECHANICAL_PUMP.has(pump.getBlockState()) && Float.isFinite(pump.getSpeed()) && pump.getSpeed() != 0 && !pump.isOverStressed() && pump.isSpeedRequirementFulfilled();
    }

    public static void publish(ServerLevel level, List<PumpBlockEntity> pumps, FluidStack offered, int accepted)
    {
        if (pumps.isEmpty() || !level.getServer().isSameThread() || offered.isEmpty() || accepted <= 0 || accepted > offered.getAmount()) return;

        UUID operation = UUID.randomUUID();
        ResourceLocation fluid = BuiltInRegistries.FLUID.getKey(Objects.requireNonNull(offered.getFluid()));
        Set<UUID> creditedOwners = new HashSet<>();

        for (PumpBlockEntity pump : pumps)
        {
            if (!working(level, pump)) continue;

            MachineLocation location = new MachineLocation(level.dimension(), pump.getBlockPos());
            ResourceLocation machine = BuiltInRegistries.BLOCK.getKey(Objects.requireNonNull(pump.getBlockState().getBlock()));
            CreateObjectiveRouter.route(level, new FluidTransferCompletedEvent(location, machine, operation, fluid, accepted), creditedOwners);
            MachineOwnershipRegistry.find(level, pump.getBlockPos()).ifPresent(ownership -> creditedOwners.addAll(WorkshopRegistry.effectiveOwners(level, Objects.requireNonNull(ownership))));
        }
    }
}
