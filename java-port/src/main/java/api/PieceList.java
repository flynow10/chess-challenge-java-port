package api;

import framework.chess.board.PieceHelper;

/// <summary>
/// A special list for storing pieces of a particular type and colour
/// </summary>
public class PieceList {

    public int Count() {
        return list.Count();
    }

    public final boolean IsWhitePieceList;
    public final PieceType TypeOfPieceInList;

    public Piece GetPiece(int index) {
        return board.GetPiece(new Square(list.Get(index)));
    }

    final framework.chess.board.PieceList list;
    final Board board;

    /// <summary>
    /// Piece List constructor (you shouldn't be creating your own piece lists in
    /// this challenge, but rather accessing the existing lists from the board).
    /// </summary>
    public PieceList(framework.chess.board.PieceList list, Board board, int piece)
    {
        this.board = board;
        this.list = list;
        TypeOfPieceInList = PieceType.values()[PieceHelper.PieceType(piece)];
        IsWhitePieceList = PieceHelper.IsWhite(piece);
    }
}
