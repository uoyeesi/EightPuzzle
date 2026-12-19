package io.github.uoyeesi.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MainTest {

    private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

    private int run(String... args) {
        outBytes.reset();
        errBytes.reset();
        return Main.run(args, new PrintStream(outBytes, true, StandardCharsets.UTF_8), new PrintStream(errBytes, true, StandardCharsets.UTF_8));
    }

    // What was printed, with every line ending as \n. The program uses the computer's own
    // line ending, which is \r\n on Windows; these tests check the words, not the endings.
    private String out() {
        return outBytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private String err() {
        return errBytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    void every_line_ends_the_same_way() {
        run("puzzles/3x3-04.txt");
        String raw = outBytes.toString(StandardCharsets.UTF_8);

        String withoutTheComputersEnding = raw.replace(System.lineSeparator(), "");
        assertEquals(-1, withoutTheComputersEnding.indexOf('\n'), "a line ended differently from the rest");
        assertEquals(-1, withoutTheComputersEnding.indexOf('\r'), "a line ended differently from the rest");
    }

    @Test
    void it_solves_a_puzzle_file_and_lists_the_slides() {
        assertEquals(0, run("puzzles/3x3-04.txt"));

        assertTrue(out().startsWith("Start: Manhattan distance 4, Hamming distance 4, 4 inversions"), out());
        assertTrue(out().contains(" . 2 3\n 1 4 5\n 7 8 6\n"), out());
        assertTrue(out().contains("Solved in 4 moves with Manhattan distance"), out());
        assertTrue(out().contains("   1. Slide 1 up\n"), out());
        assertTrue(out().contains("   4. Slide 6 up\n"), out());
        assertEquals("", err());
    }

    @Test
    void a_shuffle_with_a_seed_is_the_same_every_time() {
        run("--shuffle", "25", "--seed", "9");
        String first = out().replaceAll("in [0-9.]+ s", "");

        run("--seed", "9", "--shuffle", "25");

        assertEquals(first, out().replaceAll("in [0-9.]+ s", ""));
        assertTrue(first.startsWith("25 random slides from the goal, seed 9"), first);
    }

    @Test
    void compare_shows_all_three_estimates_finding_the_same_number_of_moves() {
        assertEquals(0, run("puzzles/3x3-14.txt", "--compare"));

        assertTrue(out().contains("Estimate              Moves"), out());
        for (Heuristic h : Heuristic.values()) {
            assertTrue(out().matches("(?s).*\\n" + h.label() + " +14 .*"), h.label() + " row missing or wrong:\n" + out());
        }
    }

    @Test
    void a_board_that_cannot_be_solved_says_so() {
        assertEquals(1, run("puzzles/3x3-unsolvable.txt"));

        assertTrue(out().contains("This board cannot be solved"), out());
    }

    @Test
    void the_limit_is_reported_rather_than_running_forever() {
        assertEquals(1, run("puzzles/3x3-31.txt", "--heuristic", "none", "--limit", "500"));
        assertTrue(out().contains("Gave up with no estimate after examining 500 boards."), out());

        // Manhattan distance needs about 6,800 boards for this one, and the other two far more.
        assertEquals(0, run("puzzles/3x3-31.txt", "--compare", "--limit", "50000"));
        assertTrue(out().matches("(?s).*\\nManhattan distance +31 .*"), out());
        assertTrue(out().matches("(?s).*\\nHamming distance +- +50,000 +gave up.*"), out());
        assertTrue(out().matches("(?s).*\\nno estimate +- +50,000 +gave up.*"), out());
    }

    @Test
    void mistakes_are_explained() {
        assertEquals(2, run());
        assertTrue(err().startsWith("Give either a puzzle file or --shuffle, not both or neither."), err());

        assertEquals(2, run("no-such-file.txt"));
        assertTrue(err().startsWith("There is no file at no-such-file.txt."), err());

        assertEquals(2, run("--shuffle", "10", "--heuristic", "guess"));
        assertTrue(err().startsWith("--heuristic must be manhattan, hamming or none, not guess."), err());

        assertEquals(2, run("--shuffle", "ten"));
        assertTrue(err().startsWith("That is not a whole number: \"ten\""), err());

        assertEquals(2, run("--shuffle", "5", "--size", "1"));
        assertTrue(err().startsWith("A board must be from 2 by 2"), err());

        assertEquals(2, run("--shuffle"));
        assertTrue(err().startsWith("--shuffle needs a value after it."), err());
        assertTrue(err().contains("Usage:"), err());
    }
}
