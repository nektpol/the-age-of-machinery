package com.TheAgeOfMachinery.create;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Collects independent fan results within one synchronous destination operation. */
public final class FanCompletionScope<T, K>
{
    private final ThreadLocal<Frame<T, K>> active = new ThreadLocal<>();

    public <R> R observe(boolean eligible, Supplier<R> operation, Consumer<Map<K, Integer>> completed)
    {
        Frame<T, K> previous = active.get();
        Frame<T, K> frame = new Frame<>(eligible);
        active.set(frame);

        try
        {
            R result = operation.get();

            for (Candidate<K> candidate : frame.order)
            {
                if (!candidate.invalid && candidate.outputs != null && !candidate.outputs.isEmpty()) completed.accept(Map.copyOf(candidate.outputs));
            }

            return result;
        }
        finally
        {
            if (previous == null) active.remove();
            else active.set(previous);
        }
    }

    public void expect(T token)
    {
        Frame<T, K> frame = active.get();

        if (frame == null || !frame.eligible || token == null) return;

        Candidate<K> existing = frame.candidates.get(token);

        if (existing != null)
        {
            existing.invalid = true;
            return;
        }

        Candidate<K> candidate = new Candidate<>();
        frame.candidates.put(token, candidate);
        frame.order.add(candidate);
    }

    public boolean expects(T token)
    {
        return candidate(token) != null;
    }

    public void accept(T token, Map<K, Integer> outputs)
    {
        Candidate<K> candidate = candidate(token);

        if (candidate == null) return;
        if (candidate.outputs != null) candidate.invalid = true;
        else candidate.outputs = new LinkedHashMap<>(outputs);
    }

    public void add(T token, Map<K, Integer> outputs)
    {
        Candidate<K> candidate = candidate(token);

        if (candidate == null || candidate.outputs == null) return;

        outputs.forEach((key, count) -> candidate.outputs.merge(key, count, Math::addExact));
    }

    public void exclude(T token, K key, int amount)
    {
        Candidate<K> candidate = candidate(token);

        if (candidate == null || candidate.outputs == null || amount <= 0) return;

        candidate.outputs.computeIfPresent(key, (item, count) -> count <= amount ? null : count - amount);
    }

    public void discard(T token)
    {
        Candidate<K> candidate = candidate(token);

        if (candidate != null) candidate.invalid = true;
    }

    private Candidate<K> candidate(T token)
    {
        Frame<T, K> frame = active.get();
        Candidate<K> candidate = frame == null ? null : frame.candidates.get(token);
        return candidate == null || candidate.invalid ? null : candidate;
    }

    private static final class Frame<T, K>
    {
        private final boolean eligible;
        private final IdentityHashMap<T, Candidate<K>> candidates = new IdentityHashMap<>();
        private final ArrayList<Candidate<K>> order = new ArrayList<>();

        private Frame(boolean eligible)
        {
            this.eligible = eligible;
        }
    }

    private static final class Candidate<K>
    {
        private Map<K, Integer> outputs;
        private boolean invalid;
    }
}
