package it.echoeswar.management.deck.enumerated;

/**
 * Stable identifiers for the starter deck templates seeded in the database.
 *
 * <p>The enum deliberately identifies a template only. Its name, factions, and card composition
 * are stored in the normal deck tables and are never duplicated here.</p>
 */
public enum StarterDeckCode {
    VARKHUN,
    AETHYRA,
    NYXARIS
}
