package com.TheAgeOfMachinery.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class DeployerProcessingBridge
{
    private static final ProcessingCommitScope<TransportedResult, ResourceLocation> SCOPE = new ProcessingCommitScope<>();

    private DeployerProcessingBridge()
    {
    }

    public static void activate(DeployerBlockEntity deployer, TransportedItemStack input, Runnable operation)
    {
        boolean eligible = deployer.getLevel() instanceof ServerLevel level && level.getServer().isSameThread() && !input.stack.isEmpty() && !input.stack.hasCraftingRemainingItem();

        // Even an ineligible nested activation must isolate its observations from its caller.
        SCOPE.observe(eligible, operation, outputs -> MachineProcessingBridge.publish(deployer, outputs, UUID.randomUUID(), Set.of()));
    }

    public static void expect(TransportedResult result)
    {
        // The alternate conversion path is the unprocessed input remainder, not a result.
        if (result.hasHeldOutput()) SCOPE.expect(result);
    }

    public static List<TransportedItemStack> accept(TransportedResult result, List<TransportedItemStack> outputs)
    {
        if (SCOPE.expects(result)) SCOPE.accept(result, MachineProcessingBridge.countFinishedOutputs(outputs.stream().map(output -> output.stack).toList()));

        return outputs;
    }

    public static void excludeOverflow(TransportedResult result, ItemStack remainder)
    {
        if (!SCOPE.expects(result) || remainder.isEmpty() || remainder.has(AllDataComponents.SEQUENCED_ASSEMBLY)) return;

        SCOPE.exclude(result, BuiltInRegistries.ITEM.getKey(Objects.requireNonNull(remainder.getItem())), remainder.getCount());
    }
}
