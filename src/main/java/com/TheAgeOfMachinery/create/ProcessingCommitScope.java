package com.TheAgeOfMachinery.create;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Correlates a processing proposal with the exact result accepted by its output destination. */
public final class ProcessingCommitScope<T, K>
{
    private final ThreadLocal<Frame<T, K>> active = new ThreadLocal<>();

    public void observe(boolean eligible, Runnable operation, Consumer<Map<K, Integer>> completed)
    {
        observeResult(eligible, () ->
        {
            operation.run();
            return null;
        }, completed);
    }

    public <R> R observeResult(boolean eligible, Supplier<R> operation, Consumer<Map<K, Integer>> completed)
    {
        Frame<T, K> previous = active.get();
        Frame<T, K> frame = new Frame<>();
        frame.invalid = !eligible;
        active.set(frame);

        try
        {
            R result = operation.get();

            if (!frame.invalid && frame.outputs != null && !frame.outputs.isEmpty()) completed.accept(Map.copyOf(frame.outputs));

            return result;
        }
        finally
        {
            if (previous == null) active.remove();
            else active.set(previous);
        }
    }

    public void expect(T result)
    {
        Frame<T, K> frame = active.get();

        if (frame == null) return;
        if (frame.expected != null) frame.invalid = true;
        else frame.expected = result;
    }

    public boolean expects(T result)
    {
        Frame<T, K> frame = active.get();
        return frame != null && !frame.invalid && frame.expected != null && frame.expected == result;
    }

    public void accept(T result, Map<K, Integer> outputs)
    {
        if (!expects(result)) return;

        Frame<T, K> frame = active.get();

        if (frame.outputs != null) frame.invalid = true;
        else frame.outputs = new LinkedHashMap<>(outputs);
    }

    /** Excludes output overflow not retained by the destination. */
    public void exclude(T result, K item, int amount)
    {
        if (!expects(result) || amount <= 0) return;

        Frame<T, K> frame = active.get();

        if (frame.outputs == null) return;

        frame.outputs.computeIfPresent(item, (key, count) -> count <= amount ? null : count - amount);
    }

    private static final class Frame<T, K>
    {
        private T expected;
        private Map<K, Integer> outputs;
        private boolean invalid;
    }
}
