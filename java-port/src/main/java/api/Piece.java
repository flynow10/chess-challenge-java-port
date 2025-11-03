package api;

import java.util.Objects;

public class Piece {
    public final boolean IsWhite;
    public final PieceType PieceType;

    /// <summary>
    /// The square that the piece is on. Note that this value will not be updated if the
    /// piece is moved, it is a snapshot of the state of the piece when it was looked up.
    /// </summary>
    public final Square Square;

    public boolean IsNull() {
        return PieceType == api.PieceType.None;
    }

    public boolean IsRook() {
        return PieceType == api.PieceType.Rook;
    }

    public boolean IsKnight() {
        return PieceType == api.PieceType.Knight;
    }

    public boolean IsBishop() {
        return PieceType == api.PieceType.Bishop;
    }

    public boolean IsQueen() {
        return PieceType == api.PieceType.Queen;
    }

    public boolean IsKing() {
        return PieceType == api.PieceType.King;
    }

    public boolean IsPawn() {
        return PieceType == api.PieceType.Pawn;
    }

    /// <summary>
    /// Create a piece from its type, colour, and square
    /// </summary>
    public Piece(PieceType pieceType, boolean isWhite, Square square)
    {
        PieceType = pieceType;
        Square = square;
        IsWhite = isWhite;
    }

    @Override
    public String toString() {
        if (IsNull())
        {
            return "Null";
        }
        String col = IsWhite ? "White" : "Black";
        return col + " " + PieceType;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Piece piece)) return false;
        return IsWhite == piece.IsWhite && PieceType == piece.PieceType && Objects.equals(Square, piece.Square);
    }

    @Override
    public int hashCode() {
        return Objects.hash(IsWhite, PieceType, Square);
    }
}
