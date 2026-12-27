package com.TheAgeOfMachinery.json;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Compares packaged fixture content without treating Git checkout line endings as content changes. */
final class ReleasePackParity
{
    private ReleasePackParity() {}

    static boolean matches(Path source, Path packaged, String name) throws IOException
    {
        if (!Files.isRegularFile(packaged)) return false;

        if (name.endsWith(".json") || name.endsWith(".mcmeta"))
        {
            return normalizeLineEndings(Files.readString(source)).equals(normalizeLineEndings(Files.readString(packaged)));
        }

        return Files.mismatch(source, packaged) == -1;
    }

    private static String normalizeLineEndings(String text)
    {
        return text.replace("\r\n", "\n");
    }
}
