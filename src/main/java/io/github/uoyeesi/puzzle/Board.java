package io.github.uoyeesi.puzzle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An n-by-n sliding puzzle: the tiles 1 to n² - 1 and one gap, written as 0.
 * The goal has the tiles in order, row by row, with the gap at the bottom right.
 *
 * <p>A board never changes once made. Sliding a tile makes a new board, which is
 * what lets the solver keep boards in sets and refer back to earlier ones safely.
 */
public final class Board {

    /** The largest size supported: 11 by 11, so every tile fits in a byte. */
    public static final int MAX_SIZE = 11;

    private final int n;
    private final byte[] tiles;     // row by row; 0 is the gap
    private final int gap;          // where the gap is in tiles
    private final int hamming;      // worked out once, because the solver asks often
    private final int manhattan;
    private final int hash;

    /** Makes a board from its rows. The array is copied, so changing it later changes nothing here. */
    public Board(int[][] rows) {
        this(check(rows), flatten(rows));
    }

    private Board(int n, byte[] tiles) {
        this.n = n;
        this.tiles = tiles;
        int gapAt = -1;
        int wrong = 0;
        int distance = 0;
        for (int i = 0; i < tiles.length; i++) {
            int tile = tiles[i];
            if (tile == 0) {
                gapAt = i;
                continue;
            }
            int home = tile - 1;
            if (home != i) {
                wrong++;
                distance += Math.abs(i / n - home / n) + Math.abs(i % n - home % n);
            }
        }
        this.gap = gapAt;
        this.hamming = wrong;
        this.manhattan = distance;
        this.hash = Arrays.hashCode(tiles);
    }

    /** The solved n-by-n board. */
    public static Board goal(int n) {
        if (n < 2 || n > MAX_SIZE) {
            throw new IllegalArgumentException("A board must be from 2 by 2 to " + MAX_SIZE + " by " + MAX_SIZE + ": " + n);
        }
        byte[] tiles = new byte[n * n];
        for (int i = 0; i < tiles.length - 1; i++) {
            tiles[i] = (byte) (i + 1);
        }
        return new Board(n, tiles);
    }

    /**
     * Reads a board written as text: its size, then its tiles row by row, with 0
     * for the gap. Spaces and line breaks between the numbers are both fine.
     *
     * <pre>
     *   3
     *   1 2 3
     *   4 0 6
     *   7 5 8
     * </pre>
     */
    public static Board parse(String text) {
        String[] words = text.trim().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) {
            throw new IllegalArgumentException("The puzzle is empty. It should start with its size, such as 3.");
        }
        int n = number(words[0], "the size");
        if (n < 2 || n > MAX_SIZE) {
            throw new IllegalArgumentException("A board must be from 2 by 2 to " + MAX_SIZE + " by " + MAX_SIZE + ", not " + n + " by " + n + ".");
        }
        if (words.length - 1 != n * n) {
            throw new IllegalArgumentException("A " + n + " by " + n + " board needs " + (n * n) + " numbers after its size, and this one has " + (words.length - 1) + ".");
        }
        int[][] rows = new int[n][n];
        for (int i = 0; i < n * n; i++) {
            rows[i / n][i % n] = number(words[i + 1], "a tile");
        }
        return new Board(rows);
    }

    private static int number(String word, String what) {
        try {
            return Integer.parseInt(word);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Expected a whole number for " + what + ", but found \"" + word + "\".");
        }
    }

    private static int check(int[][] rows) {
        int n = rows.length;
        if (n < 2 || n > MAX_SIZE) {
            throw new IllegalArgumentException("A board must be from 2 by 2 to " + MAX_SIZE + " by " + MAX_SIZE + ", not " + n + " rows.");
        }
        boolean[] seen = new boolean[n * n];
        for (int[] row : rows) {
            if (row == null || row.length != n) {
                throw new IllegalArgumentException("Every row must have " + n + " tiles, as the board is " + n + " by " + n + ".");
            }
            for (int tile : row) {
                if (tile < 0 || tile >= n * n) {
                    throw new IllegalArgumentException("Tile " + tile + " does not belong on a " + n + " by " + n + " board: the tiles run from 1 to " + (n * n - 1) + ", and 0 is the gap.");
                }
                if (seen[tile]) {
                    throw new IllegalArgumentException(tile == 0 ? "The board has more than one gap." : "Tile " + tile + " appears twice.");
                }
                seen[tile] = true;
            }
        }
        return n;
    }

    private static byte[] flatten(int[][] rows) {
        int n = rows.length;
        byte[] tiles = new byte[n * n];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = (byte) rows[i / n][i % n];
        }
        return tiles;
    }

    /** The number of rows, which is also the number of columns. */
    public int size() {
        return n;
    }

    /** The tile at a row and column, both numbered from 0; 0 means the gap. */
    public int tileAt(int row, int col) {
        if (row < 0 || row >= n || col < 0 || col >= n) {
            throw new IllegalArgumentException("No place at row " + row + ", column " + col + " on a " + n + " by " + n + " board.");
        }
        return tiles[row * n + col];
    }

    /** How many tiles are not where they belong. The gap does not count. */
    public int hamming() {
        return hamming;
    }

    /** The rows plus columns each tile still has to travel to where it belongs, added up. */
    public int manhattan() {
        return manhattan;
    }

    /** True for the solved board. */
    public boolean isGoal() {
        return hamming == 0 && gap == tiles.length - 1;
    }

    /** Pairs of tiles in the wrong order, when the board is read row by row. The gap does not count. */
    public int inversions() {
        int count = 0;
        for (int i = 0; i < tiles.length; i++) {
            for (int j = i + 1; j < tiles.length; j++) {
                if (tiles[i] != 0 && tiles[j] != 0 && tiles[i] > tiles[j]) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * True when the goal can be reached at all. Only half of all arrangements can.
     *
     * <p>Sliding a tile sideways changes nothing in the order. Sliding one up or
     * down moves it past n - 1 others. On a board with an odd number of columns
     * that is an even number, so the count of inversions keeps its parity: even
     * means solvable. With an even number of columns, each vertical slide flips
     * that parity and moves the gap one row, so the inversions plus the gap's row
     * keep theirs, and the goal has that sum odd.
     */
    public boolean isSolvable() {
        int inversions = inversions();
        if (n % 2 == 1) {
            return inversions % 2 == 0;
        }
        return (inversions + gap / n) % 2 == 1;
    }

    /** Every board one slide away: a tile next to the gap slides into it. */
    public List<Board> neighbors() {
        List<Board> boards = new ArrayList<>(4);
        int row = gap / n;
        int col = gap % n;
        if (row > 0) {
            boards.add(swapGapWith(gap - n));
        }
        if (row < n - 1) {
            boards.add(swapGapWith(gap + n));
        }
        if (col > 0) {
            boards.add(swapGapWith(gap - 1));
        }
        if (col < n - 1) {
            boards.add(swapGapWith(gap + 1));
        }
        return boards;
    }

    private Board swapGapWith(int place) {
        byte[] next = tiles.clone();
        next[gap] = next[place];
        next[place] = 0;
        return new Board(n, next);
    }

    /**
     * The same board with two tiles swapped, never the gap. Swapping two tiles is
     * not a legal move: it turns a solvable board into one that cannot be solved,
     * and the other way round.
     */
    public Board twin() {
        int first = tiles[0] != 0 ? 0 : 1;
        int second = first + 1;
        if (tiles[second] == 0) {
            second++;
        }
        byte[] next = tiles.clone();
        byte swap = next[first];
        next[first] = next[second];
        next[second] = swap;
        return new Board(n, next);
    }

    /**
     * The slide that turns this board into {@code next}, in words, such as
     * "Slide 5 up". Fails if {@code next} is not one slide away.
     */
    public String describeMove(Board next) {
        if (next.n != n || !neighbors().contains(next)) {
            throw new IllegalArgumentException("That board is not one slide away from this one.");
        }
        int from = next.gap;    // where the tile was: the gap is there now
        int to = gap;           // where it went: into this board's gap
        String direction = to == from - n ? "up" : to == from + n ? "down" : to == from - 1 ? "left" : "right";
        return "Slide " + tiles[from] + " " + direction;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Board board && board.n == n && board.hash == hash && Arrays.equals(board.tiles, tiles);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    /** The board as rows of numbers, with a dot for the gap. */
    @Override
    public String toString() {
        int width = String.valueOf(n * n - 1).length() + 1;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < tiles.length; i++) {
            String tile = tiles[i] == 0 ? "." : String.valueOf(tiles[i]);
            text.append(" ".repeat(width - tile.length())).append(tile);
            if (i % n == n - 1) {
                text.append('\n');
            }
        }
        return text.toString();
    }
}
