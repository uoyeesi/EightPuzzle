package io.github.uoyeesi.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class BoardTest {

    private static Board board(String text) {
        return Board.parse(text);
    }

    @Test
    void the_goal_is_in_order_with_the_gap_last() {
        Board goal = Board.goal(3);

        assertTrue(goal.isGoal());
        assertEquals(0, goal.hamming());
        assertEquals(0, goal.manhattan());
        assertEquals(0, goal.inversions());
        assertEquals(" 1 2 3\n 4 5 6\n 7 8 .\n", goal.toString());
        assertEquals(board("3  1 2 3  4 5 6  7 8 0"), goal);
    }

    @Test
    void hamming_counts_tiles_out_of_place_and_manhattan_adds_up_their_distances() {
        Board b = board("3  8 1 3  4 0 2  7 6 5");

        assertEquals(5, b.hamming());
        assertEquals(10, b.manhattan());
        assertFalse(b.isGoal());
    }

    @Test
    void the_gap_is_never_counted() {
        Board b = board("3  1 2 3  4 5 6  7 0 8");

        assertEquals(1, b.hamming());
        assertEquals(1, b.manhattan());
        assertEquals(0, b.inversions());
    }

    @Test
    void inversions_are_pairs_of_tiles_in_the_wrong_order() {
        assertEquals(2, board("3  1 2 3  4 0 6  7 5 8").inversions());   // 6 before 5, 7 before 5
        assertEquals(1, board("3  2 1 3  4 5 6  7 8 0").inversions());
        assertEquals(28, board("3  8 7 6  5 4 3  2 1 0").inversions());
    }

    @Test
    void a_board_has_two_three_or_four_neighbours_depending_on_where_the_gap_is() {
        assertEquals(2, Board.goal(3).neighbors().size());
        assertEquals(3, board("3  1 2 3  4 5 0  7 8 6").neighbors().size());
        assertEquals(4, board("3  1 2 3  4 0 6  7 5 8").neighbors().size());
    }

    @Test
    void each_neighbour_is_one_slide_and_the_slide_is_named() {
        Board b = board("3  1 2 3  4 0 6  7 5 8");

        Set<String> slides = b.neighbors().stream().map(b::describeMove).collect(Collectors.toSet());

        assertEquals(Set.of("Slide 2 down", "Slide 5 up", "Slide 4 right", "Slide 6 left"), slides);
        for (Board next : b.neighbors()) {
            assertEquals(1, Math.abs(next.manhattan() - b.manhattan()), "one slide moves one tile one place");
            assertTrue(next.neighbors().contains(b), "and it can be undone");
        }
    }

    @Test
    void a_board_two_slides_away_is_not_a_neighbour() {
        Board start = Board.goal(3);
        Board twoAway = start.neighbors().get(0).neighbors().stream().filter(b -> !b.equals(start)).findFirst().orElseThrow();

        assertThrows(IllegalArgumentException.class, () -> start.describeMove(twoAway));
        assertThrows(IllegalArgumentException.class, () -> start.describeMove(start));
    }

    @Test
    void the_board_keeps_its_own_copy_of_the_tiles() {
        int[][] rows = { { 1, 2 }, { 3, 0 } };
        Board b = new Board(rows);

        rows[0][0] = 3;
        rows[1][0] = 1;

        assertTrue(b.isGoal());
    }

    @Test
    void boards_are_equal_when_their_tiles_are() {
        Board a = board("3  1 2 3  4 0 6  7 5 8");
        Board same = board("3  1 2 3  4 0 6  7 5 8");
        Board other = board("3  1 2 3  4 5 6  7 0 8");

        assertEquals(a, same);
        assertEquals(a.hashCode(), same.hashCode());
        assertNotEquals(a, other);
        assertNotEquals(Board.goal(2), Board.goal(3));
        assertNotEquals(a, "not a board");
    }

    @Test
    void swapping_two_tiles_never_moves_the_gap() {
        Board b = board("3  0 1 2  3 4 5  6 7 8");
        Board twin = b.twin();

        assertEquals(0, twin.tileAt(0, 0));
        assertEquals(2, twin.tileAt(0, 1));
        assertEquals(1, twin.tileAt(0, 2));
        assertNotEquals(b.isSolvable(), twin.isSolvable());
    }

    @Test
    void the_text_form_is_forgiving_about_spacing() {
        Board b = board("\n  3\n1   2 3\n4 0 6\n\n7 5 8  \n");

        assertEquals(" 1 2 3\n 4 . 6\n 7 5 8\n", b.toString());
        assertEquals("  1  2  3  4\n  5  6  7  8\n  9 10 11 12\n 13 14 15  .\n", Board.goal(4).toString());
    }

    @Test
    void a_badly_written_board_is_refused_with_a_reason() {
        List<String[]> cases = List.of(
            new String[] { "", "The puzzle is empty." },
            new String[] { "three 1 2 3 4 5 6 7 8 0", "Expected a whole number for the size, but found \"three\"." },
            new String[] { "1 0", "A board must be from 2 by 2 to 11 by 11, not 1 by 1." },
            new String[] { "3 1 2 3 4 5 6 7 8", "A 3 by 3 board needs 9 numbers after its size, and this one has 8." },
            new String[] { "3 1 2 3 4 5 6 7 8 0 9", "A 3 by 3 board needs 9 numbers after its size, and this one has 10." },
            new String[] { "3 1 2 3 4 5 6 7 8 9", "Tile 9 does not belong on a 3 by 3 board" },
            new String[] { "3 1 2 3 4 5 6 7 7 0", "Tile 7 appears twice." },
            new String[] { "3 1 2 3 4 0 6 7 8 0", "The board has more than one gap." },
            new String[] { "2 1 x 3 0", "Expected a whole number for a tile, but found \"x\"." });
        for (String[] c : cases) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Board.parse(c[0]));
            assertTrue(e.getMessage().startsWith(c[1]), c[0] + " gave: " + e.getMessage());
        }
    }

    @Test
    void rows_of_the_wrong_length_and_places_off_the_board_are_refused() {
        assertThrows(IllegalArgumentException.class, () -> new Board(new int[][] { { 1, 2, 3 }, { 0, 4 } }));
        assertThrows(IllegalArgumentException.class, () -> new Board(new int[][] { { 0 } }));
        assertThrows(IllegalArgumentException.class, () -> Board.goal(3).tileAt(3, 0));
        assertThrows(IllegalArgumentException.class, () -> Board.goal(12));
    }
}
