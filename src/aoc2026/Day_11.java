package aoc2026;

import util.Helpers;
import util.LongRangeInclusive;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongUnaryOperator;

public class Day_11 {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/11-test.txt"), 3545, 40);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/11-main.txt"), 6239292, 188454573667360L);

    private enum Operation {
        ADD, SUB
    }

    private enum Condition {
        GT, LT, NOP
    }

    private record Operator(Operation op, Condition cond, long argMain, long argCond) implements LongUnaryOperator {
            private Operator(Operation op, long argMain) {
                this(op, argMain, Condition.NOP, 0);
            }

            private Operator(Operation op, long argMain, Condition cond, long argCond) {
                this(op, cond, argMain, argCond);
            }

            @Override
            public long applyAsLong(long arg) {
                switch (cond) {
                    case GT -> {
                        if (arg <= argCond) return arg;
                    }
                    case LT -> {
                        if (arg >= argCond) return arg;
                    }
                }
                return op == Operation.ADD ? arg + argMain : argMain - arg;
            }

            private LongRangeInclusive revertWithoutCond(LongRangeInclusive range) {
                if (op == Operation.ADD) {
                    if (argMain == 0) {
                        return range;
                    }
                    return LongRangeInclusive.of(
                            range.from() == Long.MIN_VALUE ? Long.MIN_VALUE : range.from() - argMain,
                            range.to() == Long.MAX_VALUE ? Long.MAX_VALUE : range.to() - argMain
                    );
                } else if (op == Operation.SUB) {
                    return LongRangeInclusive.of(
                            range.to() == Long.MAX_VALUE ? Long.MIN_VALUE : argMain - range.to(),
                            range.from() == Long.MIN_VALUE ? Long.MAX_VALUE : argMain - range.from()
                    );
                }
                throw new IllegalStateException();
            }
        }

    private static void mergeAndAdd(LongRangeInclusive r1, LongRangeInclusive r2, List<LongRangeInclusive> ranges) {
        if (r1 == null && r2 == null) {
            return;
        }
        if (r1 != null && r2 != null) {
            if (r1.to() + 1 == r2.from() || r2.to() + 1 == r1.from() || r1.isOverlappedBy(r2)) {
                ranges.add(LongRangeInclusive.of(Math.min(r1.from(), r2.from()), Math.max(r1.to(), r2.to())));
            } else {
                ranges.add(r1);
                ranges.add(r2);
            }
            return;
        }
        ranges.add((r1 != null) ? r1 : r2);
    }

    private static List<LongRangeInclusive> revertOperator(Operator operator, List<LongRangeInclusive> ranges) {
        // There will be no overlapping regions in the output because reverted operation can't merge distinct values
        List<LongRangeInclusive> newRanges = new ArrayList<>(ranges.size());
        ranges.forEach(range ->  {
            LongRangeInclusive noCond = operator.revertWithoutCond(range);
            if (operator.cond == Condition.NOP) {
                newRanges.add(noCond);
                return;
            }
            boolean isGt = operator.cond == Condition.GT;
            LongRangeInclusive notChanged = isGt
                    ? range.limitMax(operator.argCond)
                    : range.limitMin(operator.argCond);
            LongRangeInclusive transformed = isGt
                    ? noCond.limitMin(operator.argCond + 1)
                    : noCond.limitMax(operator.argCond - 1);

            mergeAndAdd(notChanged, transformed, newRanges);
        });
        return newRanges;
    }

    private static Operator parseOperation(String s) {
        String[] s0 = s.split(" ");
        Operation op = s0[3].equals("+") ? Operation.ADD : Operation.SUB;
        long argMain = Long.parseLong(op == Operation.ADD ? s0[4] : s0[2]);
        if (s0.length == 5) {
            return new Operator(op, argMain);
        } else {
            long argCond = Long.parseLong(s0[8]);
            Condition cond = s0[7].equals("<") ? Condition.LT : Condition.GT;
            return new Operator(op, argMain, cond, argCond);
        }
    }

    private static TaskSolution solve(String input) {
        List<Operator> operators = new ArrayList<>();

        // Parse input
        input.lines().forEach(line -> operators.add(parseOperation(line)));

        long outVal = 2026;

        AtomicLong result1 = new AtomicLong(outVal);
        operators.forEach(op -> result1.set(op.applyAsLong(result1.get())));

        List<LongRangeInclusive> vals = List.of(LongRangeInclusive.of(outVal, outVal));
        for (Operator operator : operators.reversed()) {
            vals = revertOperator(operator, vals);
        }

        long result2 = vals.stream().mapToLong(range -> range.to() - range.from() + 1).sum();

        return TaskSolution.of(result1.get(), result2);
    }

    public static void main(String[] args) {
        solve(TEST.input()); // Warmup

        Helpers.runTask(TEST, Day_11::solve, false);
        Helpers.runTask(MAIN, Day_11::solve, false);
    }
}
