package api;

public enum PieceType
{
    None(0),   // 0
    Pawn(1),   // 1
    Knight(2), // 2
    Bishop(3), // 3
    Rook(4),   // 4
    Queen(5),  // 5
    King(6);    // 6

    private final int index;
    PieceType(int index) {
        this.index = index;
    }

    public int index() {
        return this.index;
    }

    public static PieceType FromIndex(int index) {
        return switch (index) {
            case 1 -> Pawn;
            case 2 -> Knight;
            case 3 -> Bishop;
            case 4 -> Rook;
            case 5 -> Queen;
            case 6 -> King;
            default -> None;
        };
    }
}
