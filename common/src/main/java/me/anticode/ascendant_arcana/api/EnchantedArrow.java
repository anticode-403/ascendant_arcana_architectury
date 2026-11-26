package me.anticode.ascendant_arcana.api;

public interface EnchantedArrow {
    void ascendant_arcana$setRejuvenatingShotLevel(int rejuvenatingShotLevel);

    void ascendant_arcana$setRicochetLevel(int ricochetLevel);

    void ascendant_arcana$setGuidingLevel(int guidingLevel);

    void ascendant_arcana$setPreparedLevel(int preparedLevel);

    boolean ascendant_arcana$didHitEntity();

    int ascendant_arcana$ricochetLevel();

    int ascendant_arcana$ricochetBounces();
}
