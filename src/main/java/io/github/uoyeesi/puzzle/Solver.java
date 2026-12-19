package io.github.uoyeesi.puzzle;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Finds a shortest solution with A* search.
 *
 * <p>The search keeps a priority queue of boards still to look at, each ranked by
 * the moves made to reach it plus an estimate of the moves still needed. The most
 * promising board is always examined next. Because the estimate never
 * overestimates, the first time the goal comes off the queue, it was reached by a
 * shortest route.
 */
public final class Solver {

    private Solver() {
    }

    /** A board on the queue: how it was reached, and its ranking. */
    private record Node(Board board, int moves, int estimate, Node previous) {
        int priority() {
            return moves + estimate;
        }
    }

    // The lowest priority first. Between equals, the one with less left to do,
    // which tends to reach the goal sooner.
    private static final Comparator<Node> RANKING =
        Comparator.comparingInt(Node::priority).thenComparingInt(Node::estimate);

    /**
     * Solves a board with Manhattan distance as the estimate.
     * Empty when the board cannot be solved.
     */
    public static Optional<Solution> solve(Board start) {
        return solve(start, Heuristic.MANHATTAN, Long.MAX_VALUE);
    }

    /**
     * Solves a board, examining at most {@code limit} boards.
     * Empty when the board cannot be solved, which is checked before any search.
     *
     * @throws SearchLimitReached when the limit is reached first
     */
    public static Optional<Solution> solve(Board start, Heuristic heuristic, long limit) {
        if (!start.isSolvable()) {
            return Optional.empty();
        }
        PriorityQueue<Node> queue = new PriorityQueue<>(RANKING);
        Set<Board> examined = new HashSet<>();
        queue.add(new Node(start, 0, heuristic.estimate(start), null));
        long queued = 1;

        while (true) {
            // Never empty: a solvable board always reaches the goal before the queue runs out.
            Node node = queue.remove();
            if (!examined.add(node.board())) {
                continue;   // already reached by a route at least as short
            }
            if (node.board().isGoal()) {
                return Optional.of(new Solution(path(node), examined.size(), queued));
            }
            if (examined.size() >= limit) {
                throw new SearchLimitReached(examined.size());
            }
            Board cameFrom = node.previous() == null ? null : node.previous().board();
            for (Board next : node.board().neighbors()) {
                // Never step straight back, and never queue a board already examined.
                if (next.equals(cameFrom) || examined.contains(next)) {
                    continue;
                }
                queue.add(new Node(next, node.moves() + 1, heuristic.estimate(next), node));
                queued++;
            }
        }
    }

    // The boards from the start to this one, by following each node back to the one before it.
    private static List<Board> path(Node last) {
        Deque<Board> boards = new ArrayDeque<>();
        for (Node node = last; node != null; node = node.previous()) {
            boards.addFirst(node.board());
        }
        return List.copyOf(boards);
    }
}
