package io.github.uoyeesi.puzzle;

import java.util.List;

/**
 * A shortest way from a board to the goal, and how much searching it took.
 *
 * @param boards   every board on the way, from the start to the goal
 * @param examined how many different boards the search took off its queue and looked at
 * @param queued   how many boards it put on the queue in all
 */
public record Solution(List<Board> boards, long examined, long queued) {

    public Solution {
        boards = List.copyOf(boards);
    }

    /** The number of slides. */
    public int moves() {
        return boards.size() - 1;
    }
}
