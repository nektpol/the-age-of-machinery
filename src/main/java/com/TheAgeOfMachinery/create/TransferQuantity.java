package com.TheAgeOfMachinery.create;

/** Counts accepted units only when the committed remainder is consistent with the offered stack. */
final class TransferQuantity
{
    private TransferQuantity()
    {
    }

    static int accepted(int offered, int remainder, boolean sameStack)
    {
        if (offered <= 0 || remainder < 0 || remainder > offered) return 0;
        if (remainder != 0 && !sameStack) return 0;

        return offered - remainder;
    }
}
