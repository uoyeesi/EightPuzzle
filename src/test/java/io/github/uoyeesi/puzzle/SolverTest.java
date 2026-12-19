package io.github.uoyeesi.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class SolverTest {

    private static Solution solve(Board board, Heuristic heuristic) {
        return Solver.solve(board, heuristic, Long.MAX_VALUE).orElseThrow();
    }

    // A solution must start at the board, end at the goal, and move one slide at a time.
    private static void assertValid(Board start, Solution solution) {
        List<Board> boards = solution.boards();
        assertEquals(start, boards.get(0));
        assertTrue(boards.get(boards.size() - 1).isGoal());
        for (int i = 1; i < boards.size(); i++) {
            assertTrue(boards.get(i - 1).neighbors().contains(boards.get(i)), "step " + i + " is not one slide");
        }
        assertEquals(boards.size() - 1, solution.moves());
    }

    // Reachable 3 by 3 boards picked at random, with their true distances.
    private static List<Board> randomReachable(int count, long seed) {
        Map<Long, Integer> all = ShortestDistances.all(3);
        SplittableRandom random = new SplittableRandom(seed);
        List<Board> boards = new ArrayList<>();
        while (boards.size() < count) {
            int[] tiles = { 0, 1, 2, 3, 4, 5, 6, 7, 8 };
            for (int i = tiles.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int swap = tiles[i];
                tiles[i] = tiles[j];
                tiles[j] = swap;
            }
            if (ShortestDistances.of(3, tiles) != null) {
                boards.add(ShortestDistances.boardOf(3, tiles));
            }
        }
        assertEquals(181_440, all.size());
        return boards;
    }

    @Test
    void the_goal_takes_no_moves() {
        Solution solution = Solver.solve(Board.goal(3)).orElseThrow();

        assertEquals(0, solution.moves());
        assertEquals(List.of(Board.goal(3)), solution.boards());
    }

    @Test
    void manhattan_distance_finds_the_true_shortest_way_on_300_random_boards() {
        for (Board board : randomReachable(300, 1)) {
            Solution solution = solve(board, Heuristic.MANHATTAN);
            assertEquals((int) ShortestDistances.of(board), solution.moves(), board.toString());
            assertValid(board, solution);
        }
    }

    @Test
    void hamming_distance_finds_the_true_shortest_way_too() {
        for (Board board : randomReachable(100, 2)) {
            Solution solution = solve(board, Heuristic.HAMMING);
            assertEquals((int) ShortestDistances.of(board), solution.moves(), board.toString());
            assertValid(board, solution);
        }
    }

    @Test
    void with_no_estimate_it_still_finds_the_shortest_way() {
        for (Board board : randomReachable(10, 3)) {
            Solution solution = solve(board, Heuristic.NONE);
            assertEquals((int) ShortestDistances.of(board), solution.moves(), board.toString());
            assertValid(board, solution);
        }
    }

    @Test
    void the_closer_the_estimate_the_fewer_boards_it_examines() {
        long manhattan = 0;
        long hamming = 0;
        long none = 0;
        for (Board board : randomReachable(10, 3)) {
            manhattan += solve(board, Heuristic.MANHATTAN).examined();
            hamming += solve(board, Heuristic.HAMMING).examined();
            none += solve(board, Heuristic.NONE).examined();
        }
        assertTrue(manhattan < hamming, manhattan + " examined with Manhattan, " + hamming + " with Hamming");
        assertTrue(hamming < none, hamming + " examined with Hamming, " + none + " with no estimate");
    }

    @Test
    void the_example_puzzles_take_exactly_as_many_moves_as_their_names_say() throws IOException {
        for (int moves : new int[] { 4, 14, 20, 31 }) {
            Path file = Path.of("puzzles", String.format("3x3-%02d.txt", moves));
            Board board = Board.parse(Files.readString(file));
            Solution solution = Solver.solve(board).orElseThrow();
            assertEquals(moves, solution.moves(), file.toString());
            assertEquals(moves, (int) ShortestDistances.of(board), file.toString());
            assertValid(board, solution);
        }
    }

    @Test
    void a_board_that_cannot_be_solved_gives_no_solution_without_searching() {
        Board board = Board.goal(3).twin();

        assertTrue(Solver.solve(board, Heuristic.NONE, 1).isEmpty());
    }

    @Test
    void a_4_by_4_board_is_solved_in_no_more_moves_than_it_was_shuffled() {
        SplittableRandom random = new SplittableRandom(16);
        for (int round = 0; round < 20; round++) {
            int slides = 30 + random.nextInt(21);
            Board board = Main.shuffled(4, slides, random.nextLong());
            Solution solution = Solver.solve(board).orElseThrow();
            assertValid(board, solution);
            assertTrue(solution.moves() <= slides, solution.moves() + " moves for a board shuffled " + slides + " times");
            // Every slide moves the gap one place, so any route between two boards has the same parity.
            assertEquals(slides % 2, solution.moves() % 2);
        }
    }

    @Test
    void the_search_gives_up_at_its_limit() {
        Board hardest = Board.parse("3  6 4 7  8 5 0  3 2 1");

        SearchLimitReached e = assertThrows(SearchLimitReached.class, () -> Solver.solve(hardest, Heuristic.NONE, 100));

        assertEquals(100, e.examined());
        assertEquals("Gave up after examining 100 boards.", e.getMessage());
    }

    @Test
    void a_solution_cannot_be_changed_after_it_is_found() {
        Solution solution = Solver.solve(Board.parse("3  1 2 3  4 5 6  7 0 8")).orElseThrow();

        assertThrows(UnsupportedOperationException.class, () -> solution.boards().add(Board.goal(3)));
        assertEquals(1, solution.moves());
        assertTrue(solution.examined() >= 2 && solution.queued() >= solution.examined());
    }
}
