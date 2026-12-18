package util;

public record Cell(int row, int col) {

    public Cell applyDirection (Direction dir) {
        return switch (dir) {
            case U -> new Cell(this.row - 1, this.col);
            case L -> new Cell(this.row, this.col - 1);
            case D -> new Cell(this.row + 1, this.col);
            case R -> new Cell(this.row, this.col + 1);
        };
    }

    @SuppressWarnings("ConstantValue")
    public Direction directionTo(Cell cellTo) {
        int dRow = cellTo.row() - this.row;
        int dCol = cellTo.col() - this.col;
        if (dRow < -1 || dRow > 1 || dCol < -1 || dCol > 1) {
            return null;
        }
        boolean strictlyOneNoZero = (dRow != 0) ^ (dCol != 0);
        if (!strictlyOneNoZero) {
            return null;
        }
        if (dRow > 0) { return Direction.D; }
        if (dRow < 0) { return Direction.U; }
        if (dCol > 0) { return Direction.R; }
        if (dCol < 0) { return Direction.L; }
        throw new IllegalStateException();
    }
}
