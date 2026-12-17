package com.valuetodays.rpgnext.core.character;

import java.math.BigInteger;

/** One rounding boundary for additive percentage and fixed attribute modifiers. */
public final class AttributeMath {
    private AttributeMath() {}

    private static BigInteger calculate(int base, int fixed, long percent) {
        return BigInteger.valueOf(base)
            .multiply(BigInteger.valueOf(percent).add(BigInteger.valueOf(100)))
            .divide(BigInteger.valueOf(100))
            .add(BigInteger.valueOf(fixed));
    }

    /** Persistent definitions reject unrepresentable values rather than silently losing bonuses. */
    public static Attributes persistent(Attributes base, Attributes fixed, Attributes percent) {
        return new Attributes(calculate(base.hp(), fixed.hp(), percent.hp()).intValueExact(),
            calculate(base.mp(), fixed.mp(), percent.mp()).intValueExact(),
            calculate(base.attack(), fixed.attack(), percent.attack()).intValueExact(),
            calculate(base.defense(), fixed.defense(), percent.defense()).intValueExact(),
            calculate(base.speed(), fixed.speed(), percent.speed()).intValueExact());
    }

    /** Temporary battle changes can weaken below zero or exceed int; saturate explicitly. */
    public static int battle(int base, int fixed, long percent) {
        return calculate(base, fixed, percent).max(BigInteger.ZERO)
            .min(BigInteger.valueOf(Integer.MAX_VALUE)).intValueExact();
    }
}
