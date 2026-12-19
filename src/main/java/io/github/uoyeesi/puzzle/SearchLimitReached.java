package io.github.uoyeesi.puzzle;

/**
 * The search examined as many boards as it was allowed to without reaching the
 * goal. Some larger boards, or a weak estimate, would otherwise run until memory
 * runs out.
 */
public final class SearchLimitReached extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final long examined;

    SearchLimitReached(long examined) {
        super("Gave up after examining " + examined + " boards.");
        this.examined = examined;
    }

    /** How many boards were examined before giving up. */
    public long examined() {
        return examined;
    }
}
