package aoc2026;

import one.util.streamex.StreamEx;
import org.apache.commons.collections4.BidiMap;
import org.apache.commons.collections4.bidimap.DualHashBidiMap;
import org.apache.commons.collections4.bidimap.UnmodifiableBidiMap;
import org.apache.commons.lang3.StringUtils;
import org.jgrapht.Graph;
import org.jgrapht.Graphs;
import org.jgrapht.ListenableGraph;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.alg.util.UnorderedPair;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DefaultListenableGraph;
import org.jgrapht.graph.SimpleGraph;
import util.Cell;
import util.CharField;
import util.Direction;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class Day_09_Cheat {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/09-test.txt"), 1853455, 2663193);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/09-main.txt"), 8068587192L, 8723706570L);


    private static final BidiMap<Character, UnorderedPair<Direction, Direction>> SHAPE_DIRS;
    static {
        BidiMap<Character, UnorderedPair<Direction, Direction>> foo = new DualHashBidiMap<>();
        foo.put('└', UnorderedPair.of(Direction.U, Direction.R));
        foo.put('┘', UnorderedPair.of(Direction.U, Direction.L));
        foo.put('┐', UnorderedPair.of(Direction.D, Direction.L));
        foo.put('┌', UnorderedPair.of(Direction.D, Direction.R));
        foo.put('│', UnorderedPair.of(Direction.U, Direction.D));
        foo.put('─', UnorderedPair.of(Direction.L, Direction.R));
        SHAPE_DIRS = UnmodifiableBidiMap.unmodifiableBidiMap(foo);
    }

    private static List<Direction> getShapeDirList(char c) {
        UnorderedPair<Direction, Direction> pair = SHAPE_DIRS.get(c);
        return pair == null ? null : List.of(pair.getFirst(), pair.getSecond());
    }

    private static boolean isConnected(Direction dir, char c) {
        return SHAPE_DIRS.get(c).hasElement(dir.reverse());
    }

    private static char getFill(Direction dir1, Direction dir2) {
        return SHAPE_DIRS.getKey(UnorderedPair.of(dir1, dir2));
    }

    private static char getFill(Cell cell, Cell neighbor1, Cell neighbor2) {
        Direction dir1 = cell.directionTo(neighbor1);
        Direction dir2 = cell.directionTo(neighbor2);
        return getFill(dir1, dir2);
    }

    private static List<Character> getLegalFills(CharField field, Cell cell) {
        List<Direction> knownDirs = new ArrayList<>();
        List<Direction> potentialDirs = new ArrayList<>();
        for (Direction dir : Direction.values()) {
            char c = field.get(cell.applyDirection(dir)); {
                if (c == '.') {
                    potentialDirs.add(dir);
                } else if (c != '#') {
                    if (isConnected(dir, c)) {
                        knownDirs.add(dir);
                    }
                }
            }
        }

        return switch (knownDirs.size()) {
            case 0 -> StreamEx.ofPairs(potentialDirs, Day_09_Cheat::getFill).toList();
            case 1 -> potentialDirs.stream()
                    .map(dir2 -> getFill(knownDirs.getFirst(), dir2))
                    .toList();
            case 2 -> List.of(getFill(knownDirs.getFirst(), knownDirs.getLast()));
            default -> throw new IllegalStateException("Unexpected value: " + knownDirs.size());
        };
    }

    private static Set<Direction> getLegalDirs(CharField field, Cell cell) {
        Set<Direction> dirs = new HashSet<>();
        for (Direction dir : Direction.values()) {
            Cell nextCell = cell.applyDirection(dir);
            char c = field.get(nextCell);
            if (c == '.') {
                dirs.add(dir);
            } else if (c != '#') {
                if (isConnected(dir, c)) {
                    dirs.add(dir);
                }
            }
        }
        return dirs;
    }

    public static long getCost(CharField field) {
        long cost = 0;
        for (int row = 0; row < field.numRows; row++) {
            for (int col = 0; col < field.numCols; col++) {
                char c = field.get(row, col);
                int elementCost = switch (c) {
                    case '│' -> 2;
                    case '─' -> 3;
                    case '┌' -> 5;
                    case '┐' -> 7;
                    case '└' -> 11;
                    case '┘' -> 13;
                    default -> 0;
                };
                long factorCost = 1 + (row - 1) + ((col - 1) * 1000L);
                cost += elementCost * factorCost;
            }
        }
        return cost;
    }

    private static void resolve1(CharField field) {
        List<Cell> cells = field.findAllCells('.');
        int oldLength = 0;
        while (oldLength != cells.size()) {
            oldLength = cells.size();
            Iterator<Cell> iter = cells.iterator();
            while (iter.hasNext()) {
                Cell cell = iter.next();
                List<Character> fills = getLegalFills(field, cell);
                if (fills.size() == 1) {
                    field.set(cell, fills.getFirst());
                    iter.remove();
                }
            }
        }
    }

    private static void resolve2(CharField field) {
        Graph<Cell, DefaultEdge> graphFull = getGraph(field);

        // Make a copy with only the known edges
        ListenableGraph<Cell, DefaultEdge> graphKnown = new DefaultListenableGraph<>(getGraphKnown(field));

        ConnectivityInspector<Cell, DefaultEdge> inspector = new ConnectivityInspector<>(graphKnown);
        graphKnown.addGraphListener(inspector);

        List<Set<Cell>> connectedSets = inspector.connectedSets(); // Backed by the real graph

        // Apply endpoint heuristics
        boolean changed;
        do {
            changed = false;
            List<DefaultEdge> edgesToKill = new ArrayList<>();
            if (connectedSets.size() != 1) {
                for (Set<Cell> connectedSet : connectedSets) {
                    if (connectedSet.size() == 1) {
                        continue;
                    }
                    List<Cell> ends = connectedSet.stream().filter(cell -> graphKnown.degreeOf(cell) == 1).toList();
                    if (ends.size() != 2) {
                        throw new IllegalStateException();
                    }
                    DefaultEdge edge = graphFull.getEdge(ends.getFirst(), ends.getLast());
                    if (edge != null) {
                        edgesToKill.add(edge);
                        changed = true;
                    }
                }
            }
            edgesToKill.forEach(edge -> {
                Cell cell1 = graphFull.getEdgeSource(edge);
                Cell cell2 = graphFull.getEdgeTarget(edge);
                graphFull.removeEdge(cell1, cell2);
            });
            for (Cell cell : field.findAllCells('.')) {
                if (graphFull.degreeOf(cell) == 2) {
                    List<Cell> cellNeighborsFull = Graphs.neighborListOf(graphFull, cell);
                    cellNeighborsFull.forEach(neighbor -> graphKnown.addEdge(cell, neighbor));
                    char c = getFill(cell, cellNeighborsFull.getFirst(), cellNeighborsFull.getLast());
                    field.set(cell, c);
                    changed = true;
                } else {
                    List<Cell> cellNeighborsKnown = Graphs.neighborListOf(graphKnown, cell);
                    if (cellNeighborsKnown.size() == 2) {
                        // Remove extra edged from full graph
                        for (DefaultEdge edge : List.copyOf(graphFull.edgesOf(cell))) {
                            if (!cellNeighborsKnown.contains(Graphs.getOppositeVertex(graphKnown, edge, cell))) {
                                graphFull.removeEdge(edge);
                            }
                        }
                        char c = getFill(cell, cellNeighborsKnown.getFirst(), cellNeighborsKnown.getLast());
                        field.set(cell, c);
                        changed = true;
                    }
                }
            }
        } while (changed);

        if (!field.findAllCells('.').isEmpty()) {
            throw new IllegalStateException("Task not solved, need more heuristics");
        }
    }

    public static Graph<Cell, DefaultEdge> getGraph(CharField field) {
        Graph<Cell, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
        List<Cell> cells = field.findAllCellsNotContaining('#');
        for (Cell cell : cells) {
            graph.addVertex(cell);
            char shape = field.get(cell);
            List<Direction> dirs = getShapeDirList(shape);
            if (dirs == null) {
                dirs = getLegalDirs(field, cell).stream().toList();
            }
            for (Direction dir : dirs) {
                Cell nextCell = cell.applyDirection(dir);
                graph.addVertex(nextCell);
                graph.addEdge(cell, nextCell);
            }
        }
        return graph;
    }

    public static Graph<Cell, DefaultEdge> getGraphKnown(CharField field) {
        Graph<Cell, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
        List<Cell> cells = field.findAllCellsNotContaining('#');
        for (Cell cell : cells) {
            graph.addVertex(cell);
            List<Direction> dirs = getShapeDirList(field.get(cell));
            if (dirs != null) {
                for (Direction dir : dirs) {
                    Cell nextCell = cell.applyDirection(dir);
                    graph.addVertex(nextCell);
                    graph.addEdge(cell, nextCell);
                }
            }
        }
        return graph;
    }

    public static TaskSolution solve(String input) {
        String fancyInput = StringUtils.replaceChars(input, "|-LJ7F", "│─└┘┐┌");

        CharField fieldOrig = CharField.of(fancyInput);
        CharField field = fieldOrig.pad(1, '#');

        resolve1(field);
        long result1 = getCost(field);

        resolve2(field);
        long result2 = getCost(field);

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        solve(TEST.input()); // Warmups
        Helpers.runTask(TEST, Day_09_Cheat::solve, false);
        Helpers.runTask(MAIN, Day_09_Cheat::solve, false);
    }
}
