package aoc2026;

import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

public class Day_04 {

    private static final TaskData TEST1 = new TaskData(Resources.getResourceAsString("aoc2026/04-test1.txt"), 16, 29);
    private static final TaskData TEST2 = new TaskData(Resources.getResourceAsString("aoc2026/04-test2.txt"), 31, 16);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/04-main.txt"), 7960, 1681);


    private static boolean checkProgram(String s, int len) {
        char[] buf = s.substring(0, len).toCharArray();
        for (int i = len; i < s.length(); i++) {
            char a = s.charAt(i);
            if (a != '?') {
                int idxBuf = i % len;
                char b = buf[idxBuf];
                if (a != b) {
                    if (b == '?') {
                        buf[idxBuf] = a;
                    } else {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static long getMinProgramLength(String s) {
        for (int len = 1; len <= s.length(); len++) {
            if (checkProgram(s, len)) {
                return len;
            }
        }
        throw new IllegalStateException();
    }

    public static TaskSolution solve(String input) {
        long result1 = input.lines().mapToLong(Day_04::getMinProgramLength).sum();
        long result2 = getMinProgramLength(input.replace("\n", ""));
        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        Helpers.runTask(TEST1, Day_04::solve, true);
        Helpers.runTask(TEST2, Day_04::solve, false);
        Helpers.runTask(MAIN, Day_04::solve, false);
    }
}
