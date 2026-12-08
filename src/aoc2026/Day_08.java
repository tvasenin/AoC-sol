package aoc2026;

import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

public class Day_08 {

    @SuppressWarnings("SpellCheckingInspection")
    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/08-test.txt"), "dceacbed", "edebcaac");
    @SuppressWarnings("SpellCheckingInspection")
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/08-main.txt"), "kqrbhfpvqrpfkqrb",  "bhffprqvpbhqkfqv");


    private static long getIterationNumber(long pos) {
        // (N^2 + N) / 2 >= p
        long discriminant = Math.addExact(1, Math.multiplyExact(pos, 8));
        return (long) Math.ceil((Math.sqrt(discriminant) - 1) / 2);
    }

    private static char getCharAtPosition(String seed, long idx) {
        while (idx >= seed.length()) {
            long pos = (idx + 1) - seed.length();
            long n = getIterationNumber(pos);
            long offsetReverse = (Math.multiplyExact(n, n + 1) / 2) - pos;
            idx = (n - 1) + offsetReverse;
        }
        return seed.charAt((int) idx);
    }

    private static String getPasswordFast(String seed, long idxStart, int pwLen) {
        StringBuilder str = new StringBuilder(pwLen);
        for (long idx = idxStart; idx < idxStart + pwLen; idx++) {
            str.append(getCharAtPosition(seed, idx));
        }
        return str.toString();
    }

    public static TaskSolution solve(String input) {
        String[] s = input.split("\n");
        String seed = s[0].split(": ")[1];
        int idxStart1 = Integer.parseInt(s[1].split(": ")[1]) - 1;
        int pwLength = Integer.parseInt(s[2].split(": ")[1]);

        String result1 = getPasswordFast(seed, idxStart1, pwLength);
        String result2 = getPasswordFast(seed, idxStart1 + 100_000_000_000_000L, pwLength);

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        Helpers.runTask(TEST, Day_08::solve, false);
        Helpers.runTask(MAIN, Day_08::solve, false);
    }
}
