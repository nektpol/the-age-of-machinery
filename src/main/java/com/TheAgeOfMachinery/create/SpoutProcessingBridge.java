package com.TheAgeOfMachinery.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class SpoutProcessingBridge
{
    private static final ProcessingCommitScope<TransportedResult, ResourceLocation> SCOPE = new ProcessingCommitScope<>();

    private SpoutProcessingBridge()
    {
    }

    public static <R> R observe(SpoutBlockEntity spout, TransportedItemStack input, Supplier<FluidStack> tank, Supplier<R> original)
    {
        boolean eligible = spout.getLevel() instanceof ServerLevel level && level.getServer().isSameThread() && !spout.isVirtual() && spout.processingTicks == 5 && !input.stack.isEmpty();
        FluidStack before = eligible ? tank.get().copy() : FluidStack.EMPTY;
        int beforeCount = input.stack.getCount();

        return SCOPE.observeResult(eligible && !before.isEmpty(), original, outputs ->
        {
            FluidStack after = tank.get();

            if (input.stack.getCount() >= beforeCount || !consumed(before, after)) return;

            MachineProcessingBridge.publish(spout, outputs, UUID.randomUUID(), Set.of());
        });
    }

    private static boolean consumed(FluidStack before, FluidStack after)
    {
        return !before.isEmpty() && (after.isEmpty() || FluidStack.isSameFluidSameComponents(before, after) && after.getAmount() < before.getAmount());
    }

    public static void expect(TransportedResult result)
    {
        SCOPE.expect(result);
    }

    public static void accept(TransportedResult result, List<TransportedItemStack> outputs)
    {
        if (SCOPE.expects(result)) SCOPE.accept(result, MachineProcessingBridge.countFinishedOutputs(outputs.stream().map(output -> output.stack).toList()));
    }

    public static void excludeOverflow(TransportedResult result, ItemStack remainder)
    {
        if (!SCOPE.expects(result) || remainder.isEmpty() || remainder.has(AllDataComponents.SEQUENCED_ASSEMBLY)) return;

        SCOPE.exclude(result, BuiltInRegistries.ITEM.getKey(Objects.requireNonNull(remainder.getItem())), remainder.getCount());
    }
}
