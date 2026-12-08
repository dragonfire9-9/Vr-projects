package com.nightmarestorm.story;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Index of every collectible piece of lore. Text lives in the language file:
 * <ul>
 *   <li>documents — {@code document.nightmarestorm.<id>.title}, {@code .page.<n>} (n from 0)</li>
 *   <li>tapes — {@code tape.nightmarestorm.<id>.title}, {@code .line.<n>}; speakers and timing below</li>
 *   <li>memories — {@code memory.nightmarestorm.<id>.title}; each plays the cinematic of the same id</li>
 * </ul>
 */
public final class Lorebook {
    /** Document id → page count. */
    public static final Map<String, Integer> PAGES = new LinkedHashMap<>();
    static {
        PAGES.put("mara_note", 1);
        PAGES.put("guest_list", 1);
        PAGES.put("library_ledger", 2);
        PAGES.put("ashgrave_history", 3);
        PAGES.put("edmund_journal_1", 3);
        PAGES.put("eleanor_letter", 2);
        PAGES.put("edmund_journal_2", 3);
        PAGES.put("eleanor_letter_2", 2);
        PAGES.put("guest_list_2", 1);
        PAGES.put("rift_notes", 2);
        PAGES.put("village_registry", 2);
        PAGES.put("aurel_decree", 2);
        PAGES.put("cathedral_confession", 2);
        PAGES.put("iris_sketchbook", 3);
        PAGES.put("observatory_log", 3);
        PAGES.put("mara_last_note", 1);
    }
    public static final List<String> DOCUMENTS = List.copyOf(PAGES.keySet());

    public static int pages(String id) { return PAGES.getOrDefault(id, 1); }

    /** One line of a tape: who speaks, when (ticks from the start) and for how long. */
    public record TapeLine(String speaker, int at, int duration) {}

    public static final Map<String, List<TapeLine>> TAPES = new LinkedHashMap<>();
    static {
        TAPES.put("theo_tape_1", List.of(
                new TapeLine("theo", 20, 90), new TapeLine("theo", 115, 90), new TapeLine("theo", 210, 100),
                new TapeLine("entity", 320, 60), new TapeLine("theo", 390, 110)));
        TAPES.put("theo_tape_2", List.of(
                new TapeLine("theo", 20, 100), new TapeLine("iris", 125, 80), new TapeLine("theo", 210, 100),
                new TapeLine("theo", 315, 100)));
        TAPES.put("theo_tape_3", List.of(
                new TapeLine("theo", 20, 100), new TapeLine("theo", 125, 100), new TapeLine("entity", 230, 60),
                new TapeLine("theo", 295, 120)));
    }

    public static int tapeLength(String id) {
        List<TapeLine> lines = TAPES.get(id);
        if (lines == null || lines.isEmpty()) return 0;
        TapeLine last = lines.get(lines.size() - 1);
        return last.at() + last.duration() + 20;
    }

    public static final List<String> MEMORIES = List.of("memory_first_guests", "memory_iris_dream");

    private Lorebook() {}
}
