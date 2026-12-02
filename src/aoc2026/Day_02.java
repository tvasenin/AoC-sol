package aoc2026;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.collections.api.bag.primitive.ImmutableIntBag;
import org.eclipse.collections.api.factory.primitive.IntBags;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

@SuppressWarnings("SpellCheckingInspection")
public class Day_02 {

    private static final TaskData TEST1_1 = new TaskData("obbvb", 16, -1);
    private static final TaskData TEST1_2 = new TaskData("roygbv", 11, -1);
    private static final TaskData TEST1_3 = new TaskData("vbgyor", 30, -1);
    private static final TaskData TEST1_4 = new TaskData("vvvvvv", 35, -1);
    private static final TaskData TEST2_1 = new TaskData("rybryb", -1, 32);
    private static final TaskData TEST2_2 = new TaskData("vrvbvg", -1, 33);
    private static final TaskData TEST2_3 = new TaskData("groovyyoyo", -1, 55);
    private static final TaskData TEST2_4 = new TaskData("roygbvroygbvroygbv", -1, 103);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/02-main.txt"), 3492, 5749);

    private static final String CODES = "roygbv";
    private static final String CODES_INVERSE = CODES.charAt(0) + StringUtils.reverse(CODES.substring(1)); // "rvbgyo"

    private static int getPathLength(int idxFrom, int idxTo) {
        if (idxFrom == -1 || idxTo == -1) {
            throw new IllegalArgumentException();
        }
        return idxFrom < idxTo ? (idxTo - idxFrom) : (idxTo + 6 - idxFrom);
    }

    private static long solvePart1(int[] idxs) {
        long result = 0;
        int from = 0;
        for (int to : idxs) {
            result += getPathLength(from, to);
            from = to;
        }
        return result;
    }

    private static long solvePart2(int[] idxs) {
        long result = 0;
        ImmutableIntBag pool = IntBags.immutable.of(idxs);
        int from = 0;
        for (char c : CODES_INVERSE.toCharArray()) {
            int to = CODES.indexOf(c);
            int numChars = pool.occurrencesOf(to);
            if (numChars > 0) {
                result += getPathLength(from, to);
                numChars--;
                from = to;
                if (numChars > 0) {
                    result += (long) numChars * getPathLength(from, to);
                }
            }
        }
        return result;
    }

    private static int[] getIdxs(String input) {
        return input.chars().map(CODES::indexOf).toArray();
    }

    private static TaskSolution solve1(String input) {
        long result1 = solvePart1(getIdxs(input));
        return TaskSolution.of(result1, -1);
    }

    private static TaskSolution solve2(String input) {
        long result2 = solvePart2(getIdxs(input));
        return TaskSolution.of(-1, result2);
    }

    private static TaskSolution solve(String input) {
        int[] idxs = getIdxs(input);
        long result1 = solvePart1(idxs);
        long result2 = solvePart2(idxs);
        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        Helpers.runTask(TEST1_1, Day_02::solve1, true);
        Helpers.runTask(TEST1_2, Day_02::solve1, true);
        Helpers.runTask(TEST1_3, Day_02::solve1, true);
        Helpers.runTask(TEST1_4, Day_02::solve1, true);
        Helpers.runTask(TEST2_1, Day_02::solve2, true);
        Helpers.runTask(TEST2_2, Day_02::solve2, true);
        Helpers.runTask(TEST2_3, Day_02::solve2, true);
        Helpers.runTask(TEST2_4, Day_02::solve2, true);
        Helpers.runTask(MAIN, Day_02::solve, true);
    }
}
