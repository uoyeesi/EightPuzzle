package io.github.uoyeesi.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/**
 * The solver trusts the inversion count to say which boards can be solved. These
 * tests check it against every arrangement that exists on the two small boards,
 * and against what slides can and cannot do on larger ones.
 */
class SolvabilityTest {

    @Test
    void the_count_is_right_for_every_one_of_the_24_arrangements_of_a_2_by_2_board() {
        assertEquals(12, checkEveryArrangement(2));
    }

    @Test
    void the_count_is_right_for_every_one_of_the_362880_arrangements_of_a_3_by_3_board() {
        assertEquals(181_440, checkEveryArrangement(3));
    }

    // Returns how many arrangements could be solved, after checking each one against the search.
    private static int checkEveryArrangement(int n) {
        int[] tiles = new int[n * n];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = i;
        }
        int solvable = 0;
        do {
            boolean reachable = ShortestDistances.of(n, tiles) != null;
            Board board = ShortestDistances.boardOf(n, tiles);
            assertEquals(reachable, board.isSolvable(), board.toString());
            if (reachable) {
                solvable++;
            }
        } while (ShortestDistances.nextArrangement(tiles));
        return solvable;
    }

    @Test
    void on_larger_boards_slides_keep_a_board_solvable_and_a_swap_makes_it_not() {
        SplittableRandom random = new SplittableRandom(4);
        for (int n = 4; n <= 7; n++) {
            for (int round = 0; round < 50; round++) {
                Board shuffled = Main.shuffled(n, random.nextInt(200), random.nextLong());
                assertTrue(shuffled.isSolvable(), "reached by slides, so it can be solved\n" + shuffled);
                assertFalse(shuffled.twin().isSolvable(), "two tiles swapped\n" + shuffled.twin());
            }
        }
    }
}
