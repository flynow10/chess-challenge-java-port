package api;

import framework.chess.board.PieceHelper;
import framework.chess.board.RepetitionTable;
import framework.chess.helpers.APIMoveGen;
import framework.chess.helpers.FenUtility;
import framework.chess.result.Arbiter;

import java.util.*;

public class Board {
    final framework.chess.board.Board board;
    final APIMoveGen moveGen;
    final RepetitionTable repetitionTable;

    final PieceList[] allPieceLists;
    final PieceList[] validPieceLists;

    final Move[] movesDest;
    Move[] cachedLegalMoves;
    boolean hasCachedMoves;
    Move[] cachedLegalCaptureMoves;
    boolean hasCachedCaptureMoves;
    boolean hasCachedMoveCount;
    int cachedMoveCount;
    int depth;

    /// <summary>
    /// Create a new board. Note: this should not be used in the challenge,
    /// use the board provided in the Think method instead.
    /// </summary>
    public Board(framework.chess.board.Board boardSource)
    {
        // Clone board and create game move history
        board = new framework.chess.board.Board();
        board.LoadPosition(boardSource.StartPositionInfo);
        GameMoveHistory = new Move[boardSource.AllGameMoves.size()];
        repetitionTable = new RepetitionTable();

        for (int i = 0; i < boardSource.AllGameMoves.size(); i ++)
        {
            framework.chess.board.Move move = boardSource.AllGameMoves.get(i);
            int movePieceType = PieceHelper.PieceType(board.Square[move.StartSquareIndex()]);
            int capturePieceType = move.IsEnPassant() ? PieceHelper.Pawn : PieceHelper.PieceType(board.Square[move.TargetSquareIndex()]);
            GameMoveHistory[i] = new api.Move(move, movePieceType, capturePieceType);
            board.MakeMove(move, false);
        }

        // Init move gen
        moveGen = new APIMoveGen();
        cachedLegalMoves = new Move[0];
        cachedLegalCaptureMoves = new Move[0];
        movesDest = new Move[APIMoveGen.MaxMoves];

        // Init piece lists
        List<PieceList> validPieceLists = new ArrayList<>();
        allPieceLists = new PieceList[board.pieceLists.length];
        for (int i = 0; i < board.pieceLists.length; i++)
        {
            if (board.pieceLists[i] != null)
            {
                allPieceLists[i] = new PieceList(board.pieceLists[i], this, i);
                validPieceLists.add(allPieceLists[i]);
            }
        }
        this.validPieceLists = new PieceList[validPieceLists.size()];
        int i = 0;
        for (PieceList validPieceList : validPieceLists) {
            this.validPieceLists[i++] = validPieceList;
        }

        // Init rep history
        GameRepetitionHistory = new long[board.RepetitionPositionHistory.size()];
        Stack<Long> repetitionPositionHistory = board.RepetitionPositionHistory;
        for (i = 0; i < repetitionPositionHistory.size(); i++) {
            long entry = repetitionPositionHistory.get(i);
            GameRepetitionHistory[i] = entry;
        }
        repetitionTable.Init(board);
    }

    /// <summary>
    /// Updates the board state with the given move.
    /// The move is assumed to be legal, and may result in errors if it is not.
    /// Can be undone with the UndoMove method.
    /// </summary>
    public void MakeMove(Move move)
    {
        if (!move.IsNull())
        {
            OnPositionChanged();
            board.MakeMove(new framework.chess.board.Move(move.RawValue()), true);
            repetitionTable.Push(ZobristKey(), move.IsCapture() || move.MovePieceType() == PieceType.Pawn);
            depth++;
        }
    }

    /// <summary>
    /// Undo a move that was made with the MakeMove method
    /// </summary>
    public void UndoMove(Move move)
    {
        if (!move.IsNull())
        {
            repetitionTable.TryPop();
            board.UndoMove(new framework.chess.board.Move(move.RawValue()), true);
            OnPositionChanged();
            depth--;
        }
    }

    /// <summary>
    /// Try skip the current turn.
    /// This will fail and return false if in check.
    /// Note: skipping a turn is not allowed in the game, but it can be used as a search technique.
    /// Skipped turns can be undone with UndoSkipTurn()
    /// </summary>
    public Boolean TrySkipTurn()
    {
        if (IsInCheck())
        {
            return false;
        }
        board.MakeNullMove();
        OnPositionChanged();
        return true;
    }

    /// <summary>
    /// Forcibly skips the current turn.
    /// Unlike TrySkipTurn(), this will work even when in check, which has some dangerous side-effects if done:
    /// 1) Generating 'legal' moves will now include the illegal capture of the king.
    /// 2) If the skipped turn is undone, the board will now incorrectly report that the position is not check.
    /// Note: skipping a turn is not allowed in the game, but it can be used as a search technique.
    /// Skipped turns can be undone with UndoSkipTurn()
    /// </summary>
    public void ForceSkipTurn()
    {
        board.MakeNullMove();
        OnPositionChanged();
    }

    /// <summary>
    /// Undo a turn that was succesfully skipped with TrySkipTurn() or ForceSkipTurn()
    /// </summary>
    public void UndoSkipTurn()
    {
        board.UnmakeNullMove();
        OnPositionChanged();
    }

    /// <summary>
    /// Gets an array of the legal moves in the current position.
    /// Can choose to get only capture moves with the optional 'capturesOnly' parameter.
    /// </summary>
    public Move[] GetLegalMoves() {
        return GetLegalMoves(false);
    }

    /// <summary>
    /// Gets an array of the legal moves in the current position.
    /// Can choose to get only capture moves with the optional 'capturesOnly' parameter.
    /// </summary>
    public Move[] GetLegalMoves(boolean capturesOnly)
    {
        if (capturesOnly)
        {
            return GetLegalCaptureMoves();
        }

        if (!hasCachedMoves)
        {
            Move[] moveSpan = movesDest;
            int numMoves = moveGen.GenerateMoves(moveSpan, board, true);
            moveSpan = Arrays.copyOf(moveSpan, numMoves);
            cachedLegalMoves = Arrays.copyOf(moveSpan, moveSpan.length);
            hasCachedMoves = true;
            hasCachedMoveCount = true;
            cachedMoveCount = moveSpan.length;
        }

        return cachedLegalMoves;
    }

    /// <summary>
    /// Fills the given move span with legal moves, and slices it to the correct length.
    /// Can choose to get only capture moves with the optional 'capturesOnly' parameter.
    /// This gives the same result as the GetLegalMoves function, but allows you to be more
    /// efficient with memory by allocating moves on the stack rather than the heap.
    /// </summary>
    public void GetLegalMovesNonAlloc(Move[] moveList) {
        GetLegalMovesNonAlloc(moveList, false);
    }

    /// <summary>
    /// Fills the given move span with legal moves, and slices it to the correct length.
    /// Can choose to get only capture moves with the optional 'capturesOnly' parameter.
    /// This gives the same result as the GetLegalMoves function, but allows you to be more
    /// efficient with memory by allocating moves on the stack rather than the heap.
    /// </summary>
    public void GetLegalMovesNonAlloc(Move[] moveList, boolean capturesOnly)
    {
        boolean includeQuietMoves = !capturesOnly;
        moveGen.GenerateMoves(moveList, board, includeQuietMoves);

        if (!capturesOnly)
        {
            hasCachedMoveCount = true;
            cachedMoveCount = moveList.length;
        }
    }

    Move[] GetLegalCaptureMoves()
    {
        if (!hasCachedCaptureMoves)
        {
            Move[] moveSpan = movesDest;
            int numMoves = moveGen.GenerateMoves(moveSpan, board, false);
            moveSpan = Arrays.copyOf(moveSpan, numMoves);
            cachedLegalCaptureMoves = Arrays.copyOf(moveSpan, moveSpan.length);
            hasCachedCaptureMoves = true;
        }
        return cachedLegalCaptureMoves;
    }

    /// <summary>
    /// Test if the player to move is in check in the current position.
    /// </summary>
    public boolean IsInCheck() {
        return moveGen.IsInitialized() ? moveGen.InCheck() : board.IsInCheck();
    }

    /// <summary>
    /// Test if the current position is checkmate
    /// </summary>
    public boolean IsInCheckmate() {
        return IsInCheck() && HasZeroLegalMoves();
    }

    /// <summary>
    /// Test if the current position is a draw due stalemate, repetition, insufficient material, or 50-move rule.
    /// Note: this function will return true if the same position has occurred twice on the board (rather than 3 times,
    /// which is when the game is actually drawn). This quirk is to help bots avoid repeating positions unnecessarily.
    /// </summary>
    public boolean IsDraw()
    {
        return IsFiftyMoveDraw() || IsInsufficientMaterial() || IsInStalemate() || IsRepeatedPosition();
    }

    /// <summary>
    /// Test if the current position is a draw due to stalemate
    /// </summary>
    public boolean IsInStalemate() {
        return !IsInCheck() && HasZeroLegalMoves();
    }

    /// <summary>
    /// Test if the current position is a draw due to the fifty move rule
    /// </summary>
    public boolean IsFiftyMoveDraw() {
        return board.currentGameState.fiftyMoveCounter >= 100;
    }

    /// <summary>
    /// Test if the current position has occurred at least once before on the board.
    /// This includes both positions in the actual game, and positions reached by
    /// making moves while the bot is thinking.
    /// </summary>
    public boolean IsRepeatedPosition() {
        return depth > 0 && repetitionTable.Contains(board.ZobristKey());
    }

    /// <summary>
    /// Test if there are sufficient pieces remaining on the board to potentially deliver checkmate.
    /// If not, the game is automatically a draw.
    /// </summary>
    public boolean IsInsufficientMaterial() {
        return Arbiter.InsufficentMaterial(board);
    }

    /// <summary>
    /// Does the given player still have the right to castle kingside?
    /// Note that having the right to castle doesn't necessarily mean castling is legal right now
    /// (for example, a piece might be in the way, or player might be in check, etc).
    /// </summary>
    public boolean HasKingsideCastleRight(boolean white) {
        return board.currentGameState.HasKingsideCastleRight(white);
    }

    /// <summary>
    /// Does the given player still have the right to castle queenside?
    /// Note that having the right to castle doesn't necessarily mean castling is legal right now
    /// (for example, a piece might be in the way, or player might be in check, etc).
    /// </summary>
    public boolean HasQueensideCastleRight(boolean white) {
        return board.currentGameState.HasQueensideCastleRight(white);
    }

    /// <summary>
    /// Gets the square that the king (of the given colour) is currently on.
    /// </summary>
    public Square GetKingSquare(boolean white)
    {
        int colIndex = white ? framework.chess.board.Board.WhiteIndex : framework.chess.board.Board.BlackIndex;
        return new Square(board.KingSquare[colIndex]);
    }

    /// <summary>
    /// Gets the piece on the given square. If the square is empty, the piece will have a PieceType of None.
    /// </summary>
    public Piece GetPiece(Square square)
    {
        int p = board.Square[square.Index];
        boolean white = PieceHelper.IsWhite(p);
        return new Piece(PieceType.FromIndex(PieceHelper.PieceType(p)), white, square);
    }

    /// <summary>
    /// Gets a list of pieces of the given type and colour
    /// </summary>
    public PieceList GetPieceList(PieceType pieceType, boolean white)
    {
        return allPieceLists[PieceHelper.MakePiece(pieceType.index(), white)];
    }
    /// <summary>
    /// Gets an array of all the piece lists. In order these are:
    /// Pawns(white), Knights (white), Bishops (white), Rooks (white), Queens (white), King (white),
    /// Pawns (black), Knights (black), Bishops (black), Rooks (black), Queens (black), King (black)
    /// </summary>
    public PieceList[] GetAllPieceLists()
    {
        return validPieceLists;
    }

    /// <summary>
    /// Is the given square attacked by the opponent?
    /// (opponent being whichever player doesn't currently have the right to move)
    /// </summary>
    public boolean SquareIsAttackedByOpponent(Square square)
    {
        return BitboardHelper.SquareIsSet(moveGen.GetOpponentAttackMap(board), square);
    }


    /// <summary>
    /// FEN representation of the current position
    /// </summary>
    public String GetFenString() {
        return FenUtility.CurrentFen(board);
    }

    /// <summary>
    /// 64-bit number where each bit that is set to 1 represents a
    /// square that contains a piece of the given type and colour.
    /// </summary>
    public long GetPieceBitboard(PieceType pieceType, boolean white)
    {
        return board.pieceBitboards[PieceHelper.MakePiece(pieceType.index(), white)];
    }

    /// <summary>
    /// 64-bit number where each bit that is set to 1 represents a square that contains any type of white piece.
    /// </summary>
    public long WhitePiecesBitboard() {
        return board.colorBitboards[framework.chess.board.Board.WhiteIndex];
    }
    /// <summary>
    /// 64-bit number where each bit that is set to 1 represents a square that contains any type of black piece.
    /// </summary>
    public long BlackPiecesBitboard() {
        return board.colorBitboards[framework.chess.board.Board.BlackIndex];
    }

    /// <summary>
    /// 64-bit number where each bit that is set to 1 represents a
    /// square that contains a piece of any type or colour.
    /// </summary>
    public long AllPiecesBitboard() {
        return board.allPiecesBitboard;
    }


    public boolean IsWhiteToMove() {
        return board.IsWhiteToMove;
    }

    /// <summary>
    /// Number of ply (a single move by either white or black) played so far
    /// </summary>
    public int PlyCount() {
        return board.plyCount;
    }

    /// <summary>
    ///  Number of ply (a single move by either white or black) since the last pawn move or capture.
    ///  If this value reaches a hundred (meaning 50 full moves without a pawn move or capture), the game is drawn.
    /// </summary>
    public int FiftyMoveCounter() {
        return board.currentGameState.fiftyMoveCounter;
    }

    /// <summary>
    /// 64-bit hash of the current position
    /// </summary>
    public long ZobristKey() {
        return board.ZobristKey();
    }

    private long[] GameRepetitionHistory;

    /// <summary>
    /// Zobrist keys for all the positions played in the game so far. This is reset whenever a
    /// pawn move or capture is made, as previous positions are now impossible to reach again.
    /// Note that this is not updated when your bot makes moves on the board while thinking,
    /// but rather only when moves are actually played in the game.
    /// </summary>
    public long[] GameRepetitionHistory() {
        return GameRepetitionHistory;
    }

    /// <summary>
    /// FEN representation of the game's starting position.
    /// </summary>
    public String GameStartFenString() {
        return board.GameStartFen();
    }

    private Move[] GameMoveHistory;

    /// <summary>
    /// All the moves played in the game so far.
    /// This only includes moves played in the actual game, not moves made on the board while the bot is thinking.
    /// </summary>
    public Move[] GameMoveHistory() {
        return GameMoveHistory;
    }

    public String CreateDiagram() {
        return CreateDiagram(true);
    }

    public String CreateDiagram(boolean blackAtTop) {
        return CreateDiagram(blackAtTop, true);
    }

    public String CreateDiagram(boolean blackAtTop, boolean includeFen) {
        return CreateDiagram(blackAtTop, includeFen, true);
    }

    public String CreateDiagram(boolean blackAtTop, boolean includeFen, boolean includeZobristKey) {
        return CreateDiagram(blackAtTop, includeFen, includeZobristKey, null);
    }

    /// <summary>
    /// Creates an ASCII-diagram of the current position.
    /// The capital letters are the white pieces, while the lowercase letters are the black ones.
    /// NOTE: To distinguish kings from knights, kings are represented by K/k and knights by N/n.
    /// </summary>
    public String CreateDiagram(boolean blackAtTop, boolean includeFen, boolean includeZobristKey, Square highlightedSquare)
    {
        StringBuilder result = new StringBuilder();

        for (int y = 0; y < 8; y++)
        {
            int rankIndex = blackAtTop ? 7 - y : y;
            result.append("+---+---+---+---+---+---+---+---+\n");

            for (int x = 0; x < 8; x++)
            {
                int fileIndex = blackAtTop ? x : 7 - x;
                Square square = new Square(fileIndex, rankIndex);
                Piece pieceInSquare = GetPiece(square);
                if (square != highlightedSquare)
                {
                    result.append("| ").append(GetPieceSymbol(pieceInSquare)).append(" ");
                }
                else
                {
                    // To highlight this square, we add brackets around its piece
                    result.append("|(").append(GetPieceSymbol(pieceInSquare)).append(")");
                }

                if (x == 7)
                {
                    // Show rank number on the right side
                    result.append("| ").append(rankIndex + 1).append("\n");
                }
            }

            if (y == 7)
            {
                // Show files at the bottom
                result.append("+---+---+---+---+---+---+---+---+\n");
                    String fileNames = "  a   b   c   d   e   f   g   h  ";
                    String fileNamesRev = "  h   g   f   e   d   c   b   a  ";
                result.append(blackAtTop ? fileNames : fileNamesRev).append("\n");
                result.append("\n");

                if (includeFen)
                {
                    result.append("Fen         : ").append(FenUtility.CurrentFen(board)).append("\n");
                }
                if (includeZobristKey)
                {
                    result.append("Zobrist Key : ").append(board.ZobristKey()).append("\n");
                }
            }
        }

        return result.toString();
    }

    static char GetPieceSymbol(Piece piece)
    {
        if (piece.IsNull())
        {
            return ' ';
        }
        char pieceSymbol = piece.IsKnight() ? 'N' : piece.PieceType.name().charAt(0);
        return piece.IsWhite ? Character.toUpperCase(pieceSymbol) : Character.toLowerCase(pieceSymbol);
    }

    @Override
    public String toString() {
        return CreateDiagram();
    }

    /// <summary>
    /// Creates a board from the given fen string. Please note that this is quite slow, and so it is advised
    /// to use the board given in the Think function, and update it using MakeMove and UndoMove instead.
    /// </summary>
    public static Board CreateBoardFromFEN(String fen)
    {
        framework.chess.board.Board boardCore = new framework.chess.board.Board();
        boardCore.LoadPosition(fen);
        return new Board(boardCore);
    }

    void OnPositionChanged()
    {
        moveGen.NotifyPositionChanged();
        hasCachedMoves = false;
        hasCachedCaptureMoves = false;
        hasCachedMoveCount = false;
    }

    boolean HasZeroLegalMoves()
    {
        if (hasCachedMoveCount)
        {
            return cachedMoveCount == 0;
        }
        return moveGen.NoLegalMovesInPosition(board);
    }
}
