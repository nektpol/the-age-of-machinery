package com.TheAgeOfMachinery.create.workshop;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record Workshop(UUID id, WorkshopBounds bounds, boolean registrationOpen, Set<UUID> members)
{
    public static final int MAX_MEMBERS = 32;

    public Workshop
    {
        Objects.requireNonNull(id);
        Objects.requireNonNull(bounds);
        members = Set.copyOf(members);
        if (members.isEmpty() || members.size() > MAX_MEMBERS) throw new IllegalArgumentException("Workshop must have 1–" + MAX_MEMBERS + " members.");
    }

    public boolean isMember(UUID playerId)
    {
        return members.contains(playerId);
    }
}
