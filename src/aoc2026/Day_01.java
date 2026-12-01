package aoc2026;

import org.eclipse.collections.api.bag.primitive.ImmutableIntBag;
import org.eclipse.collections.api.factory.primitive.IntBags;
import org.eclipse.collections.api.tuple.primitive.IntIntPair;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

public class Day_01 {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/01-test.txt"), 186276, 193050);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/01-main.txt"), 84238448, 388672872);


    public static TaskSolution solve(String input) {
        int[] ints = Helpers.parseIntArray(input, "\n");
        ImmutableIntBag bag = IntBags.immutable.with(ints);
        long result1 = bag.topOccurrences(3).stream()
                .mapToInt(IntIntPair::getOne)
                .reduce(1, (a, b) -> a * b);
        long result2 = bag.bottomOccurrences(3).stream()
                .mapToInt(IntIntPair::getOne)
                .reduce(1, (a, b) -> a * b);

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        Helpers.runTask(TEST, Day_01::solve, true);
        Helpers.runTask(MAIN, Day_01::solve, true);
    }
}
