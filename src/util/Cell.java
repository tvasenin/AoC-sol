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
}
