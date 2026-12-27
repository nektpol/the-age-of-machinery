package com.TheAgeOfMachinery.create;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Walk a uniquely resolved upstream path, failing closed on ambiguity, cycles or excessive length. */
final class FluidPathTrace
{
    private FluidPathTrace()
    {
    }

    record Hop<T>(T previous, boolean sourceReached)
    {
    }

    static <T> List<T> trace(T destination, int limit, Function<T, Hop<T>> upstream)
    {
        List<T> path = new ArrayList<>();
        Set<T> seen = new HashSet<>();
        T current = destination;

        while (current != null && path.size() < limit && seen.add(current))
        {
            path.add(current);
            Hop<T> hop = upstream.apply(current);

            if (hop == null) return List.of();
            if (hop.sourceReached()) return List.copyOf(path);

            current = hop.previous();
        }

        return List.of();
    }
}
