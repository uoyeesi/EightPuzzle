package io.github.uoyeesi.puzzle;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * Solves a puzzle from the command line.
 *
 * <pre>
 *   java -jar target/eight-puzzle.jar puzzles/3x3-20.txt
 *   java -jar target/eight-puzzle.jar --shuffle 40 --size 4 --seed 7 --compare
 * </pre>
 */
public final class Main {

    static final String USAGE = """
        Usage: java -jar eight-puzzle.jar FILE [options]
               java -jar eight-puzzle.jar --shuffle MOVES [--size N] [--seed S] [options]

          FILE            a puzzle: its size, then its tiles row by row, with 0 for the gap
          --shuffle M     start from the goal and make M random slides
          --size N        rows and columns of a shuffled board (default 3)
          --seed S        where the random slides start (default: a new one each run)
          --heuristic H   manhattan (default), hamming or none
          --compare       solve with all three estimates, and compare the work each does
          --limit L       give up after examining L boards (default 2000000)
        """;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /** Does the work of {@link #main}. Returns 0 when solved, 1 when it cannot be, 2 for a mistake in the arguments. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        String file = null;
        Integer shuffle = null;
        int size = 3;
        long seed = System.nanoTime();
        long limit = 2_000_000;
        Heuristic heuristic = Heuristic.MANHATTAN;
        boolean compare = false;
        Board start;

        try {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                switch (arg) {
                    case "--help", "-h" -> {
                        out.print(USAGE);
                        return 0;
                    }
                    case "--compare" -> compare = true;
                    case "--shuffle" -> shuffle = whole(value(args, ++i, arg), arg);
                    case "--size" -> size = whole(value(args, ++i, arg), arg);
                    case "--seed" -> seed = Long.parseLong(value(args, ++i, arg));
                    case "--limit" -> limit = whole(value(args, ++i, arg), arg);
                    case "--heuristic" -> heuristic = heuristic(value(args, ++i, arg));
                    default -> {
                        if (arg.startsWith("--") || file != null) {
                            throw new IllegalArgumentException("Unexpected argument: " + arg);
                        }
                        file = arg;
                    }
                }
            }
            if ((file == null) == (shuffle == null)) {
                throw new IllegalArgumentException("Give either a puzzle file or --shuffle, not both or neither.");
            }
            if (limit < 1) {
                throw new IllegalArgumentException("--limit must be at least 1.");
            }
            start = file != null ? Board.parse(read(file)) : shuffled(size, shuffle, seed);
        } catch (NumberFormatException e) {
            err.println("That is not a whole number: " + e.getMessage().replaceFirst("^For input string: ", ""));
            err.print(USAGE);
            return 2;
        } catch (IllegalArgumentException e) {
            err.println(e.getMessage());
            err.print(USAGE);
            return 2;
        }

        if (shuffle != null) {
            out.printf(Locale.ROOT, "%d random slides from the goal, seed %d%n%n", shuffle, seed);
        }
        out.printf(Locale.ROOT, "Start: Manhattan distance %d, Hamming distance %d, %d inversions%n%n", start.manhattan(), start.hamming(), start.inversions());
        // The board's own text ends its rows with \n. Print it with this computer's
        // line ending instead, like every other line, so Windows output is not mixed.
        out.print(start.toString().replace("\n", System.lineSeparator()));
        out.println();

        if (!start.isSolvable()) {
            out.println("This board cannot be solved: its inversions have the wrong parity, so no sequence of slides reaches the goal.");
            return 1;
        }

        List<Heuristic> estimates = compare ? List.of(Heuristic.values()) : List.of(heuristic);
        Solution shown = null;
        if (compare) {
            out.printf(Locale.ROOT, "%-20s %6s %12s %12s %9s%n", "Estimate", "Moves", "Examined", "Queued", "Time");
        }
        for (Heuristic estimate : estimates) {
            long started = System.nanoTime();
            try {
                Optional<Solution> found = Solver.solve(start, estimate, limit);
                Solution solution = found.orElseThrow();
                double seconds = (System.nanoTime() - started) / 1e9;
                if (compare) {
                    out.printf(Locale.ROOT, "%-20s %6d %,12d %,12d %7.2f s%n", estimate.label(), solution.moves(), solution.examined(), solution.queued(), seconds);
                } else {
                    out.printf(Locale.ROOT, "Solved in %d %s with %s, after examining %,d boards (%,d queued), in %.2f s.%n",
                        solution.moves(), solution.moves() == 1 ? "move" : "moves", estimate.label(), solution.examined(), solution.queued(), seconds);
                }
                if (shown == null) {
                    shown = solution;
                }
            } catch (SearchLimitReached e) {
                if (compare) {
                    out.printf(Locale.ROOT, "%-20s %6s %,12d %12s %9s%n", estimate.label(), "-", e.examined(), "gave up", "");
                } else {
                    out.printf(Locale.ROOT, "Gave up with %s after examining %,d boards. Raise --limit to keep searching.%n", estimate.label(), e.examined());
                    return 1;
                }
            }
        }

        if (shown != null && shown.moves() > 0) {
            out.println();
            List<Board> boards = shown.boards();
            for (int i = 1; i < boards.size(); i++) {
                out.printf(Locale.ROOT, "%4d. %s%n", i, boards.get(i - 1).describeMove(boards.get(i)));
            }
        }
        return 0;
    }

    private static String value(String[] args, int i, String option) {
        if (i >= args.length) {
            throw new IllegalArgumentException(option + " needs a value after it.");
        }
        return args[i];
    }

    private static int whole(String text, String option) {
        int value = Integer.parseInt(text);
        if (value < 0) {
            throw new IllegalArgumentException(option + " cannot be negative.");
        }
        return value;
    }

    private static Heuristic heuristic(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "manhattan" -> Heuristic.MANHATTAN;
            case "hamming" -> Heuristic.HAMMING;
            case "none" -> Heuristic.NONE;
            default -> throw new IllegalArgumentException("--heuristic must be manhattan, hamming or none, not " + name + ".");
        };
    }

    private static String read(String file) {
        try {
            return Files.readString(Path.of(file), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new IllegalArgumentException("There is no file at " + file + ".");
        } catch (IOException e) {
            throw new IllegalArgumentException("The file " + file + " could not be read: " + e.getMessage());
        }
    }

    /**
     * A board made by sliding tiles at random, starting from the goal. It can
     * always be solved, in at most that many moves. A slide never undoes the one
     * before it, so the board really moves away from the goal.
     */
    static Board shuffled(int size, int slides, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        Board board = Board.goal(size);
        Board before = null;
        for (int i = 0; i < slides; i++) {
            Board back = before;
            List<Board> choices = board.neighbors().stream().filter(b -> !b.equals(back)).toList();
            before = board;
            board = choices.get(random.nextInt(choices.size()));
        }
        return board;
    }
}
