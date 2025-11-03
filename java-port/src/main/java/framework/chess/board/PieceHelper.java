package framework.chess.board;

public class PieceHelper {
    public static final int None = 0;
    public static final int Pawn = 1;
    public static final int Knight = 2;
    public static final int Bishop = 3;
    public static final int Rook = 4;
    public static final int Queen = 5;
    public static final int King = 6;

    // Piece Colours
    public static final int White = 0;
    public static final int Black = 8;

    // Pieces
    public static final int WhitePawn = Pawn | White; // 1
    public static final int WhiteKnight = Knight | White; // 2
    public static final int WhiteBishop = Bishop | White; // 3
    public static final int WhiteRook = Rook | White; // 4
    public static final int WhiteQueen = Queen | White; // 5
    public static final int WhiteKing = King | White; // 6

    public static final int BlackPawn = Pawn | Black; // 9
    public static final int BlackKnight = Knight | Black; // 10
    public static final int BlackBishop = Bishop | Black; // 11
    public static final int BlackRook = Rook | Black; // 12
    public static final int BlackQueen = Queen | Black; // 13
    public static final int BlackKing = King | Black; // 14

    public static final int MaxPieceIndex = BlackKing;

    public static final int[] PieceIndices =
            {
                    WhitePawn, WhiteKnight, WhiteBishop, WhiteRook, WhiteQueen, WhiteKing,
                    BlackPawn, BlackKnight, BlackBishop, BlackRook, BlackQueen, BlackKing
            };

    static int typeMask = 0b0111;
    static int colorMask = 0b1000;

    public static int MakePiece(int pieceType, int pieceColor) {
        return pieceType | pieceColor;
    }

    public static int MakePiece(int pieceType, boolean pieceIsWhite) {
        return MakePiece(pieceType, pieceIsWhite ? White : Black);
    }

    public static boolean IsColor(int piece, int color) {
        return (piece & colorMask) == color && piece != 0;
    }

    public static boolean IsWhite(int piece) {
        return IsColor(piece, White);
    }

    public static int PieceType(int piece) {
        return piece & typeMask;
    }

    public static boolean IsOrthogonalSlider(int piece) {
        return PieceType(piece) == Queen || PieceType(piece) == Rook;
    }

    public static boolean IsDiagonalSlider(int piece) {
        return PieceType(piece) == Queen || PieceType(piece) == Bishop;
    }
}
