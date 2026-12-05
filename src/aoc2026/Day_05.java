package aoc2026;

import org.eclipse.collections.api.factory.primitive.IntSets;
import org.eclipse.collections.api.set.primitive.MutableIntSet;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;

public class Day_05 {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/05-test.txt"), 4268, 35332647);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/05-main.txt"), 23672, 40676585);


    private enum OPCODE {
        APP,
        MUL,
        DIV,
        REP,
        OCT,
        DEL,
    }

    private static final int MIN_OCT_OVERFLOW = Integer.parseUnsignedInt("10000", 8);
    private static final int MIN_APP_OVERFLOW = 1000;

    private static int handleOverflow(int val) {
        return val < 10000 ? val : 0;
    }

    private static IntUnaryOperator makeOperator(OPCODE opcode) {
        return makeOperator(opcode, '0');
    }

    private static IntUnaryOperator makeOperator(OPCODE opcode, char c1) {
        return makeOperator(opcode, c1, '0');
    }

    private static IntUnaryOperator makeOperator(OPCODE opcode, char c1, char c2) {
        int arg1 = c1 - '0';
        int arg2 = c2 - '0';
        if (
                (opcode != OPCODE.REP && arg2 != 0) ||
                ((opcode == OPCODE.OCT || opcode == OPCODE.DEL) && arg1 != 0)
        ) {
            throw new IllegalArgumentException();
        }

        return switch (opcode) {
            case APP -> a -> a < MIN_APP_OVERFLOW ? (a * 10 + arg1) : 0;
            case MUL -> a -> handleOverflow(a * arg1);
            case DIV -> a -> a / arg1;
            case REP -> a -> Integer.parseInt(String.valueOf(a).replace(c1, c2));
            case OCT -> a -> a < MIN_OCT_OVERFLOW ? Integer.parseInt(Integer.toOctalString(a)) : 0;
            case DEL -> a -> a / 10;
        };
    }

    private static IntUnaryOperator parseOperation(String s) {
        s = s.substring(1, s.length() - 1); // Strip brackets
        return switch (s.length()) {
            case 1 -> makeOperator(OPCODE.APP, s.charAt(0));
            case 2 -> switch (s.charAt(0)) {
                case '*' -> makeOperator(OPCODE.MUL, s.charAt(1));
                case '/' -> makeOperator(OPCODE.DIV, s.charAt(1));
                default -> throw new IllegalArgumentException("Unexpected operation: " + s);
            };
            case 3 -> {
                if (s.equals("oct")) {
                    yield makeOperator(OPCODE.OCT);
                }
                throw new IllegalArgumentException("Unexpected operation: " + s);
            }
            case 4 -> {
                if (s.equals("bksp")) {
                    yield makeOperator(OPCODE.DEL);
                }
                if (s.charAt(1) == '-' && s.charAt(2) == '>') {
                    yield makeOperator(OPCODE.REP, s.charAt(0), s.charAt(3));
                }
                throw new IllegalArgumentException("Unexpected operation: " + s);
            }
            default -> throw new IllegalArgumentException("Unexpected operation: " + s);
        };
    }

    public static TaskSolution solve(String input) {
        List<IntUnaryOperator> ops = Arrays.stream(input.split(" "))
                .map(Day_05::parseOperation)
                .toList();

        long result1 = 0;
        MutableIntSet valuesOld = IntSets.mutable.empty();
        MutableIntSet valuesNew = IntSets.mutable.of(0);
        int gen = 0;
        while (valuesNew.size() != valuesOld.size()) {
            valuesOld.addAll(valuesNew);
            valuesOld.forEach(
                    a -> ops.forEach(
                            op -> valuesNew.add(op.applyAsInt(a))
                    )
            );
            gen++;
            if (gen == 3) {
                result1 = valuesNew.reduceIfEmpty(Long::sum, 0);
            }
        }
        long result2 = valuesNew.reduceIfEmpty(Long::sum, 0);
        if (gen < 3) { // fallback in case there were not at least 3 generations
            result1 = result2;
        }

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        IntSets.mutable.empty(); // Warmup
        Helpers.runTask(TEST, Day_05::solve, false);
        Helpers.runTask(MAIN, Day_05::solve, false);
    }
}
