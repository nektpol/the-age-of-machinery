package com.TheAgeOfMachinery.json;

import net.minecraft.resources.ResourceLocation;
import com.TheAgeOfMachinery.quest.CampaignDefinition;
import com.TheAgeOfMachinery.sync.CampaignCapacity;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;

/** Runs the actual runtime document parser against one complete campaign folder or ZIP. */
public final class CampaignPackValidation
{
    public static void main(String[] args) throws IOException
    {
        if (args.length != 1) throw new IllegalArgumentException("Specify one datapack folder or ZIP.");
        Path source = Path.of(args[0]).toAbsolutePath().normalize();

        if (Files.isDirectory(source)) validate(source);
        else
        {
            try (var archive = FileSystems.newFileSystem(source))
            {
                validate(archive.getPath("/"));
            }
        }
    }

    static CampaignDocumentLoader.Documents validate(Path root)
    {
        CampaignDocumentLoader.Documents documents = CampaignDocumentLoader.read(file -> readFile(root, file));
        CampaignCapacity.requireFits(new CampaignDefinition(documents.manifest().quests().stream().map(documents.definitions()::get).toList()));
        System.out.println("PASS: runtime document parser and Journal capacity validated " + documents.manifest().quests().size() + " ordered quests. Registry, active tags and recipes require Minecraft.");
        return documents;
    }

    private static String readFile(Path root, ResourceLocation file)
    {
        Path path = root.resolve("data/" + file.getNamespace() + "/" + file.getPath()).normalize();

        if (!path.startsWith(root.normalize())) throw new IllegalArgumentException("Resource path escapes campaign folder: " + file);

        try
        {
            return Files.readString(path);
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException("Missing or unreadable " + path, exception);
        }
    }
}
