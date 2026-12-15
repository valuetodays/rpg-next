package com.valuetodays.rpgnext.core.character;

/** The five integer attributes used by the first playable version. */
public record Attributes(int hp, int mp, int attack, int defense, int speed) {
    public static final Attributes ZERO = new Attributes(0, 0, 0, 0, 0);

    public Attributes {
        if (hp < 0 || mp < 0 || attack < 0 || defense < 0 || speed < 0) {
            throw new IllegalArgumentException("Negative attribute");
        }
    }

    public Attributes plus(Attributes other) {
        return new Attributes(Math.addExact(hp, other.hp), Math.addExact(mp, other.mp),
            Math.addExact(attack, other.attack), Math.addExact(defense, other.defense),
            Math.addExact(speed, other.speed));
    }
}
