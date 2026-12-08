package aoc2026;

import com.microsoft.z3.Context;
import com.microsoft.z3.Expr;
import com.microsoft.z3.Model;
import com.microsoft.z3.RatNum;
import com.microsoft.z3.RealExpr;
import com.microsoft.z3.RealSort;
import com.microsoft.z3.Solver;
import com.microsoft.z3.Status;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Day_07 {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/07-test.txt"), "10185,13797", "none");
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/07-main.txt"), "10599,11485", "14464,16258");


    private record Point(int x, int y) { }
    private record Delta(int dx, int dy) { }

    private record RuleFrom(String item, String itemRef, Delta delta) { }

    private record RuleBetween(String item, String itemRef1, String itemRef2) { }

    private static int extractIntValue(Model model, RealExpr var) {
        Expr<RealSort> val = model.eval(var, false);
        if (val instanceof RatNum rational) {
            if (rational.getDenominator().getInt() == 1) {
                return rational.getNumerator().getInt();
            }
        }
        throw new IllegalStateException();
    }

    private static TaskSolution solve(String input) {
        final String result1;
        final String result2;

        Map<String, Point> knownPositions = new HashMap<>();
        Set<RuleFrom> rulesFrom = new HashSet<>();
        Set<RuleBetween> rulesBetween = new HashSet<>();

        // Parse input
        input.lines().forEach(line -> {
            String[] s0 = line.split(" is ");
            String item = s0[0];
            String[] desc = s0[1].split("[ ,]");
            if (desc.length == 3 && desc[0].equals("at")) {
                Point point = new Point(Integer.parseInt(desc[1]), Integer.parseInt(desc[2]));
                if (knownPositions.put(item, point) != null) {
                    throw new IllegalArgumentException();
                }
            } else if (desc.length == 4) {
                if (desc[2].equals("from")) {
                    String itemRef = desc[3];
                    Delta delta = new Delta(Integer.parseInt(desc[0]), Integer.parseInt(desc[1]));
                    RuleFrom rule = new RuleFrom(item, itemRef, delta);
                    if (!rulesFrom.add(rule)) {
                        throw new IllegalArgumentException();
                    }
                } else if (desc[0].equals("between") && desc[2].equals("and")) {
                    RuleBetween rule = new RuleBetween(item, desc[1], desc[3]);
                    if (!rulesBetween.add(rule)) {
                        throw new IllegalArgumentException();
                    }
                }
            }
        });

        try (Context ctx = new Context()) {
            Solver solver = ctx.mkSolver();

            // Not all "intermediate" coordinates are integer, need to make Real symbolic constants

            knownPositions.forEach((item, point) -> {
                // itemRef[xy] = point[xy]
                solver.add(ctx.mkEq(
                        ctx.mkRealConst(item + "_x"),
                        ctx.mkInt(point.x)
                ));
                solver.add(ctx.mkEq(
                        ctx.mkRealConst(item + "_y"),
                        ctx.mkInt(point.y)
                ));
            });

            rulesFrom.forEach(rule -> {
                // itemRef[xy] + delta[xy] = item[xy]
                solver.add(ctx.mkEq(
                        ctx.mkAdd(ctx.mkRealConst(rule.itemRef + "_x"), ctx.mkInt(rule.delta.dx)),
                        ctx.mkRealConst(rule.item + "_x")
                ));
                solver.add(ctx.mkEq(
                        ctx.mkAdd(ctx.mkRealConst(rule.itemRef + "_y"), ctx.mkInt(rule.delta.dy)),
                        ctx.mkRealConst(rule.item + "_y")
                ));
            });

            rulesBetween.forEach(rule -> {
                // item[xy] * 2 = itemRef1[xy] + itemRef2[xy]
                solver.add(ctx.mkEq(
                        ctx.mkMul(ctx.mkRealConst(rule.item + "_x"), ctx.mkInt(2)),
                        ctx.mkAdd(ctx.mkRealConst(rule.itemRef1 + "_x"), ctx.mkRealConst(rule.itemRef2 + "_x"))
                ));
                solver.add(ctx.mkEq(
                        ctx.mkMul(ctx.mkRealConst(rule.item + "_y"), ctx.mkInt(2)),
                        ctx.mkAdd(ctx.mkRealConst(rule.itemRef1 + "_y"), ctx.mkRealConst(rule.itemRef2 + "_y"))
                ));
            });

            if (solver.check() != Status.SATISFIABLE) {
                throw new IllegalStateException("Unable to solve");
            }

            Model model = solver.getModel();

            result1 = String.format(
                    "%d,%d",
                    extractIntValue(model, ctx.mkRealConst("SHOVEL_x")),
                    extractIntValue(model, ctx.mkRealConst("SHOVEL_y"))
            );
            result2 = input.equals(TEST.input()) ? "none" : String.format(
                    "%d,%d",
                    extractIntValue(model, ctx.mkRealConst("X_x")),
                    extractIntValue(model, ctx.mkRealConst("X_y"))
            );
        }
        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        try (Context ctx = new Context()) {
            ctx.mkSimpleSolver(); // Warmup
        }
        Helpers.runTask(TEST, Day_07::solve, false);
        Helpers.runTask(MAIN, Day_07::solve, false);
    }
}
