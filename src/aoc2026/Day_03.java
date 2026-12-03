package aoc2026;

import one.util.streamex.EntryStream;
import util.Cell;
import util.CharField;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

public class Day_03 {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/03-test.txt"), 1, 5);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/03-main.txt"), 343,  1413);


    public static TaskSolution solve(String input) {
        AtomicLong cnt1 = new AtomicLong();
        AtomicLong cnt2 = new AtomicLong();
        CharField field = CharField.of(input);
        List<Cell> trees = field.findAllCells('#');
        Set<Cell> treesSet = new HashSet<>(trees);
        EntryStream.ofPairs(trees).forKeyValue((c1, c2) -> {
            if (c2.col() > c1.col()) {
                int dR = c2.row() - c1.row();
                int dC = c2.col() - c1.col();
                Cell c3 = new Cell(c1.row() + dC, c1.col() - dR);
                Cell c4 = new Cell(c2.row() + dC, c2.col() - dR);
                if (treesSet.contains(c3) && treesSet.contains(c4)) {
                    cnt2.getAndIncrement();
                    boolean isStraight = dR == 0;
                    if (isStraight) {
                        cnt1.getAndIncrement();
                    }
                }
            }
        });
        long result1 = cnt1.get();
        long result2 = cnt2.get();

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        Helpers.runTask(TEST, Day_03::solve, false);
        Helpers.runTask(MAIN, Day_03::solve, false);
    }
}
