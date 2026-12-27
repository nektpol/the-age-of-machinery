package com.TheAgeOfMachinery.create.workshop;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

final class WorkshopSavedData extends SavedData
{
    private static final String DATA_NAME = "theageofmachinery_workshops";
    private static final int FORMAT_VERSION = 1;
    private static final SavedData.Factory<WorkshopSavedData> FACTORY = new SavedData.Factory<>(WorkshopSavedData::new, (tag, registries) -> load(tag));
    private final WorkshopDirectory directory = new WorkshopDirectory();

    static WorkshopSavedData get(MinecraftServer server)
    {
        Objects.requireNonNull(server);
        if (!server.isSameThread()) throw new IllegalStateException("Workshop access requires the server thread.");
        return Objects.requireNonNull(server.overworld()).getDataStorage().computeIfAbsent(Objects.requireNonNull(FACTORY), DATA_NAME);
    }

    Workshop create(UUID creator, WorkshopBounds bounds)
    {
        Workshop result = directory.create(creator, bounds);
        setDirty();
        return result;
    }

    Optional<Workshop> at(String dimension, int x, int y, int z)
    {
        return directory.at(dimension, x, y, z);
    }

    Optional<Workshop> find(UUID id)
    {
        return directory.find(id);
    }

    List<Workshop> memberships(UUID player)
    {
        return directory.memberships(player);
    }

    Set<UUID> effectiveOwners(String dimension, int x, int y, int z, Set<UUID> personalOwners)
    {
        return directory.effectiveOwners(dimension, x, y, z, personalOwners);
    }

    WorkshopDirectory.Result join(UUID id, UUID player)
    {
        return mark(directory.join(id, player));
    }

    WorkshopDirectory.Result setRegistration(UUID id, UUID player, boolean open)
    {
        return mark(directory.setRegistration(id, player, open));
    }

    WorkshopDirectory.Result leave(UUID id, UUID player)
    {
        return mark(directory.leave(id, player));
    }

    WorkshopDirectory.Result remove(UUID id)
    {
        return mark(directory.remove(id));
    }

    private WorkshopDirectory.Result mark(WorkshopDirectory.Result result)
    {
        if (result.changed()) setDirty();
        return result;
    }

    static WorkshopSavedData load(CompoundTag tag)
    {
        if (!tag.contains("FormatVersion", Tag.TAG_INT) || tag.getInt("FormatVersion") != FORMAT_VERSION) throw new IllegalStateException("Unsupported workshop save format.");
        if (!(tag.get("Workshops") instanceof ListTag entries) || entries.size() > WorkshopDirectory.MAX_WORKSHOPS) throw new IllegalStateException("Invalid workshop list.");

        WorkshopSavedData data = new WorkshopSavedData();

        for (int i = 0; i < entries.size(); i++)
        {
            try
            {
                if (!(entries.get(i) instanceof CompoundTag entry)) throw new IllegalArgumentException("Expected a workshop compound.");
                if (!entry.contains("Id", Tag.TAG_STRING) || !entry.contains("Dimension", Tag.TAG_STRING) || !entry.contains("RegistrationOpen", Tag.TAG_BYTE)) throw new IllegalArgumentException("Missing workshop fields.");
                for (String key : List.of("MinX", "MinY", "MinZ", "MaxX", "MaxY", "MaxZ"))
                {
                    if (!entry.contains(key, Tag.TAG_INT)) throw new IllegalArgumentException("Missing workshop coordinate: " + key);
                }

                String dimension = entry.getString("Dimension");
                if (!Objects.requireNonNull(ResourceLocation.parse(Objects.requireNonNull(dimension))).toString().equals(dimension)) throw new IllegalArgumentException("Invalid workshop dimension.");
                WorkshopBounds bounds = new WorkshopBounds(dimension, entry.getInt("MinX"), entry.getInt("MinY"), entry.getInt("MinZ"), entry.getInt("MaxX"), entry.getInt("MaxY"), entry.getInt("MaxZ"));
                if (!(entry.get("Members") instanceof ListTag memberTags) || memberTags.isEmpty() || memberTags.size() > Workshop.MAX_MEMBERS) throw new IllegalArgumentException("Invalid workshop member list.");
                Set<UUID> members = new HashSet<>();

                for (Tag memberTag : memberTags)
                {
                    if (!(memberTag instanceof StringTag member)) throw new IllegalArgumentException("Invalid workshop member.");
                    if (!members.add(UUID.fromString(member.getAsString()))) throw new IllegalArgumentException("Duplicate workshop member.");
                }

                data.directory.restore(new Workshop(UUID.fromString(entry.getString("Id")), bounds, entry.getBoolean("RegistrationOpen"), members));
            }
            catch (RuntimeException exception)
            {
                throw new IllegalStateException("Invalid workshop entry " + i + " in " + DATA_NAME + ".dat: " + exception.getMessage(), exception);
            }
        }

        return data;
    }

    CompoundTag write(CompoundTag tag)
    {
        tag.putInt("FormatVersion", FORMAT_VERSION);
        ListTag entries = new ListTag();

        for (Workshop workshop : directory.snapshot())
        {
            CompoundTag entry = new CompoundTag();
            WorkshopBounds bounds = workshop.bounds();
            entry.putString("Id", Objects.requireNonNull(workshop.id().toString()));
            entry.putString("Dimension", Objects.requireNonNull(bounds.dimension()));
            entry.putInt("MinX", bounds.minX());
            entry.putInt("MinY", bounds.minY());
            entry.putInt("MinZ", bounds.minZ());
            entry.putInt("MaxX", bounds.maxX());
            entry.putInt("MaxY", bounds.maxY());
            entry.putInt("MaxZ", bounds.maxZ());
            entry.putBoolean("RegistrationOpen", workshop.registrationOpen());
            ListTag members = new ListTag();
            workshop.members().stream().sorted().forEach(member -> members.add(StringTag.valueOf(Objects.requireNonNull(member.toString()))));
            entry.put("Members", members);
            entries.add(entry);
        }

        tag.put("Workshops", entries);
        return tag;
    }

    @Override
    public @Nonnull CompoundTag save(@Nonnull CompoundTag tag, @Nonnull HolderLookup.Provider registries)
    {
        return Objects.requireNonNull(write(tag));
    }
}
