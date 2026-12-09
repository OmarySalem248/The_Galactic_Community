package game.engine.economy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** The latest transactions of a wallet or the treasury, newest first, for the UI. Not thread-safe: owners lock. */
final class Ledger {

    private static final int CAP = 30;
    private final ArrayDeque<String> lines = new ArrayDeque<>();

    void add(String line) {
        lines.addLast(line);
        if (lines.size() > CAP) lines.removeFirst();
    }

    List<String> newestFirst() {
        List<String> out = new ArrayList<>(lines.size());
        for (Iterator<String> it = lines.descendingIterator(); it.hasNext(); ) out.add(it.next());
        return out;
    }
}
