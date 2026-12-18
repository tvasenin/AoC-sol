package aoc2026;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongPriorityQueue;
import org.eclipse.collections.api.block.HashingStrategy;
import org.eclipse.collections.api.factory.primitive.LongSets;
import org.eclipse.collections.api.set.MutableSet;
import org.eclipse.collections.api.set.primitive.MutableLongSet;
import org.eclipse.collections.impl.factory.HashingStrategySets;
import util.CharFieldLinear;
import util.Direction;
import util.Helpers;
import util.Resources;
import util.TaskData;
import util.TaskSolution;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

public class Day_10_Cheat {

    private static final TaskData TEST = new TaskData(Resources.getResourceAsString("aoc2026/10-test.txt"), 48384, 11424);
    private static final TaskData MAIN = new TaskData(Resources.getResourceAsString("aoc2026/10-main.txt"), 57388498944L, 1097652175L);


    private static final HashingStrategy<int[]> INT_ARRAY_STRATEGY = new HashingStrategy<>() {
        @Override
        public int computeHashCode(int[] object) {
            return Arrays.hashCode(object);
        }

        @Override
        public boolean equals(int[] object1, int[] object2) {
            return Arrays.equals(object1, object2);
        }
    };

    private static int getMask(int numBits) {
        return (1 << numBits) - 1;
    }

    private static class KeyToLongPacker {

        private final KeyProcessor proc;

        private final int numBits;
        private final int len;
        private final int mask;

        public KeyToLongPacker(int len, KeyProcessor proc) {
            int numBits = proc.getNumBitsProcessed();
            if (!supports(numBits, len)) {
                throw new IllegalArgumentException();
            }
            this.proc = proc;
            this.numBits = numBits;
            this.len = len;
            this.mask = getMask(numBits);
        }

        public static boolean supports(int numBits, int lenKey) {
            return !(numBits * lenKey > Long.SIZE);
        }

        public long pack(int[] unpackedKey) {
            assert unpackedKey.length == len;

            // Pack
            long val = 0;
            int idxKey = 0;
            while (idxKey < unpackedKey.length) {
                val <<= numBits;
                int raw = unpackedKey[idxKey++];
                int preprocessed = proc.preprocess(raw);
                val |= preprocessed & mask;
            }
            return val;
        }

        public void unpack(long packedKey, int[] keyOut) {
            assert keyOut.length == len;

            // Unpack
            int idxKey = keyOut.length - 1;
            while (idxKey >= 0) {
                int raw = ((int) packedKey) & mask;
                int postprocessed = proc.postprocess(raw, idxKey);
                keyOut[idxKey--] = postprocessed;
                packedKey >>= numBits;
            }
        }
    }

    private static class RoomsKeyIntArrayPacker {

        private final KeyProcessor proc;

        private final int numBits;
        private final int lenKey;
        private final int numKeysPerValElement;
        private final int lenVal;
        private final int mask;

        public RoomsKeyIntArrayPacker(int lenKey, KeyProcessor proc) {
            this.lenKey = lenKey;
            this.proc = proc;
            this.numBits = proc.getNumBitsProcessed();
            this.numKeysPerValElement = Integer.SIZE / numBits; // Stream packing/unpacking is currently not supported
            this.lenVal = Math.ceilDiv(lenKey, numKeysPerValElement);
            this.mask = (1 << numBits) - 1;
        }

        public int[] pack(int[] key) {
            assert key.length == lenKey;

            // Pack
            int[] val = new int[lenVal];
            int idxVal = 0;
            int idxKey = 0;
            while (idxVal < val.length) {
                int valTmp = 0;
                for (int i = 0; i < numKeysPerValElement; i++) {
                    if (idxKey == lenKey) {
                        break;
                    }
                    valTmp <<= numBits;
                    int raw = key[idxKey++];
                    int preprocessed = proc.preprocess(raw);
                    valTmp |= preprocessed & mask;
                }
                val[idxVal++] = valTmp;
            }
            return val;
        }

        public void unpack(int[] val, int[] keyOut) {
            assert val.length == lenVal;
            assert keyOut.length == lenKey;

            // Unpack
            int idxVal = val.length - 1;
            int idxKey = keyOut.length - 1;
            int idxTmp = (idxKey) % numKeysPerValElement;
            int valTmp = val[idxVal--];
            while (idxKey >= 0) {
                int raw = valTmp & mask;
                int postprocessed = proc.postprocess(raw, idxKey);
                keyOut[idxKey--] = postprocessed;
                if (idxTmp == 0 && idxVal >= 0) {
                    idxTmp = numKeysPerValElement - 1;
                    valTmp = val[idxVal--];
                } else {
                    idxTmp--;
                    valTmp >>= numBits;
                }
            }
        }
    }

    private interface KeyProcessor {
        int getNumBitsProcessed();

        int preprocess(int key);

        int postprocess(int val, int roomIdx);
    }

    private record DummyKeyProcessor(int numBits) implements KeyProcessor {

        @Override
            public int getNumBitsProcessed() {
                return numBits;
            }

            @Override
            public int preprocess(int key) {
                return key;
            }

        @Override
            public int postprocess(int val, int roomIdx) {
                return val;
            }
        }

    private static class RoomsKeyProcessor implements KeyProcessor {
        private final int stride;
        private final int bits;
        private final int roomPeriodStride;

        public RoomsKeyProcessor(int numRooms, int numRows, int numCols) {
            this.stride = numCols;
            this.roomPeriodStride = ((numCols - 1) / numRooms);
            if ((numCols - 1) % numRooms != 0) {
                throw new IllegalArgumentException();
            }
            int numRoomInnerRows = numRows - 2;
            bits = getNumBits(numRoomInnerRows * roomPeriodStride);
        }

        @Override
        public int getNumBitsProcessed() {
            return bits;
        }

        @Override
        public int preprocess(int key) {
            int mainRow = key / stride;
            int mainCol = key % stride;
            int innerRow = mainRow - 1;
            int innerCol = (mainCol % roomPeriodStride) - 1;
            return innerRow * roomPeriodStride + innerCol;
        }
        @Override
        public int postprocess(int val, int roomIdx) {
            int row = val / roomPeriodStride;
            int col = val % roomPeriodStride;
            int mainRow = row + 1;
            int mainCol = col + 1 + (roomIdx * roomPeriodStride);
            return mainRow * stride + mainCol;
        }
    }

    private static long solve1(CharFieldLinear field) {
        int sumMoves = 0;
        for (int startCellIdx : field.findAllCellIndices('@').stream().toArray()) {
            int endCellIdx = -1;
            int[] weights = new int[field.field.length];
            Arrays.fill(weights, Integer.MAX_VALUE);
            weights[startCellIdx] = 0;
            Queue<Integer> queue = new ArrayDeque<>();
            queue.add(startCellIdx);
            while (!queue.isEmpty()) {
                int curCellIdx = queue.remove();
                if (field.get(curCellIdx) == 'S') {
                    endCellIdx = curCellIdx;
                }
                for (Direction dir : Direction.values()) {
                    int nextCellIdx = field.getNextCellIdxNoCheck(curCellIdx, dir);
                    if (field.get(nextCellIdx) != '#') {
                        int newNextWeight = weights[curCellIdx] + 1;
                        int oldNextWeight = weights[nextCellIdx];
                        if (oldNextWeight > newNextWeight) {
                            weights[nextCellIdx] = newNextWeight;
                            queue.add(nextCellIdx);
                        }
                    }
                }
            }
            assert endCellIdx != -1;
            sumMoves += weights[endCellIdx];
        }
        return sumMoves;
    }

    private static boolean applyMove(int[] curCells, int[] nextCellsOut, CharFieldLinear field, Direction dir) {
        boolean changed = false;
        for (int i = 0; i < curCells.length; i++) {
            int curCell = curCells[i];
            int nextCell = field.getNextCellIdxNoCheck(curCell, dir);
            if (field.get(nextCell) != '#') {
                changed = true;
            } else {
                nextCell = curCell;
            }
            nextCellsOut[i] = nextCell;
        }
        return changed;
    }

    private static long solveFastToLongPacker(CharFieldLinear field, int[] startCells, int[] endCells,
                                              KeyProcessor proc) {

        KeyToLongPacker keyPacker = new KeyToLongPacker(startCells.length, proc);
        long startCellsKey = keyPacker.pack(startCells);
        long endCellsKey = keyPacker.pack(endCells);
        if (startCellsKey == endCellsKey) {
            return 0;
        }

        // Reuse arrays for all operations
        int[] curCells = new int[startCells.length];
        int[] nextCells = new int[curCells.length];

        MutableLongSet weights = LongSets.mutable.empty();
        weights.add(startCellsKey);
        LongPriorityQueue queue = new LongArrayFIFOQueue();
        queue.enqueue(startCellsKey);

        int newNextWeight = 0;
        int numAddedAfterBump = 1;

        while (!queue.isEmpty()) {
            if (queue.size() == numAddedAfterBump) {
                numAddedAfterBump = 0;
                newNextWeight++;
            }
            long curCellsKey = queue.dequeueLong();
            keyPacker.unpack(curCellsKey, curCells);
            for (Direction dir : Direction.values()) {
                boolean changed = applyMove(curCells, nextCells, field, dir);
                if (changed) {
                    long nextCellsKey = keyPacker.pack(nextCells);
                    boolean updated = weights.add(nextCellsKey); // BFS allows us to not store weights
                    if (updated) {
                        queue.enqueue(nextCellsKey);
                        numAddedAfterBump++;
                        if (nextCellsKey == endCellsKey) {
                            return newNextWeight;
                        }
                    }
                }
            }
        }
        throw new IllegalStateException();
    }

    private static long solveFastIntArrayPacker(CharFieldLinear field, int[] startCells, int[] endCells,
                                                KeyProcessor proc) {

        RoomsKeyIntArrayPacker packer = new RoomsKeyIntArrayPacker(startCells.length, proc);

        int[] startCellsKey = packer.pack(startCells);
        int[] endCellsKey = packer.pack(endCells);
        if (Arrays.equals(startCellsKey, endCellsKey)) {
            return 0;
        }

        // Reuse arrays for all operations
        int[] curCells = new int[startCells.length];
        int[] nextCells = new int[curCells.length];

        MutableSet<int[]> weights = HashingStrategySets.mutable.of(INT_ARRAY_STRATEGY);
        weights.add(startCellsKey);
        Queue<int[]> queue = new ArrayDeque<>();
        queue.add(startCellsKey);

        int newNextWeight = 0;
        int numAddedAfterBump = 1;

        while (!queue.isEmpty()) {
            if (queue.size() == numAddedAfterBump) {
                numAddedAfterBump = 0;
                newNextWeight++;
            }
            int[] curCellsKey = queue.remove();
            packer.unpack(curCellsKey, curCells);
            for (Direction dir : Direction.values()) {
                boolean changed = applyMove(curCells, nextCells, field, dir);
                if (changed) {
                    int[] nextCellsKey = packer.pack(nextCells);
                    if (nextCellsKey == nextCells) { // Need an immutable key
                        nextCellsKey = Arrays.copyOf(nextCells, nextCells.length);
                    }
                    boolean updated = weights.add(nextCellsKey); // BFS allows us to not store weights
                    if (updated) {
                        queue.add(nextCellsKey);
                        numAddedAfterBump++;
                    }
                    if (Arrays.equals(nextCellsKey, endCellsKey)) {
                        return newNextWeight;
                    }
                }
            }
        }
        throw new IllegalStateException();
    }

    public static int getNumBits(int numPositions) {
        if (numPositions <= 0) {
            throw new IllegalArgumentException();
        }
        return Integer.SIZE - Integer.numberOfLeadingZeros(numPositions - 1);
    }

    private static long solve2(CharFieldLinear field) {
        // The whole solution is highly input-specific!
        int[] startCells = field.findAllCellIndices('@').stream().toArray();
        int[] endCells = field.findAllCellIndices('S').stream().toArray();
        assert startCells.length == endCells.length;

        // Choose packer
        int keyLen = startCells.length;
        int numBits = getNumBits(field.field.length);

        KeyProcessor proc = new RoomsKeyProcessor(keyLen, field.getNumRows(), field.getNumCols());
        if (proc.getNumBitsProcessed() == numBits || KeyToLongPacker.supports(numBits, keyLen)) {
            proc = new DummyKeyProcessor(numBits);
        }

        if (KeyToLongPacker.supports(proc.getNumBitsProcessed(), keyLen)) {
            return solveFastToLongPacker(field, startCells, endCells, proc);
        }

        return solveFastIntArrayPacker(field, startCells, endCells, proc);
    }

    public static TaskSolution solve(String input) {
        List<CharFieldLinear> regions = Arrays.stream(input.split("\n\n")).map(CharFieldLinear::of).toList();
        long result1 = regions.stream()
                .map(Day_10_Cheat::solve1)
                .reduce(1L, (res, cost) -> res * cost);

        long result2 = regions.stream()
                .map(Day_10_Cheat::solve2)
                .reduce(1L, (res, cost) -> res * cost);

        return TaskSolution.of(result1, result2);
    }

    public static void main(String[] args) {
        // Warmup
        LongSets.mutable.empty();
        new LongArrayFIFOQueue();
        HashingStrategySets.mutable.of(INT_ARRAY_STRATEGY);
        solve(TEST.input());

        Helpers.runTask(TEST, Day_10_Cheat::solve, false);
        Helpers.runTask(MAIN, Day_10_Cheat::solve, false);
    }
}
