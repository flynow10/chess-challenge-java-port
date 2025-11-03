package api;

import framework.chess.helpers.MoveHelper;

import java.util.Objects;

public class Move
{
    public Square StartSquare() {
        return new Square(move.StartSquareIndex());
    }
    public Square TargetSquare() {
        return new Square(move.TargetSquareIndex());
    }
    public PieceType MovePieceType() {
        return PieceType.FromIndex(pieceTypeData & 0b111);
    }
    public PieceType CapturePieceType() {
        return PieceType.FromIndex(pieceTypeData >> 3);
    }
    public PieceType PromotionPieceType() {
        return PieceType.FromIndex(move.PromotionPieceType());
    }
    public boolean IsCapture() {
        return (pieceTypeData >> 3) != 0;
    }
    public boolean IsEnPassant() {
        return move.MoveFlag() == framework.chess.board.Move.EnPassantCaptureFlag;
    }

    public boolean IsPromotion() {
        return move.IsPromotion();
    }
    public boolean IsCastles() {
        return move.MoveFlag() == framework.chess.board.Move.CastleFlag;
    }
    public boolean IsNull() {
        return move.IsNull();
    }
    public char RawValue() {
        return move.Value();
    }
    public static final Move NullMove = new Move();

    final framework.chess.board.Move move;
    final char pieceTypeData;

    /// <summary>
    /// Create a null/invalid move.
    /// This is simply an invalid move that can be used as a placeholder until a valid move has been found
    /// </summary>
		public Move()
    {
        move = framework.chess.board.Move.NullMove();
        pieceTypeData = 0;
    }

    /// <summary>
    /// Create a move from UCI notation, for example: "e2e4" to move a piece from e2 to e4.
    /// If promoting, piece type must be included, for example: "d7d8q".
    /// </summary>
        public Move(String moveName, Board board)
    {
        var data = MoveHelper.CreateMoveFromName(moveName, board);
        move = data.move;
        pieceTypeData = (char)(data.pieceType.index() | (data.captureType.index() << 3));

    }

    /// <summary>
    /// Internal move constructor. Do not use.
    /// </summary>
    public Move(framework.chess.board.Move move, int movePieceType, int capturePieceType)
    {
        this.move = move;
        pieceTypeData = (char)(movePieceType | (capturePieceType << 3));
    }

    @Override
    public String toString()
    {
        String moveName = MoveHelper.GetMoveNameUCI(move);
        return "Move: '" + moveName + "'";
    }

    /// <summary>
    /// Tests if two moves are the same.
    /// This is true if they move to/from the same square, and move/capture/promote the same piece type
    /// </summary>
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Move other)) return false;
        return pieceTypeData == other.pieceTypeData && RawValue() == other.RawValue();
    }

    @Override
    public int hashCode() {
        return Objects.hash(move, pieceTypeData);
    }
}