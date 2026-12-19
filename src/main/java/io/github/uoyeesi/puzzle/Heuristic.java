package io.github.uoyeesi.puzzle;

/**
 * How the solver estimates the moves still needed from a board. Each one never
 * overestimates, which is what guarantees that A* finds a shortest solution.
 * The closer the estimate, the fewer boards the search has to examine.
 */
public enum Heuristic {

    /** The rows plus columns each tile still has to travel. The closest of the three. */
    MANHATTAN("Manhattan distance") {
        @Override
        public int estimate(Board board) {
            return board.manhattan();
        }
    },

    /** How many tiles are out of place. Each needs at least one move. */
    HAMMING("Hamming distance") {
        @Override
        public int estimate(Board board) {
            return board.hamming();
        }
    },

    /** No estimate at all. A* then searches outward evenly, move by move, like breadth-first search. */
    NONE("no estimate") {
        @Override
        public int estimate(Board board) {
            return 0;
        }
    };

    private final String label;

    Heuristic(String label) {
        this.label = label;
    }

    /** A lower bound on the moves from this board to the goal. */
    public abstract int estimate(Board board);

    /** The name to show people, such as "Manhattan distance". */
    public String label() {
        return label;
    }
}
