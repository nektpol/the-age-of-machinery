package com.TheAgeOfMachinery.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.fan.IAirCurrentSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class FanProcessingBridge
{
    private static final FanCompletionScope<TransportedResult, ResourceLocation> TRANSPORTED = new FanCompletionScope<>();
    private static final FanCompletionScope<ItemEntity, ResourceLocation> LOOSE = new FanCompletionScope<>();

    private FanProcessingBridge()
    {
    }

    private static boolean eligible(IAirCurrentSource source)
    {
        return source instanceof EncasedFanBlockEntity fan && fan.getLevel() instanceof ServerLevel level && level.getServer().isSameThread() && !fan.isVirtual() && AllBlocks.ENCASED_FAN.has(fan.getBlockState());
    }

    private static void publish(IAirCurrentSource source, Map<ResourceLocation, Integer> outputs)
    {
        if (source instanceof EncasedFanBlockEntity fan) MachineProcessingBridge.publish(fan, outputs, UUID.randomUUID(), Set.of());
    }

    public static void observeTransported(IAirCurrentSource source, Function<TransportedItemStack, TransportedResult> processor, Consumer<Function<TransportedItemStack, TransportedResult>> original)
    {
        TRANSPORTED.observe(eligible(source), () ->
        {
            original.accept(input ->
            {
                TransportedResult result = processor.apply(input);

                if (!result.doesNothing()) TRANSPORTED.expect(result);

                return result;
            });

            return null;
        }, outputs -> publish(source, outputs));
    }

    public static void accept(TransportedResult result, List<TransportedItemStack> outputs)
    {
        if (TRANSPORTED.expects(result)) TRANSPORTED.accept(result, MachineProcessingBridge.countFinishedOutputs(outputs.stream().map(output -> output.stack).toList()));
    }

    public static void excludeOverflow(TransportedResult result, ItemStack remainder)
    {
        if (!TRANSPORTED.expects(result) || remainder.isEmpty() || remainder.has(AllDataComponents.SEQUENCED_ASSEMBLY)) return;

        TRANSPORTED.exclude(result, BuiltInRegistries.ITEM.getKey(Objects.requireNonNull(remainder.getItem())), remainder.getCount());
    }

    public static boolean observeLoose(IAirCurrentSource source, ItemEntity input, Supplier<Boolean> original)
    {
        return LOOSE.observe(eligible(source) && input.level() == source.getAirCurrentWorld() && input.isAlive(), () ->
        {
            LOOSE.expect(input);
            boolean result = original.get();

            if (!result) LOOSE.discard(input);

            return result;
        }, outputs -> publish(source, outputs));
    }

    public static void acceptReplacement(ItemEntity input)
    {
        if (LOOSE.expects(input)) LOOSE.accept(input, MachineProcessingBridge.countFinishedOutputs(List.of(input.getItem())));
    }

    public static void acceptSpawn(ItemEntity input, ItemEntity output)
    {
        if (LOOSE.expects(input)) LOOSE.add(input, MachineProcessingBridge.countFinishedOutputs(List.of(output.getItem())));
    }
}
