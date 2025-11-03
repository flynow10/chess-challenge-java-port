package framework.chess.board;

public class Move {
    final char moveValue;

    // flags
    public static final int NoFlag = 0b0000;
    public static final int EnPassantCaptureFlag = 0b0001;
    public static final int CastleFlag = 0b0010;
    public static final int PawnTwoUpFlag = 0b0011;

    public static final int PromoteToQueenFlag = 0b0100;
    public static final int PromoteToKnightFlag = 0b0101;
    public static final int PromoteToRookFlag = 0b0110;
    public static final int PromoteToBishopFlag = 0b0111;

    static final char startSquareMask = 0b0000000000111111;
    static final char targetSquareMask = 0b0000111111000000;
    static final char flagMask = 0b1111000000000000;

    public Move() {
        this((char)0);
    }

    public Move(char moveValue) {
        this.moveValue = moveValue;
    }

    public Move(int startSquare, int targetSquare) {
        moveValue = (char)(startSquare | targetSquare << 6);
    }

    public Move(int startSquare, int targetSquare, int flag)
    {
        moveValue = (char)(startSquare | targetSquare << 6 | flag << 12);
    }

    public char Value() {
        return moveValue;
    }

    public boolean IsNull() {
        return moveValue == 0;
    }

    public int StartSquareIndex() { return moveValue & startSquareMask; }
    public int TargetSquareIndex() { return (moveValue & targetSquareMask) >> 6; }
    public boolean IsPromotion() { return MoveFlag() >= PromoteToQueenFlag; }
    public boolean IsEnPassant() { return MoveFlag() == EnPassantCaptureFlag; }
    public int MoveFlag() { return moveValue >> 12; }

    public int PromotionPieceType()
    {
        return switch (MoveFlag()) {
            case PromoteToRookFlag -> PieceHelper.Rook;
            case PromoteToKnightFlag -> PieceHelper.Knight;
            case PromoteToBishopFlag -> PieceHelper.Bishop;
            case PromoteToQueenFlag -> PieceHelper.Queen;
            default -> PieceHelper.None;
        };
    }

    public static Move NullMove() {
        return new Move((char)0);
    }

    public static boolean SameMove(Move a, Move b) {
        return a.moveValue == b.moveValue;
    }

}
