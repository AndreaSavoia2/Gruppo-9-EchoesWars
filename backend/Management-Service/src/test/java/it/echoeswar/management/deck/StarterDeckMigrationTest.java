package it.echoeswar.management.deck;

import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the Flyway starter-deck migrations from accidental composition regressions without
 * copying the deck lists into production Java code.
 */
class StarterDeckMigrationTest {

    private static final Path INITIAL_SEED_MIGRATION = Path.of(
            "src/main/resources/db/migration/V20__add_starter_decks.sql"
    );

    private static final Path VARKHUN_CORRECTION_MIGRATION = Path.of(
            "src/main/resources/db/migration/V22__correct_varkhun_starter_composition.sql"
    );

    private static final Pattern CARD_ROW = Pattern.compile(
            "\\('(?<deck>VARKHUN|AETHYRA|NYXARIS)', '(?<card>(?:OBL|SAP|ING|DOM)\\d{2})', (?<quantity>\\d+)\\)"
    );

    private static final Pattern VARKHUN_CARD_ROW = Pattern.compile(
            "\\('(?<card>(?:OBL|SAP|ING|DOM)\\d{2})', (?<quantity>\\d+)\\)"
    );

    @Test
    void migrationsProduceTheThreeExactThirtyCardStarterCompositions() throws IOException {
        String initialSeed = Files.readString(INITIAL_SEED_MIGRATION);
        String varkhunCorrection = Files.readString(VARKHUN_CORRECTION_MIGRATION);
        Map<StarterDeckCode, Map<String, Integer>> initial = parseCompositions(initialSeed);
        Map<StarterDeckCode, Map<String, Integer>> actual = new EnumMap<>(StarterDeckCode.class);
        actual.put(StarterDeckCode.VARKHUN, parseVarkhunCorrection(varkhunCorrection));
        actual.put(StarterDeckCode.AETHYRA, initial.get(StarterDeckCode.AETHYRA));
        actual.put(StarterDeckCode.NYXARIS, initial.get(StarterDeckCode.NYXARIS));

        assertEquals(expectedVarkhun(), actual.get(StarterDeckCode.VARKHUN));
        assertEquals(expectedAethyra(), actual.get(StarterDeckCode.AETHYRA));
        assertEquals(expectedNyxaris(), actual.get(StarterDeckCode.NYXARIS));
        actual.forEach((code, composition) -> assertEquals(
                30,
                composition.values().stream().mapToInt(Integer::intValue).sum(),
                code + " must contain exactly 30 cards"
        ));

        assertTrue(initialSeed.contains("ux_decks_one_starter_per_user"));
        assertTrue(initialSeed.contains("WHERE deck_type = 'STARTER' AND user_id IS NOT NULL"));
        assertTrue(varkhunCorrection.contains("deck.starter_code = 'VARKHUN'"));
    }

    private Map<StarterDeckCode, Map<String, Integer>> parseCompositions(String migration) {
        Map<StarterDeckCode, Map<String, Integer>> compositions = new EnumMap<>(StarterDeckCode.class);
        Matcher matcher = CARD_ROW.matcher(migration);
        while (matcher.find()) {
            StarterDeckCode code = StarterDeckCode.valueOf(matcher.group("deck"));
            compositions.computeIfAbsent(code, ignored -> new LinkedHashMap<>())
                    .put(matcher.group("card"), Integer.parseInt(matcher.group("quantity")));
        }
        return compositions;
    }

    private Map<String, Integer> parseVarkhunCorrection(String migration) {
        Map<String, Integer> composition = new LinkedHashMap<>();
        Matcher matcher = VARKHUN_CARD_ROW.matcher(migration);
        while (matcher.find()) {
            composition.put(matcher.group("card"), Integer.parseInt(matcher.group("quantity")));
        }
        return composition;
    }

    private Map<String, Integer> expectedVarkhun() {
        return Map.ofEntries(
                Map.entry("OBL10", 1), Map.entry("DOM05", 2), Map.entry("DOM10", 3),
                Map.entry("OBL06", 1), Map.entry("OBL07", 3), Map.entry("DOM01", 1),
                Map.entry("DOM02", 3), Map.entry("DOM04", 1), Map.entry("DOM09", 2),
                Map.entry("DOM11", 3), Map.entry("OBL02", 3), Map.entry("OBL03", 2),
                Map.entry("OBL05", 2), Map.entry("OBL09", 3)
        );
    }

    private Map<String, Integer> expectedAethyra() {
        return Map.ofEntries(
                Map.entry("OBL10", 1), Map.entry("SAP02", 3), Map.entry("SAP10", 3),
                Map.entry("OBL07", 3), Map.entry("SAP01", 2), Map.entry("SAP04", 3),
                Map.entry("SAP06", 1), Map.entry("SAP12", 3), Map.entry("OBL01", 3),
                Map.entry("OBL02", 2), Map.entry("OBL03", 2), Map.entry("OBL04", 2),
                Map.entry("OBL05", 2)
        );
    }

    private Map<String, Integer> expectedNyxaris() {
        return Map.ofEntries(
                Map.entry("OBL10", 1), Map.entry("ING04", 1), Map.entry("ING06", 2),
                Map.entry("ING08", 2), Map.entry("ING10", 1), Map.entry("OBL06", 1),
                Map.entry("OBL07", 1), Map.entry("OBL08", 1), Map.entry("ING01", 2),
                Map.entry("ING02", 3), Map.entry("ING03", 3), Map.entry("ING05", 1),
                Map.entry("OBL01", 2), Map.entry("OBL03", 2), Map.entry("OBL04", 2),
                Map.entry("OBL05", 3), Map.entry("OBL09", 2)
        );
    }
}
