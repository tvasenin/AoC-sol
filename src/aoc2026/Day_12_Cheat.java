package aoc2026;

import one.util.streamex.EntryStream;
import one.util.streamex.StreamEx;
import org.jgrapht.Graph;
import org.jgrapht.GraphPath;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.SimpleDirectedGraph;
import org.jgrapht.graph.SimpleGraph;
import util.Cell;
import util.CharField;
import util.Direction;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class Day_12_Cheat {

    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/12-main.txt"), "907931040455146", "SKIP");

    private static final boolean DEBUG = false;


    private static final int NUM_RECURSIVE_EXPANSIONS = 8;
    private static final char WALL = '█';

    private record PathEnds(Direction dirA, Direction dirB) {

        // Sort in constructor
        private PathEnds(Direction dirA, Direction dirB) {
            int cmp = dirA.compareTo(dirB);
            this.dirA = cmp < 0 ? dirA : dirB;
            this.dirB = cmp < 0 ? dirB : dirA;
        }

        private static PathEnds of(Direction dir, Direction otherDir) {
            return new PathEnds(dir, otherDir);
        }
    }

    private record MetaPathNode(char name, PathEnds dirPair) { }

    private static class EdgeWithDirection extends DefaultEdge {
        private final Direction dir;

        public EdgeWithDirection(Direction dir) {
            this.dir = dir;
        }

        public Direction getDir() {
            return dir;
        }

        @Override
        public String toString() {
            return "(" + getSource() + " : " + getTarget() + " : " + dir + ")";
        }
    }

    private static final Map<Direction, Cell> BORDER_CELLS = Map.of(
            Direction.U, new Cell(0, 9),
            Direction.L, new Cell(9, 0),
            Direction.D, new Cell(18, 9),
            Direction.R, new Cell(9, 18)
    );

    private static boolean reduceRoom(CharField field) {
        List<Cell> emptyCells = field.findAllCellsNotContaining(WALL);
        boolean changedOut = false;
        boolean changed;
        do {
            changed = false;
            Iterator<Cell> iter = emptyCells.iterator();
            while (iter.hasNext()) {
                Cell cell = iter.next();
                long count = field.getNeighborValuesStream(cell.row(), cell.col(), true)
                        .filter(c -> c == WALL)
                        .count();
                if (count == 3) {
                    field.set(cell, WALL);
                    iter.remove();
                    changed = true;
                    changedOut = true;
                }
            }
        } while (changed);
        return changedOut;
    }

    private static void reduceMeta(CharField fieldRecursive, Map<Character, List<Direction>> connections) {
        boolean changed;
        do {
            changed = reduceRoom(fieldRecursive);
            for (int row = 0; row < fieldRecursive.numRows; row++) {
                for (int col = 0; col < fieldRecursive.numCols; col++) {
                    Cell cell = new Cell(row, col);
                    char curChar = fieldRecursive.get(row, col);
                    if (curChar == WALL) {
                        continue;
                    }
                    int numConnections = 0;
                    for (Direction dir : connections.get(curChar)) {
                        Cell nextCell = cell.applyDirection(dir);
                        if (!fieldRecursive.isWithinField(nextCell)) {
                            numConnections++;
                            continue;
                        }
                        char nextChar = fieldRecursive.get(nextCell);
                        if (nextChar != WALL) {
                            Direction dirReverse = dir.reverse();
                            if (connections.get(nextChar).contains(dirReverse)) {
                                numConnections++;
                            }
                        }
                    }
                    if (numConnections <= 1) {
                        fieldRecursive.set(cell, WALL);
                        changed = true;
                    }
                }
            }
        } while (changed);
    }

    private static Graph<Cell, EdgeWithDirection> getGraphMeta(CharField field,
                                                               Map<Character, List<Direction>> connections) {
        Graph<Cell, EdgeWithDirection> graph = new SimpleDirectedGraph<>(EdgeWithDirection.class);
        List<Cell> cells = field.findAllCellsNotContaining(WALL);
        for (Cell cell : cells) {
            graph.addVertex(cell);
            for (Direction dir : connections.get(field.get(cell))) {
                Cell nextCell = cell.applyDirection(dir);
                graph.addVertex(nextCell);
                graph.addEdge(cell, nextCell, new EdgeWithDirection(dir));
            }
        }
        return graph;
    }

    private static Graph<Cell, DefaultEdge> getGraphMundane(CharField field) {
        Graph<Cell, DefaultEdge> graph =  new SimpleGraph<>(DefaultEdge.class);
        List<Cell> cells = field.findAllCellsNotContaining(WALL);
        for (Cell cell : cells) {
            graph.addVertex(cell);
            for (Direction dir : Direction.values()) {
                Cell nextCell = cell.applyDirection(dir);
                if (field.isWithinField(nextCell) && field.get(nextCell) != WALL) {
                    graph.addVertex(nextCell);
                    graph.addEdge(cell, nextCell);
                }
            }
        }
        return graph;
    }

    private static Map<PathEnds, List<MetaPathNode>> getMetaPaths(
            char name, CharField field, Map<Character, List<Direction>> connections
    ) {
        Graph<Cell, EdgeWithDirection> graph = getGraphMeta(field, connections);
        Map<PathEnds, List<MetaPathNode>> metaPaths = new HashMap<>();
        DijkstraShortestPath<Cell, EdgeWithDirection> shortestPath = new DijkstraShortestPath<>(graph);
        EntryStream.ofPairs(connections.get(name))
                .forKeyValue((dir1, dir2) -> {
                    Cell cell1 = BORDER_CELLS.get(dir1);
                    Cell cell2 = BORDER_CELLS.get(dir2);
                    GraphPath<Cell, EdgeWithDirection> path = shortestPath.getPath(cell1, cell2);
                    StreamEx<PathEnds> endsStream = StreamEx.of(path.getEdgeList())
                            .map(EdgeWithDirection::getDir)
                            .prepend(dir1.reverse())
                            .append(dir2)
                            .pairMap((d1, d2) -> PathEnds.of(d1.reverse(), d2));
                    List<MetaPathNode> metaPathNodes = StreamEx.of(path.getVertexList())
                            .zipWith(endsStream, (cell, ends) -> new MetaPathNode(field.get(cell), ends))
                            .toList();
                    metaPaths.put(PathEnds.of(dir1, dir2), metaPathNodes);
                });
        return metaPaths;
    }

    private static Map<PathEnds, Long> getPathLengthsMundane(CharField field) {
        Graph<Cell, DefaultEdge> graph = getGraphMundane(field);
        Map<PathEnds, Long> lengths = new HashMap<>();
        DijkstraShortestPath<Cell, DefaultEdge> shortestPath = new DijkstraShortestPath<>(graph);
        EntryStream.ofPairs(Direction.values())
                .forKeyValue((dir1, dir2) -> {
                    Cell cell1 = BORDER_CELLS.get(dir1);
                    Cell cell2 = BORDER_CELLS.get(dir2);
                    if (graph.containsVertex(cell1) && graph.containsVertex(cell2)) { // Ends still exist after reducing
                        GraphPath<Cell, DefaultEdge> path = shortestPath.getPath(cell1, cell2);
                        if (path != null) {
                            long length = path.getVertexList().size();
                            lengths.put(PathEnds.of(dir1, dir2), length);
                        }
                    }
                });
        return lengths;
    }

    public static TaskSolution solve(String input) {
        input = input.replace('#', WALL);
        Map<Character, CharField> recursive = new HashMap<>();
        Map<Character, CharField> mundane = new HashMap<>();
        Arrays.stream(input.split("\n\n\n"))
                .forEachOrdered(s -> {
                    String[] s0 = s.split("\n\n");
                    char name = s0[0].charAt(6);
                    recursive.put(name, CharField.of(s0[1]));
                    mundane.put(name, CharField.of(s0[2]));
                });

        AtomicBoolean debug = new AtomicBoolean(); // Obfuscate to avoid warnings
        debug.set(DEBUG);

        if (debug.get()) {
            mundane.values().forEach(Day_12_Cheat::reduceRoom); // Optional
        }

        Map<Character, List<Direction>> connections = HashMap.newHashMap(mundane.size());
        Map<MetaPathNode, Long> curLengthsMap = new HashMap<>();
        mundane.forEach((name, field) -> {
            Set<Direction> dirs = new HashSet<>();
            Map<PathEnds, Long> lengths = getPathLengthsMundane(field);
            lengths.forEach((ends, length) -> {
                curLengthsMap.put(new MetaPathNode(name, ends), length);
                dirs.add(ends.dirA);
                dirs.add(ends.dirB);
            });
            connections.put(name, dirs.stream().toList());
        });

        if (debug.get()) {
            recursive.forEach((name, fieldRecursive) -> {
                reduceMeta(fieldRecursive, connections); // Optional
                //noinspection JavaPrintToLogpoint
                System.out.println("Room \"" + name + "\":");
                Helpers.printCharField(recursive.get(name));
                Helpers.printCharField(mundane.get(name));
                System.out.println();
                System.out.println();
            });
        }

        // This is the key idea of the solution
        // SPOILER: In the input, recursive and mundane endpoint path topologies are the same!
        // Enable debug mode to visualize
        Map<Character, Map<PathEnds, List<MetaPathNode>>> metaPathMap = HashMap.newHashMap(recursive.size());
        recursive.forEach((name, field) -> metaPathMap.put(name, getMetaPaths(name, field, connections)));

        Map<MetaPathNode, Long> newLengthsMap = new HashMap<>();

        for (int i = 0; i < NUM_RECURSIVE_EXPANSIONS + 1; i++) {
            // Update lengths for all paths
            curLengthsMap.forEach((node, curLength) -> {
                List<MetaPathNode> metaPath = metaPathMap.get(node.name).get(node.dirPair);
                long newLength = metaPath.stream()
                        .mapToLong(curLengthsMap::get)
                        .sum();
                newLengthsMap.put(node, newLength);
            });
            curLengthsMap.putAll(newLengthsMap);
        }

        long result1 = curLengthsMap.get(new MetaPathNode('T', PathEnds.of(Direction.L, Direction.R))) - 1;

        return TaskSolution.of(String.valueOf(result1), "SKIP");
    }

    public static void main(String[] args) {
        solve(MAIN.input()); // Warmup
        Helpers.runTask(MAIN, Day_12_Cheat::solve, false);
    }
}
