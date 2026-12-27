package com.TheAgeOfMachinery.create.workshop;

import java.util.Set;
import java.util.UUID;

final class WorkshopDirectoryRegression
{
    private static final String WORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";

    public static void main(String[] args)
    {
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID(), outsider = UUID.randomUUID();
        WorkshopDirectory directory = new WorkshopDirectory();
        WorkshopBounds bounds = WorkshopBounds.between(WORLD, 16, 75, 16, -17, 64, -17);
        Workshop workshop = directory.create(alice, bounds);
        UUID id = workshop.id();

        check(directory.at(WORLD, -17, 64, -17).orElseThrow().id().equals(id), "negative chunk corner");
        check(directory.at(WORLD, 16, 75, 16).orElseThrow().id().equals(id), "inclusive maximum");
        check(directory.at(WORLD, 17, 75, 16).isEmpty(), "outside area");
        check(directory.at(NETHER, 0, 70, 0).isEmpty(), "dimension isolation");
        reject(() -> directory.create(outsider, WorkshopBounds.between(WORLD, -20, 70, 0, 20, 70, 0)));
        reject(() -> directory.create(outsider, WorkshopBounds.between(WORLD, 16, 75, 16, 20, 80, 20)));
        reject(() -> WorkshopBounds.between(WORLD, 0, 0, 0, 64, 0, 0));
        reject(() -> directory.restore(workshop));
        directory.create(outsider, WorkshopBounds.between(NETHER, -17, 64, -17, 16, 75, 16));
        directory.create(outsider, WorkshopBounds.between(WORLD, -17, 76, -17, 16, 80, 16));

        check(directory.join(id, bob) == WorkshopDirectory.Result.REGISTRATION_CLOSED, "closed by default");
        check(directory.setRegistration(id, bob, true) == WorkshopDirectory.Result.NOT_MEMBER, "outsider cannot open");
        check(directory.setRegistration(id, alice, true) == WorkshopDirectory.Result.OPENED, "creator opens");
        check(directory.join(id, bob) == WorkshopDirectory.Result.JOINED, "voluntary enrollment");
        check(directory.join(id, bob) == WorkshopDirectory.Result.ALREADY_MEMBER, "repeat enrollment");
        check(directory.setRegistration(id, bob, false) == WorkshopDirectory.Result.CLOSED, "equal member can close");
        check(directory.join(id, outsider) == WorkshopDirectory.Result.REGISTRATION_CLOSED, "admission closed");
        check(directory.effectiveOwners(WORLD, 0, 70, 0, Set.of(alice)).equals(Set.of(alice, bob)), "shared installation credit");
        check(directory.effectiveOwners(WORLD, 0, 70, 0, Set.of(bob)).equals(Set.of(alice, bob)), "equal ownership");
        check(directory.effectiveOwners(WORLD, 0, 70, 0, Set.of(outsider)).equals(Set.of(outsider)), "no appropriation");
        check(directory.effectiveOwners(WORLD, 0, 70, 0, Set.of(alice, outsider)).equals(Set.of(alice, outsider)), "all personal owners must consent");
        check(directory.effectiveOwners(WORLD, 20, 70, 0, Set.of(alice)).equals(Set.of(alice)), "no proximity sharing");
        check(directory.setRegistration(id, alice, false) == WorkshopDirectory.Result.UNCHANGED, "idempotent close");
        check(directory.leave(id, outsider) == WorkshopDirectory.Result.NOT_MEMBER, "outsider cannot leave");
        check(directory.leave(id, bob) == WorkshopDirectory.Result.LEFT, "departure");
        check(directory.memberships(bob).isEmpty(), "membership index cleared");
        check(directory.effectiveOwners(WORLD, 0, 70, 0, Set.of(alice)).equals(Set.of(alice)), "departure revokes shared credit");
        check(directory.effectiveOwners(WORLD, 0, 70, 0, Set.of(bob)).equals(Set.of(bob)), "personal ownership retained");
        check(directory.leave(id, alice) == WorkshopDirectory.Result.REMOVED, "last owner disbands");
        check(directory.at(WORLD, 0, 70, 0).isEmpty(), "spatial index cleared");
        Workshop replacement = directory.create(bob, bounds);
        check(directory.remove(replacement.id()) == WorkshopDirectory.Result.REMOVED && directory.memberships(bob).isEmpty(), "admin teardown and replacement");

        WorkshopDirectory limited = new WorkshopDirectory();
        for (int i = 0; i < WorkshopDirectory.MAX_MEMBERSHIPS; i++)
            limited.create(alice, new WorkshopBounds(WORLD, i, 64, 0, i, 64, 0));
        reject(() -> limited.create(alice, new WorkshopBounds(WORLD, 20, 64, 0, 20, 64, 0)));
        Workshop other = limited.create(bob, new WorkshopBounds(WORLD, 20, 64, 0, 20, 64, 0));
        limited.setRegistration(other.id(), bob, true);
        check(limited.join(other.id(), alice) == WorkshopDirectory.Result.MEMBERSHIP_LIMIT, "membership cap on join");
        for (int i = 1; i < Workshop.MAX_MEMBERS; i++)
            check(limited.join(other.id(), UUID.randomUUID()) == WorkshopDirectory.Result.JOINED, "bounded enrollment");
        check(limited.join(other.id(), outsider) == WorkshopDirectory.Result.FULL, "member cap");

        System.out.println("PASS: workshop bounds, overlap and dimension isolation, equal registration permissions, membership limits, consent-based attribution, departure and teardown.");
    }

    static void check(boolean condition, String reason)
    {
        if (!condition) throw new AssertionError(reason);
    }

    private static void reject(Runnable operation)
    {
        try
        {
            operation.run();
        }
        catch (IllegalArgumentException expected)
        {
            return;
        }

        throw new AssertionError("Invalid workshop operation accepted");
    }
}
