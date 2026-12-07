package game;

import game.engine.Game;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

/** Runs the default game headless for several in-game days and fails on any exception. */
class SoakTest {

    private static final int DAYS = 7;

    @Test
    void gameRunsForAWeekWithoutExceptions() {
        // shortcut: GameClock reports a failed conflict group with printStackTrace, so stderr is scanned; replace once GameClock exposes failures
        PrintStream realErr = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        System.setErr(new PrintStream(err, true));
        try {
            Game game = new Game();
            for (int i = 0; i < DAYS * 1440; i++) game.getClock().tickOnce();
            assertTrue(game.getClock().getDay() >= DAYS);
        } finally {
            System.setErr(realErr);
        }
        assertFalse(err.toString().contains("Exception"), err::toString);
    }
}
