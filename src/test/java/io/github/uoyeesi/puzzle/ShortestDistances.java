package io.github.uoyeesi.puzzle;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * The true shortest distance to the goal of every arrangement on a 2-by-2 or
 * 3-by-3 board, found by breadth-first search outward from the goal.
 *
 * <p>It works on plain arrays of numbers and never uses {@link Board}, so the
 * tests compare the solver against a separate, much simpler implementation.
 */
final class ShortestDistances {

    private static final Map<Integer, Map<Long, Integer>> BY_SIZE = new HashMap<>();

    private ShortestDistances() {
    }

    /** The distance from these tiles to the goal, or null when the goal cannot be reached. */
    static Integer of(int n, int[] tiles) {
        return all(n).get(key(tiles));
    }

    /** The distance from this board to the goal, or null when the goal cannot be reached. */
    static Integer of(Board board) {
        return of(board.size(), tilesOf(board));
    }

    static int[] tilesOf(Board board) {
        int n = board.size();
        int[] tiles = new int[n * n];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = board.tileAt(i / n, i % n);
        }
        return tiles;
    }

    static Board boardOf(int n, int[] tiles) {
        int[][] rows = new int[n][n];
        for (int i = 0; i < tiles.length; i++) {
            rows[i / n][i % n] = tiles[i];
        }
        return new Board(rows);
    }

    /** Every reachable arrangement and its distance. */
    static synchronized Map<Long, Integer> all(int n) {
        if (n < 2 || n > 3) {
            throw new IllegalArgumentException("Only 2 by 2 and 3 by 3 boards are small enough to search completely.");
        }
        return BY_SIZE.computeIfAbsent(n, ShortestDistances::search);
    }

    private static Map<Long, Integer> search(int n) {
        int[] goal = new int[n * n];
        for (int i = 0; i < goal.length - 1; i++) {
            goal[i] = i + 1;
        }
        Map<Long, Integer> distance = new HashMap<>();
        ArrayDeque<int[]> waiting = new ArrayDeque<>();
        distance.put(key(goal), 0);
        waiting.add(goal);
        int[][] steps = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
        while (!waiting.isEmpty()) {
            int[] tiles = waiting.poll();
            int d = distance.get(key(tiles));
            int gap = 0;
            while (tiles[gap] != 0) {
                gap++;
            }
            for (int[] step : steps) {
                int row = gap / n + step[0];
                int col = gap % n + step[1];
                if (row < 0 || row >= n || col < 0 || col >= n) {
                    continue;
                }
                int[] next = tiles.clone();
                next[gap] = next[row * n + col];
                next[row * n + col] = 0;
                if (distance.putIfAbsent(key(next), d + 1) == null) {
                    waiting.add(next);
                }
            }
        }
        return distance;
    }

    private static long key(int[] tiles) {
        long key = 0;
        for (int tile : tiles) {
            key = key * 16 + tile;
        }
        return key;
    }

    /** Steps an array to its next arrangement in dictionary order. False after the last one. */
    static boolean nextArrangement(int[] a) {
        int i = a.length - 2;
        while (i >= 0 && a[i] >= a[i + 1]) {
            i--;
        }
        if (i < 0) {
            return false;
        }
        int j = a.length - 1;
        while (a[j] <= a[i]) {
            j--;
        }
        int swap = a[i];
        a[i] = a[j];
        a[j] = swap;
        for (int lo = i + 1, hi = a.length - 1; lo < hi; lo++, hi--) {
            swap = a[lo];
            a[lo] = a[hi];
            a[hi] = swap;
        }
        return true;
    }
}
