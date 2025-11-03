package framework.chess.board;

public class GameState {
    public final int capturedPieceType;
    public final int enPassantFile;
    public final int castlingRights;
    public final int fiftyMoveCounter;
    public final long zobristKey;

    public static final int ClearWhiteKingsideMask = 0b1110;
    public static final int ClearWhiteQueensideMask = 0b1101;
    public static final int ClearBlackKingsideMask = 0b1011;
    public static final int ClearBlackQueensideMask = 0b0111;

    public GameState(int capturedPieceType, int enPassantFile, int castlingRights, int fiftyMoveCounter, long zobristKey)
    {
        this.capturedPieceType = capturedPieceType;
        this.enPassantFile = enPassantFile;
        this.castlingRights = castlingRights;
        this.fiftyMoveCounter = fiftyMoveCounter;
        this.zobristKey = zobristKey;
    }

    public boolean HasKingsideCastleRight(boolean white)
    {
        int mask = white ? 1 : 4;
        return (castlingRights & mask) != 0;
    }

    public boolean HasQueensideCastleRight(boolean white)
    {
        int mask = white ? 2 : 8;
        return (castlingRights & mask) != 0;
    }
}
