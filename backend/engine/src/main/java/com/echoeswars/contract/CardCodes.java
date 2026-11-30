package com.echoeswars.contract;

import com.echoeswars.model.*;
import java.util.Map;

/** Official wire codes, independent of the internal game enums. */
public final class CardCodes {
    private CardCodes() {}

    private static final Map<String, Echo> ECHOES = Map.of(
            "DOMINION", Echo.DOMINIO, "WISDOM", Echo.SAPIENZA,
            "OBLIVION", Echo.OBLIO, "DECEPTION", Echo.INGANNO);
    private static final Map<String, CardSchool> SCHOOLS = Map.of(
            "WARRIOR", CardSchool.GUERRIERI, "MAGE", CardSchool.MAGHI,
            "ROGUE", CardSchool.FURFANTI);
    private static final Map<String, CardEffect> EFFECTS = Map.ofEntries(
            Map.entry("ASSAULT", CardEffect.ASSALTO),
            Map.entry("FURY", CardEffect.FURIA),
            Map.entry("PIERCING", CardEffect.PERFORANTE),
            Map.entry("BERSERKER", CardEffect.BERSERKER),
            Map.entry("RESISTANCE", CardEffect.RESISTENZA),
            Map.entry("REFLECT", CardEffect.RIFLESSO),
            Map.entry("SACRIFICE", CardEffect.SACRIFICIO),
            Map.entry("GUARDIAN", CardEffect.GUARDIANO),
            Map.entry("HEALING", CardEffect.GUARIGIONE),
            Map.entry("DRAIN", CardEffect.DRENAGGIO),
            Map.entry("SABOTAGE", CardEffect.SABOTAGGIO),
            Map.entry("CURSE", CardEffect.MALEDIZIONE),
            Map.entry("MEMORY", CardEffect.MEMORIA),
            Map.entry("CONDEMNATION", CardEffect.CONDANNA),
            Map.entry("DISCIPLINE", CardEffect.DISCIPLINA),
            Map.entry("DUELIST", CardEffect.DUELLANTE),
            Map.entry("ARCANE_PREPARATION", CardEffect.PREPARAZIONE_ARCANA),
            Map.entry("ANALYSIS", CardEffect.ANALISI),
            Map.entry("AMBUSH", CardEffect.IMBOSCATA),
            Map.entry("OPPORTUNIST", CardEffect.OPPORTUNISTA));

    public static Echo echo(String code) { return decode(ECHOES, code, Echo.class); }
    public static CardSchool school(String code) { return decode(SCHOOLS, code, CardSchool.class); }
    public static CardEffect effect(String code) {
        return code == null ? CardEffect.NONE : decode(EFFECTS, code, CardEffect.class);
    }
    public static String echoCode(String name) { return encode(ECHOES, Echo.valueOf(name)); }
    public static String schoolCode(String name) { return encode(SCHOOLS, CardSchool.valueOf(name)); }
    public static String effectCode(String name) {
        return "NONE".equals(name) ? null : encode(EFFECTS, CardEffect.valueOf(name));
    }
    private static <E extends Enum<E>> E decode(Map<String, E> codes, String code, Class<E> type) {
        E value = codes.get(code);
        // Retain legacy enum names for internal simulation fixtures.
        return value != null ? value : Enum.valueOf(type, code);
    }
    private static <E> String encode(Map<String, E> codes, E value) {
        return codes.entrySet().stream().filter(entry -> entry.getValue().equals(value))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
    }
}
