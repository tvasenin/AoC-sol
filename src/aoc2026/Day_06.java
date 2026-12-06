package aoc2026;

import org.jgrapht.Graph;
import org.jgrapht.Graphs;
import org.jgrapht.alg.interfaces.ShortestPathAlgorithm;
import org.jgrapht.alg.shortestpath.BFSShortestPath;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.SimpleGraph;
import util.Cell;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Day_06 {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/06-test.txt"), "6", "12,22");
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/06-main.txt"), "849", "35,39");


    private static final List<Cell> TARGET_TEST = List.of(new Cell(11, 20), new Cell(10, 22), new Cell(12, 20));
    private static final List<Cell> TARGET_MAIN = List.of(new Cell(47, 30), new Cell(29, 59), new Cell(56, 35));

    private static Graph<String, DefaultEdge> parseGraph(String input) {
        Graph<String, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
        input.lines().forEach(line -> {
            String[] s0 = line.split("-");
            String src = s0[0];
            graph.addVertex(src);
            Arrays.stream(s0[1].split(","))
                    .forEach(dst -> {
                        if (!graph.containsVertex(dst)) {
                            graph.addVertex(dst);
                        }
                        graph.addEdge(src, dst);
                    });
        });
        return graph;
    }

    private static List<String> getPathBetweenSomePairOfAdjacentCorners(Graph<String, DefaultEdge> gridGraph) {
        List<String> corners = gridGraph.vertexSet().stream().filter(v -> gridGraph.degreeOf(v) == 2).toList();
        assert(corners.size() == 4);

        int numNodes = gridGraph.vertexSet().size();
        int gridSize = (int) Math.sqrt(numNodes);
        assert(numNodes == gridSize * gridSize);

        String corner = corners.getFirst();
        BFSShortestPath<String, DefaultEdge> bfsAlg = new BFSShortestPath<>(gridGraph);
        ShortestPathAlgorithm.SingleSourcePaths<String, DefaultEdge> pathsFromCorner = bfsAlg.getPaths(corner);

        String adjacentCorner = corners.subList(1, 4).stream()
                .filter(v -> pathsFromCorner.getWeight(v) == (double) (gridSize - 1))
                .findFirst()
                .orElseThrow();

        List<String> path = pathsFromCorner.getPath(adjacentCorner).getVertexList();
        assert path.size() == gridSize;
        return path;
    }

    private static List<String> removeAndGetNextRow(Graph<String, DefaultEdge> grid, List<String> oldRow) {
        if (grid.vertexSet().size() == oldRow.size()) {
            oldRow.forEach(grid::removeVertex);
            return null;
        }
        List<String> newRow = new ArrayList<>(oldRow.size());
        for (int i = 1; i < oldRow.size(); i++) {
            grid.removeEdge(oldRow.get(i-1), oldRow.get(i));
        }
        for (String oldVertex : oldRow) {
            List<String> neighbors = Graphs.neighborListOf(grid, oldVertex);
            if (neighbors.size() != 1) {
                throw new IllegalArgumentException();
            }
            newRow.add(neighbors.getFirst());
            grid.removeVertex(oldVertex);
        }
        return newRow;
    }

    private static int[][] makeGrid(String input) {
        Graph<String, DefaultEdge> gridGraph = parseGraph(input);
        assert(!gridGraph.vertexSet().isEmpty());

        List<String> rowList = getPathBetweenSomePairOfAdjacentCorners(gridGraph);

        int len = rowList.size();
        int[][] grid = new int[len][len];

        for (int rowIdx = 0; rowIdx < len; rowIdx++) {
            assert rowList != null;
            grid[rowIdx] = rowList.stream().mapToInt(Integer::parseInt).toArray();
            rowList = removeAndGetNextRow(gridGraph, rowList);
        }
        return grid;
    }

    private static Cell[] scanCells(int[][] grid, int[] ids) {
        Cell[] cells = new Cell[ids.length];
        int len = grid.length;
        for (int r = 0; r < len; r++) {
            int[] row = grid[r];
            for (int c = 0; c < len; c++) {
                for (int i = 0; i < ids.length; i++) {
                    if (row[c] == ids[i]) {
                        cells[i] = new Cell(r, c);
                    }
                }
            }
        }
        return cells;
    }

    private static long getCrossProduct(Cell c1, Cell c2, Cell c3) {
        return getCrossProduct(c1.row(), c1.col(), c2.row(), c2.col(), c3.row(), c3.col());
    }

    private static long getCrossProduct(int x1, int y1, int x2, int y2, int x3, int y3) {
        return (long) (x2 - x1) * (y3 - y1) - (long) (y2 - x1) * (x3 - x1);
    }

    private static Cell transpose(Cell cell) {
        return new Cell(cell.col(), cell.row());
    }

    private static Cell rotate90CCW(Cell cell, int len) {
        return new Cell(len - cell.col(), cell.row());
    }

    private static Cell rotate90CW(Cell cell, int len) {
        return new Cell(cell.col(), len - cell.row());
    }

    private static Cell rotate180(Cell cell, int len) {
        return new Cell(len - cell.row(), len - cell.col());
    }

    private static Cell solve2(int[][] grid, List<Cell> basisRef, int id) {
        Cell[] cells = scanCells(grid, new int[] {1, 2, 3, id});

        // Transpose if needed
        long cross1 = getCrossProduct(basisRef.get(0), basisRef.get(1), basisRef.get(2));
        long cross2 = getCrossProduct(cells[0], cells[1], cells[2]);
        if (cross1 != cross2) {
            for (int i = 0; i < cells.length; i++) {
                cells[i] = transpose(cells[i]);
            }
        }

        // Rotate if needed
        Cell basis0 = basisRef.get(0);
        Cell basis1 = basisRef.get(1);

        int vecBasisX = basis1.row() - basis0.row();
        int vecBasisY = basis1.col() - basis0.col();

        int vecX = cells[1].row() - cells[0].row();
        int vecY = cells[1].col() - cells[0].col();

        long cross = getCrossProduct(0, 0, vecX, vecY, vecBasisX, vecBasisY);
        int side = cells.length - 1;
        if (cross > 0) {
            for (int i = 0; i < cells.length; i++) { // Rotate 90 CCW
                cells[i] = rotate90CCW(cells[i], side);
            }
        } else if (cross < 0) {
            for (int i = 0; i < cells.length; i++) { // Rotate 90 CW
                cells[i] = rotate90CW(cells[i], side);
            }
        } else if (vecBasisX != vecX) { // Rotate 180
            for (int i = 0; i < cells.length; i++) {
                cells[i] = rotate180(cells[i], side);
            }
        }

        Cell cell0 = cells[0];
        Cell cellTarget = cells[3];

        // Shift target cell
        Cell cellRef0 = basisRef.getFirst();
        int shiftRow = cellRef0.row() - cell0.row();
        int shiftCol = cellRef0.col() - cell0.col();
        return new Cell(cellTarget.row() + shiftRow, cellTarget.col() + shiftCol);
    }

    public static TaskSolution solve(String input) {
        int[][] grid = makeGrid(input);

        int len = grid.length;
        assert (len % 2 == 1);
        int idxMid = len / 2;

        String result1 = Long.toString(grid[idxMid][idxMid]);

        boolean isTest = !input.equals(MAIN.input());
        Cell cell = solve2(grid, isTest ? TARGET_TEST : TARGET_MAIN, isTest ? 7 : 2026);

        String result2 = cell.row() + "," + cell.col();

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        new DefaultDirectedGraph<>(DefaultEdge.class); // Warmup
        Helpers.runTask(TEST, Day_06::solve, false);
        Helpers.runTask(MAIN, Day_06::solve, false);
    }
}
