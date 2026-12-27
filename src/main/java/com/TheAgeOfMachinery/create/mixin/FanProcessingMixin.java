package com.TheAgeOfMachinery.create.mixin;

import com.TheAgeOfMachinery.create.FanProcessingBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FanProcessing.class, remap = false)
public abstract class FanProcessingMixin
{
    @WrapOperation(method = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;setItem(Lnet/minecraft/world/item/ItemStack;)V"))
    private static void tam$observeReplacement(ItemEntity input, ItemStack output, Operation<Void> original)
    {
        original.call(input, output);
        FanProcessingBridge.acceptReplacement(input);
    }

    @WrapOperation(method = "applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean tam$observeSpawn(Level level, Entity output, Operation<Boolean> original, @Local(argsOnly = true) ItemEntity input)
    {
        boolean accepted = original.call(level, output);

        if (accepted && output instanceof ItemEntity item) FanProcessingBridge.acceptSpawn(input, item);

        return accepted;
    }
}
