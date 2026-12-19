# 8-puzzle

[![Build and test](https://github.com/uoyeesi/EightPuzzle/actions/workflows/ci.yml/badge.svg)](https://github.com/uoyeesi/EightPuzzle/actions/workflows/ci.yml)

Eight tiles and one gap on a 3-by-3 board. This program finds the fewest slides that put the tiles back in order, with A* search, in Java. It works on larger boards too, such as the 15-puzzle on 4 by 4.

There is an interactive version on my website, where you can slide the tiles yourself and watch the search: [8-puzzle](https://uoyeesi.github.io/projects/Puzzle/index.html).

## What it does

```
> java -jar target/eight-puzzle.jar puzzles/3x3-14.txt
Start: Manhattan distance 12, Hamming distance 7, 10 inversions

 1 5 2
 6 7 8
 . 4 3

Solved in 14 moves with Manhattan distance, after examining 28 boards (50 queued), in 0.01 s.

   1. Slide 4 left
   2. Slide 7 down
   3. Slide 6 right
  ...
  14. Slide 6 up
```

A puzzle file holds the size, then the tiles row by row, with 0 for the gap. The `puzzles` folder has examples that need 4, 14, 20 and 31 moves, and one that cannot be solved. 31 is the most any 3-by-3 board needs, and `3x3-31.txt` is one of the two boards that need it.

## Run it

You need Java 21 or newer and Maven 3.9 or newer. Open a new terminal after installing each, so it is found.

- **Java.** On Windows: `winget install EclipseAdoptium.Temurin.21.JDK`
- **Maven.** Download the binary zip from [maven.apache.org](https://maven.apache.org/download.cgi), unzip it, and add its `bin` folder to your PATH. The [installation page](https://maven.apache.org/install.html) has the steps.

Then, from this folder:

```
mvn verify
java -jar target/eight-puzzle.jar puzzles/3x3-31.txt --compare
```

`mvn verify` compiles the code, runs the tests and builds `target/eight-puzzle.jar`.

**With Java alone**, the program still compiles and runs; only the tests need Maven. On Windows:

```
javac -d out src\main\java\io\github\uoyeesi\puzzle\*.java
java -cp out io.github.uoyeesi.puzzle.Main puzzles/3x3-31.txt --compare
```

| Argument | What it does |
| --- | --- |
| `FILE` | Solves the puzzle in that file. |
| `--shuffle M` | Instead of a file, starts from the goal and makes M random slides. |
| `--size N` | Rows and columns of a shuffled board. Default 3. |
| `--seed S` | Where the random slides start. The same seed always gives the same board. |
| `--heuristic H` | The estimate to search with: `manhattan` (the default), `hamming` or `none`. |
| `--compare` | Solves with all three estimates, and compares the work each does. |
| `--limit L` | Gives up after examining L boards. Default 2,000,000, so a hard search ends instead of filling memory. |

## How the search works

A* keeps a priority queue of boards still to look at. Each is ranked by the moves made to reach it plus an estimate of the moves still needed, and the most promising board is always examined next. Because the estimate never overestimates, the first time the goal comes off the queue, it was reached by a shortest route.

The estimate decides how much searching that takes. All three find the same number of moves; they differ in how many boards they look at on the way:

- **Manhattan distance:** the rows plus columns each tile still has to travel.
- **Hamming distance:** how many tiles are out of place.
- **No estimate:** the search spreads out evenly, move by move, like breadth-first search.

On the hardest 3-by-3 board, with no estimate the search examines all 181,440 boards that can be reached, every one there is:

```
> java -jar target/eight-puzzle.jar puzzles/3x3-31.txt --compare
Estimate              Moves     Examined       Queued      Time
Manhattan distance       31        6,782       10,610    0.06 s
Hamming distance         31      121,522      178,275    0.49 s
no estimate              31      181,440      241,921    0.49 s
```

On a 4-by-4 board, where there are far more arrangements, the gap becomes the difference between an answer and none:

```
> java -jar target/eight-puzzle.jar --shuffle 40 --size 4 --seed 5 --compare
Estimate              Moves     Examined       Queued      Time
Manhattan distance       26          612        1,239    0.02 s
Hamming distance         26       31,901       65,534    0.16 s
no estimate               -    2,000,000      gave up
```

## Decisions worth pointing out

- **Half of all boards cannot be solved, and that is checked first.** A slide never changes the parity of the inversions, pairs of tiles in the wrong order, once the gap's row is counted on boards with an even width. So the solver counts them before it searches, instead of searching forever.
- **Each board's distances are worked out once.** A board never changes after it is made, so its Manhattan and Hamming distances are computed in the constructor and kept, rather than on every comparison in the queue.
- **A board never steps straight back** to the one it came from, and a board already examined is never queued again.
- **Ties go to the board with less left to do.** Between two boards of equal rank, the one with the smaller estimate comes first, which reaches the goal sooner.
- **There is a limit.** On large boards a search can outgrow memory, so the solver stops at a set number of boards and says so, instead of failing.
- **Rows and columns are numbered from 0**, and the goal has the gap at the bottom right.

## Tests

```
mvn test
```

The tests check the solver against a separate, much simpler program. `ShortestDistances` searches outward from the goal through every arrangement of a 2-by-2 and a 3-by-3 board, working on plain arrays without using `Board` at all, and records the true shortest distance of each.

| Tests | What they check |
| --- | --- |
| `SolvabilityTest` | The inversion count agrees with the full search on every one of the 24 arrangements of a 2-by-2 board and all 362,880 of a 3-by-3. On boards up to 7 by 7, slides keep a board solvable and swapping two tiles never does. |
| `SolverTest` | A* finds exactly the true shortest distance on 300 random boards with Manhattan distance, 100 with Hamming distance, and 10 with no estimate. Every solution moves one slide at a time from the start to the goal, the closer estimate examines fewer boards, and the example puzzles take the moves their names say. |
| `BoardTest` | The distances, inversions, neighbours, the names of the slides, and puzzle files that are written wrongly. |
| `MainTest` | What the program prints, and how it explains a mistake. |

The build treats every compiler warning as an error. The same build runs on every push, in GitHub Actions.

## How it is put together

| File | What it is for |
| --- | --- |
| `Board.java` | One arrangement of the tiles: its distances, inversions, neighbours, and reading it from text. |
| `Heuristic.java` | The three estimates. |
| `Solver.java` | A* search. |
| `Solution.java` | The boards from the start to the goal, and how many boards the search examined and queued. |
| `SearchLimitReached.java` | What the solver throws when it reaches its limit. |
| `Main.java` | The command line. |
| `puzzles/` | Example puzzles. |

## Limits

- Boards from 2 by 2 to 11 by 11 can be read, but only small ones can be solved. A 4-by-4 board a few dozen slides from the goal is fine with Manhattan distance. A fully random one often needs more boards than the default limit, and 5 by 5 is usually out of reach.
- A stronger estimate, such as Manhattan distance plus linear conflicts, would examine fewer boards still. It is not here.
- The queue holds every board waiting to be looked at, which is what limits the size of a search. A depth-first version of A*, called IDA*, uses almost no memory and is the usual way to go further.

## Licence

MIT. See [LICENSE](LICENSE).
