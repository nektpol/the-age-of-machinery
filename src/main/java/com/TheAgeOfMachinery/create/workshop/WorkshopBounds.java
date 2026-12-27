package com.TheAgeOfMachinery.create.workshop;

import java.util.Objects;

// Inclusive dimension-scoped cuboid, in block coordinates.
public record WorkshopBounds(String dimension, int minX, int minY, int minZ, int maxX, int maxY, int maxZ)
{
    public static final int MAX_SIDE = 64;

    public WorkshopBounds
    {
        if (Objects.requireNonNull(dimension).isBlank()) throw new IllegalArgumentException("Workshop dimension is missing.");
        if (!validSide(minX, maxX) || !validSide(minY, maxY) || !validSide(minZ, maxZ)) throw new IllegalArgumentException("Workshop dimensions must be between 1 and " + MAX_SIDE + " blocks per axis.");
    }

    private static boolean validSide(int min, int max)
    {
        return min <= max && (long) max - min + 1 <= MAX_SIDE;
    }

    public static WorkshopBounds between(String dimension, int x1, int y1, int z1, int x2, int y2, int z2)
    {
        return new WorkshopBounds(dimension, Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2), Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    public boolean contains(String dimension, int x, int y, int z)
    {
        return this.dimension.equals(dimension) && x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean overlaps(WorkshopBounds other)
    {
        Objects.requireNonNull(other);
        return dimension.equals(other.dimension) && minX <= other.maxX && maxX >= other.minX && minY <= other.maxY && maxY >= other.minY && minZ <= other.maxZ && maxZ >= other.minZ;
    }

    public String coordinates()
    {
        return "[" + minX + ", " + minY + ", " + minZ + "] to [" + maxX + ", " + maxY + ", " + maxZ + "]";
    }
}
