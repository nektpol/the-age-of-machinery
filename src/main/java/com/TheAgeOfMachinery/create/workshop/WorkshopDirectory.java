package com.TheAgeOfMachinery.create.workshop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// One server-owned directory. All mutations occur on the server thread in WorkshopSavedData.
final class WorkshopDirectory
{
    static final int MAX_WORKSHOPS = 4096;
    static final int MAX_MEMBERSHIPS = 8;

    enum Result
    {
        JOINED(true), ALREADY_MEMBER(false), REGISTRATION_CLOSED(false), FULL(false), MEMBERSHIP_LIMIT(false),
        OPENED(true), CLOSED(true), UNCHANGED(false), NOT_MEMBER(false), NOT_FOUND(false), LEFT(true), REMOVED(true);

        private final boolean changed;

        Result(boolean changed)
        {
            this.changed = changed;
        }

        boolean changed()
        {
            return changed;
        }
    }

    private record Chunk(String dimension, int x, int z)
    {
    }

    private final Map<UUID, Workshop> workshops = new HashMap<>();
    private final Map<Chunk, Set<UUID>> byChunk = new HashMap<>();
    private final Map<UUID, Set<UUID>> memberships = new HashMap<>();

    Workshop create(UUID creator, WorkshopBounds bounds)
    {
        Workshop workshop = new Workshop(UUID.randomUUID(), bounds, false, Set.of(creator));
        restore(workshop);
        return workshop;
    }

    // Same validation and indexes used on both creation and loading persisted data.
    void restore(Workshop workshop)
    {
        Objects.requireNonNull(workshop);
        if (workshops.size() >= MAX_WORKSHOPS) throw new IllegalArgumentException("The workshop limit has been reached.");
        if (workshops.containsKey(workshop.id())) throw new IllegalArgumentException("Duplicate workshop ID.");
        if (overlaps(workshop.bounds())) throw new IllegalArgumentException("Workshop areas cannot overlap.");

        for (UUID member : workshop.members())
        {
            if (membershipCount(member) >= MAX_MEMBERSHIPS) throw new IllegalArgumentException("A player has reached the workshop membership limit.");
        }

        workshops.put(workshop.id(), workshop);

        for (Chunk chunk : chunks(workshop.bounds()))
        {
            byChunk.computeIfAbsent(chunk, ignored -> new HashSet<>()).add(workshop.id());
        }

        for (UUID member : workshop.members())
        {
            memberships.computeIfAbsent(member, ignored -> new HashSet<>()).add(workshop.id());
        }
    }

    Optional<Workshop> find(UUID id)
    {
        return Optional.ofNullable(workshops.get(id));
    }

    Optional<Workshop> at(String dimension, int x, int y, int z)
    {
        for (UUID id : byChunk.getOrDefault(new Chunk(dimension, x >> 4, z >> 4), Set.of()))
        {
            Workshop workshop = workshops.get(id);
            if (workshop.bounds().contains(dimension, x, y, z)) return Optional.of(workshop);
        }

        return Optional.empty();
    }

    private boolean overlaps(WorkshopBounds bounds)
    {
        Set<UUID> candidates = new HashSet<>();

        for (Chunk chunk : chunks(bounds))
        {
            candidates.addAll(byChunk.getOrDefault(chunk, Set.of()));
        }

        return candidates.stream().anyMatch(id -> workshops.get(id).bounds().overlaps(bounds));
    }

    private static List<Chunk> chunks(WorkshopBounds bounds)
    {
        List<Chunk> result = new ArrayList<>();

        for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++)
        {
            for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++)
            {
                result.add(new Chunk(bounds.dimension(), x, z));
            }
        }

        return result;
    }

    private int membershipCount(UUID member)
    {
        return memberships.getOrDefault(member, Set.of()).size();
    }

    Result join(UUID id, UUID player)
    {
        Workshop existing = workshops.get(id);
        if (existing == null) return Result.NOT_FOUND;
        if (existing.isMember(player)) return Result.ALREADY_MEMBER;
        if (!existing.registrationOpen()) return Result.REGISTRATION_CLOSED;
        if (existing.members().size() >= Workshop.MAX_MEMBERS) return Result.FULL;
        if (membershipCount(player) >= MAX_MEMBERSHIPS) return Result.MEMBERSHIP_LIMIT;

        Set<UUID> members = new HashSet<>(existing.members());
        members.add(Objects.requireNonNull(player));
        workshops.put(id, new Workshop(id, existing.bounds(), true, members));
        memberships.computeIfAbsent(player, ignored -> new HashSet<>()).add(id);
        return Result.JOINED;
    }

    Result setRegistration(UUID id, UUID player, boolean open)
    {
        Workshop existing = workshops.get(id);
        if (existing == null) return Result.NOT_FOUND;
        if (!existing.isMember(player)) return Result.NOT_MEMBER;
        if (existing.registrationOpen() == open) return Result.UNCHANGED;

        workshops.put(id, new Workshop(id, existing.bounds(), open, existing.members()));
        return open ? Result.OPENED : Result.CLOSED;
    }

    Result leave(UUID id, UUID player)
    {
        Workshop existing = workshops.get(id);
        if (existing == null) return Result.NOT_FOUND;
        if (!existing.isMember(player)) return Result.NOT_MEMBER;

        if (existing.members().size() == 1) return remove(id);
        Set<UUID> members = new HashSet<>(existing.members());
        members.remove(player);
        workshops.put(id, new Workshop(id, existing.bounds(), existing.registrationOpen(), members));
        forgetMembership(player, id);
        return Result.LEFT;
    }

    // Used by last-member departure or an explicitly permission-gated administrator action.
    Result remove(UUID id)
    {
        Workshop existing = workshops.remove(id);
        if (existing == null) return Result.NOT_FOUND;

        for (UUID member : existing.members())
        {
            forgetMembership(member, id);
        }

        for (Chunk chunk : chunks(existing.bounds()))
        {
            Set<UUID> ids = byChunk.get(chunk);
            ids.remove(id);
            if (ids.isEmpty()) byChunk.remove(chunk);
        }

        return Result.REMOVED;
    }

    private void forgetMembership(UUID player, UUID id)
    {
        Set<UUID> ids = memberships.get(player);
        ids.remove(id);
        if (ids.isEmpty()) memberships.remove(player);
    }

    List<Workshop> memberships(UUID player)
    {
        return memberships.getOrDefault(player, Set.of()).stream().map(workshops::get).sorted(java.util.Comparator.comparing(Workshop::id)).toList();
    }

    List<Workshop> snapshot()
    {
        return workshops.values().stream().sorted(java.util.Comparator.comparing(Workshop::id)).toList();
    }

    // No area can appropriate a machine. Personal registered owners must all consent by membership.
    Set<UUID> effectiveOwners(String dimension, int x, int y, int z, Set<UUID> personalOwners)
    {
        Set<UUID> owners = Set.copyOf(personalOwners);
        if (owners.isEmpty()) throw new IllegalArgumentException("A registered machine needs a personal owner.");
        var workshop = at(dimension, x, y, z).orElse(null);
        return workshop != null && workshop.members().containsAll(owners) ? workshop.members() : owners;
    }
}
