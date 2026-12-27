package com.TheAgeOfMachinery.create.workshop;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Set;
import java.util.UUID;

import static com.TheAgeOfMachinery.create.workshop.WorkshopDirectoryRegression.check;

public final class WorkshopPersistenceRegression
{
    public static void main(String[] args)
    {
        WorkshopDirectoryRegression.main(args);
        String dimension = "minecraft:overworld";
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        WorkshopSavedData original = new WorkshopSavedData();
        WorkshopBounds bounds = new WorkshopBounds(dimension, -16, 60, -16, 16, 80, 16);
        Workshop workshop = original.create(alice, bounds);
        original.setRegistration(workshop.id(), alice, true);
        original.join(workshop.id(), bob);
        original.setRegistration(workshop.id(), bob, false);

        CompoundTag tag = original.write(new CompoundTag());
        WorkshopSavedData restored = WorkshopSavedData.load(tag);
        Workshop reloaded = restored.find(workshop.id()).orElseThrow();
        check(reloaded.bounds().equals(bounds) && !reloaded.registrationOpen() && reloaded.members().equals(Set.of(alice, bob)), "roundtrip identity, bounds, closure and membership");
        check(restored.at(dimension, 0, 65, 0).orElseThrow().equals(reloaded), "restored spatial index");
        check(restored.memberships(bob).equals(java.util.List.of(reloaded)), "restored membership index");
        check(restored.effectiveOwners(dimension, 0, 65, 0, Set.of(alice)).equals(Set.of(alice, bob)), "restored attribution");
        restored.leave(workshop.id(), bob);
        WorkshopSavedData afterLeave = WorkshopSavedData.load(restored.write(new CompoundTag()));
        check(afterLeave.effectiveOwners(dimension, 0, 65, 0, Set.of(alice)).equals(Set.of(alice)), "revocation survives save");
        afterLeave.leave(workshop.id(), alice);
        check(WorkshopSavedData.load(afterLeave.write(new CompoundTag())).find(workshop.id()).isEmpty(), "teardown survives save");

        CompoundTag invalidVersion = tag.copy();
        invalidVersion.putInt("FormatVersion", 999);
        reject(invalidVersion);
        CompoundTag duplicate = tag.copy();
        ListTag entries = duplicate.getList("Workshops", Tag.TAG_COMPOUND);
        entries.add(entries.getCompound(0).copy());
        reject(duplicate);
        CompoundTag overlap = tag.copy();
        ListTag overlaps = overlap.getList("Workshops", Tag.TAG_COMPOUND);
        CompoundTag conflicting = overlaps.getCompound(0).copy();
        conflicting.putString("Id", UUID.randomUUID().toString());
        overlaps.add(conflicting);
        reject(overlap);

        System.out.println("PASS: workshop NBT roundtrip, restored indexes, persistent revocation/teardown and malformed save rejection.");
    }

    private static void reject(CompoundTag invalid)
    {
        try
        {
            WorkshopSavedData.load(invalid);
        }
        catch (IllegalStateException expected)
        {
            return;
        }

        throw new AssertionError("Invalid workshop save accepted");
    }
}
