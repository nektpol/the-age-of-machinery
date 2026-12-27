package com.TheAgeOfMachinery.sync;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

public final class CampaignActionLedger
{
    private static final int CAPACITY = 128;
    private static final int MAX_REQUESTS_PER_SECOND = 8;
    private final Map<UUID, Entry> results = new LinkedHashMap<>();
    private long windowStart = Long.MIN_VALUE;
    private int requests;

    private record Entry(CampaignActionPayload request, CampaignActionResult.Status status)
    {
    }

    public CampaignActionResult.Status execute(CampaignActionPayload request, long serverTick, Supplier<CampaignActionResult.Status> operation)
    {
        Objects.requireNonNull(request);
        Objects.requireNonNull(operation);

        if (windowStart == Long.MIN_VALUE || serverTick < windowStart || serverTick - windowStart >= 20)
        {
            windowStart = serverTick;
            requests = 0;
        }

        if (requests >= MAX_REQUESTS_PER_SECOND) return CampaignActionResult.Status.TOO_MANY_REQUESTS;
        requests++;
        Entry existing = results.get(request.requestId());
        if (existing != null) return existing.request().equals(request) ? existing.status() : CampaignActionResult.Status.INVALID_REQUEST;

        results.put(request.requestId(), new Entry(request, CampaignActionResult.Status.IN_PROGRESS));
        trim();
        CampaignActionResult.Status status = CampaignActionResult.Status.REJECTED;

        try
        {
            status = Objects.requireNonNull(operation.get());
            return status;
        }
        finally
        {
            results.put(request.requestId(), new Entry(request, status));
        }
    }

    private void trim()
    {
        if (results.size() <= CAPACITY) return;
        var iterator = results.keySet().iterator();
        iterator.next();
        iterator.remove();
    }
}
