package framework.chess.board;

import framework.chess.helpers.BoardHelper;
import framework.chess.helpers.FenUtility;
import framework.chess.movegen.bitboards.BitBoardUtility;
import framework.chess.movegen.bitboards.Bits;
import framework.chess.movegen.magics.Magic;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class Board {

    public long ZobristKey() {
        return currentGameState.zobristKey;
    }
    public static final int WhiteIndex = 0;
    public static final int BlackIndex = 1;

    public boolean IsWhiteToMove;

    public int MoveColor() {
        return IsWhiteToMove ? PieceHelper.White : PieceHelper.Black;
    }

    public int OpponentColor() {
        return IsWhiteToMove ? PieceHelper.Black : PieceHelper.White;
    }

    public int MoveColorIndex() {
        return IsWhiteToMove ? WhiteIndex : BlackIndex;
    }

    public int OpponentColorIndex() {
        return IsWhiteToMove ? BlackIndex : WhiteIndex;
    }

    public int[] Square;

    public PieceList[] rooks;
    public PieceList[] bishops;
    public PieceList[] queens;
    public PieceList[] knights;
    public PieceList[] pawns;
    public PieceList[] kings;
    public PieceList[] pieceLists;
    public int[] KingSquare;

    // --- Bitboards ---
    // Bitboard for each piece type and colour (white pawns, white knights, ... black pawns, etc.)
    public long[] pieceBitboards;
    // Bitboards for all pieces of either colour (all white pieces, all black pieces)
    public long[] colorBitboards;
    public long allPiecesBitboard;
    public long FriendlyOrthogonalSliders;
    public long FriendlyDiagonalSliders;
    public long EnemyOrthogonalSliders;
    public long EnemyDiagonalSliders;

    public int plyCount;

    public Stack<Long> RepetitionPositionHistory;
    public Stack<String> RepetitionPositionHistoryFen;

    Stack<GameState> gameStateHistory;
    public GameState currentGameState;

    public List<Move> AllGameMoves;

    public String GameStartFen() {
        return StartPositionInfo.fen;
    }

    public FenUtility.PositionInfo StartPositionInfo;

    // piece count excluding pawns and kings
    public int totalPieceCountWithoutPawnsAndKings;
    boolean cachedInCheckValue;
    boolean hasCachedInCheckValue;

    public Board() {
        this(null);
    }

    public Board(Board source)
    {
        if (source != null)
        {
            LoadPosition(source.StartPositionInfo);

            for (int i = 0; i < source.AllGameMoves.size(); i++)
            {
                MakeMove(source.AllGameMoves.get(i), false);
            }
        }
    }

    public boolean IsInCheck()
    {
        if (hasCachedInCheckValue)
        {
            return cachedInCheckValue;
        }
        cachedInCheckValue = CalculateInCheckState();
        hasCachedInCheckValue = true;

        return cachedInCheckValue;
    }

    // Update piece lists / bitboards based on given move info.
    // Note that this does not account for the following things, which must be handled separately:
    // 1. Removal of a captured piece
    // 2. Movement of rook when castling
    // 3. Removal of pawn from 1st/8th rank during pawn promotion
    // 4. Addition of promoted piece during pawn promotion
    void MovePiece(int piece, int startSquare, int targetSquare)
    {
        pieceBitboards[piece] = BitBoardUtility.ToggleSquares(pieceBitboards[piece], startSquare, targetSquare);
        colorBitboards[MoveColorIndex()] = BitBoardUtility.ToggleSquares(colorBitboards[MoveColorIndex()], startSquare, targetSquare);

        pieceLists[piece].MovePiece(startSquare, targetSquare);
        Square[startSquare] = PieceHelper.None;
        Square[targetSquare] = piece;
    }

    public void MakeMove(Move move) {
        MakeMove(move, true);
    }

    // Make a move on the board
    // The inSearch parameter controls whether this move should be recorded in the game history.
    // (for detecting three-fold repetition)
    public void MakeMove(Move move, boolean inSearch)
    {
        // Get info about move
        int startSquare = move.StartSquareIndex();
        int targetSquare = move.TargetSquareIndex();
        int moveFlag = move.MoveFlag();
        boolean isPromotion = move.IsPromotion();
        boolean isEnPassant = moveFlag == Move.EnPassantCaptureFlag;

        int movedPiece = Square[startSquare];
        int movedPieceType = PieceHelper.PieceType(movedPiece);
        int capturedPiece = isEnPassant ? PieceHelper.MakePiece(PieceHelper.Pawn, OpponentColor()) : Square[targetSquare];
        int capturedPieceType = PieceHelper.PieceType(capturedPiece);

        int prevCastleState = currentGameState.castlingRights;
        int prevEnPassantFile = currentGameState.enPassantFile;
        long newZobristKey = currentGameState.zobristKey;
        int newCastlingRights = currentGameState.castlingRights;
        int newEnPassantFile = 0;

        // Update bitboard of moved piece (pawn promotion is a special case and is corrected later)
        MovePiece(movedPiece, startSquare, targetSquare);

        // Handle captures
        if (capturedPieceType != PieceHelper.None)
        {
            int captureSquare = targetSquare;

            if (isEnPassant)
            {
                captureSquare = targetSquare + (IsWhiteToMove ? -8 : 8);
                Square[captureSquare] = PieceHelper.None;
            }
            if (capturedPieceType != PieceHelper.Pawn)
            {
                totalPieceCountWithoutPawnsAndKings--;
            }

            // Remove captured piece from bitboards/piece list
            pieceLists[capturedPiece].RemovePieceAtSquare(captureSquare);
            pieceBitboards[capturedPiece] = BitBoardUtility.ToggleSquare(pieceBitboards[capturedPiece], captureSquare);
            colorBitboards[OpponentColorIndex()] = BitBoardUtility.ToggleSquare(colorBitboards[OpponentColorIndex()], captureSquare);
            newZobristKey ^= Zobrist.piecesArray[capturedPiece][captureSquare];
        }

        // Handle king
        if (movedPieceType == PieceHelper.King)
        {
            KingSquare[MoveColorIndex()] = targetSquare;
            newCastlingRights &= (IsWhiteToMove) ? 0b1100 : 0b0011;

            // Handle castling
            if (moveFlag == Move.CastleFlag)
            {
                int rookPiece = PieceHelper.MakePiece(PieceHelper.Rook, MoveColor());
                boolean kingside = targetSquare == BoardHelper.g1 || targetSquare == BoardHelper.g8;
                int castlingRookFromIndex = (kingside) ? targetSquare + 1 : targetSquare - 2;
                int castlingRookToIndex = (kingside) ? targetSquare - 1 : targetSquare + 1;

                // Update rook position
                pieceBitboards[rookPiece] = BitBoardUtility.ToggleSquares(pieceBitboards[rookPiece], castlingRookFromIndex, castlingRookToIndex);
                colorBitboards[MoveColorIndex()] = BitBoardUtility.ToggleSquares(colorBitboards[MoveColorIndex()], castlingRookFromIndex, castlingRookToIndex);
                pieceLists[rookPiece].MovePiece(castlingRookFromIndex, castlingRookToIndex);
                Square[castlingRookFromIndex] = PieceHelper.None;
                Square[castlingRookToIndex] = PieceHelper.Rook | MoveColor();

                newZobristKey ^= Zobrist.piecesArray[rookPiece][castlingRookFromIndex];
                newZobristKey ^= Zobrist.piecesArray[rookPiece][castlingRookToIndex];
            }
        }

        // Handle promotion
        if (isPromotion)
        {
            totalPieceCountWithoutPawnsAndKings++;
            int promotionPieceType = switch (moveFlag)
            {
                case Move.PromoteToQueenFlag -> PieceHelper.Queen;
                        case Move.PromoteToRookFlag -> PieceHelper.Rook;
                        case Move.PromoteToKnightFlag -> PieceHelper.Knight;
                        case Move.PromoteToBishopFlag -> PieceHelper.Bishop;
                default -> 0;
            };

            int promotionPiece = PieceHelper.MakePiece(promotionPieceType, MoveColor());

            // Remove pawn from promotion square and add promoted piece instead
            pieceBitboards[movedPiece] = BitBoardUtility.ToggleSquare(pieceBitboards[movedPiece], targetSquare);
            pieceBitboards[promotionPiece] = BitBoardUtility.ToggleSquare(pieceBitboards[promotionPiece], targetSquare);
            pieceLists[movedPiece].RemovePieceAtSquare(targetSquare);
            pieceLists[promotionPiece].AddPieceAtSquare(targetSquare);
            Square[targetSquare] = promotionPiece;
        }

        // Pawn has moved two forwards, mark file with en-passant flag
        if (moveFlag == Move.PawnTwoUpFlag)
        {
            int file = BoardHelper.FileIndex(startSquare) + 1;
            newEnPassantFile = file;
            newZobristKey ^= Zobrist.enPassantFile[file];
        }

        // Update castling rights
        if (prevCastleState != 0)
        {
            // Any piece moving to/from rook square removes castling right for that side
            if (targetSquare == BoardHelper.h1 || startSquare == BoardHelper.h1)
            {
                newCastlingRights &= GameState.ClearWhiteKingsideMask;
            }
            else if (targetSquare == BoardHelper.a1 || startSquare == BoardHelper.a1)
            {
                newCastlingRights &= GameState.ClearWhiteQueensideMask;
            }
            if (targetSquare == BoardHelper.h8 || startSquare == BoardHelper.h8)
            {
                newCastlingRights &= GameState.ClearBlackKingsideMask;
            }
            else if (targetSquare == BoardHelper.a8 || startSquare == BoardHelper.a8)
            {
                newCastlingRights &= GameState.ClearBlackQueensideMask;
            }
        }

        // Update zobrist key with new piece position and side to move
        newZobristKey ^= Zobrist.sideToMove;
        newZobristKey ^= Zobrist.piecesArray[movedPiece][startSquare];
        newZobristKey ^= Zobrist.piecesArray[Square[targetSquare]][targetSquare];
        newZobristKey ^= Zobrist.enPassantFile[prevEnPassantFile];

        if (newCastlingRights != prevCastleState)
        {
            newZobristKey ^= Zobrist.castlingRights[prevCastleState]; // remove old castling rights state
            newZobristKey ^= Zobrist.castlingRights[newCastlingRights]; // add new castling rights state
        }

        // Change side to move
        IsWhiteToMove = !IsWhiteToMove;

        plyCount++;
        int newFiftyMoveCounter = currentGameState.fiftyMoveCounter + 1;

        // Update extra bitboards
        allPiecesBitboard = colorBitboards[WhiteIndex] | colorBitboards[BlackIndex];
        UpdateSliderBitboards();

        // Pawn moves and captures reset the fifty move counter and clear 3-fold repetition history
        if (movedPieceType == PieceHelper.Pawn || capturedPieceType != PieceHelper.None)
        {
            if (!inSearch)
            {
                RepetitionPositionHistory.clear();
                RepetitionPositionHistoryFen.clear();
            }
            newFiftyMoveCounter = 0;
        }

        GameState newState = new GameState(capturedPieceType, newEnPassantFile, newCastlingRights, newFiftyMoveCounter, newZobristKey);
        gameStateHistory.push(newState);
        currentGameState = newState;
        hasCachedInCheckValue = false;

        if (!inSearch)
        {
            RepetitionPositionHistory.push(newState.zobristKey);
            RepetitionPositionHistoryFen.push(FenUtility.CurrentFen(this));
            AllGameMoves.add(move);
        }
    }

    public void UndoMove(Move move) {
        UndoMove(move, true);
    }

    // Undo a move previously made on the board
    public void UndoMove(Move move, boolean inSearch)
    {
        // Swap colour to move
        IsWhiteToMove = !IsWhiteToMove;

        boolean undoingWhiteMove = IsWhiteToMove;

        // Get move info
        int movedFrom = move.StartSquareIndex();
        int movedTo = move.TargetSquareIndex();
        int moveFlag = move.MoveFlag();

        boolean undoingEnPassant = moveFlag == Move.EnPassantCaptureFlag;
        boolean undoingPromotion = move.IsPromotion();
        boolean undoingCapture = currentGameState.capturedPieceType != PieceHelper.None;

        int movedPiece = undoingPromotion ? PieceHelper.MakePiece(PieceHelper.Pawn, MoveColor()) : Square[movedTo];
        int movedPieceType = PieceHelper.PieceType(movedPiece);
        int capturedPieceType = currentGameState.capturedPieceType;

        // If undoing promotion, then remove piece from promotion square and replace with pawn
        if (undoingPromotion)
        {
            int promotedPiece = Square[movedTo];
            int pawnPiece = PieceHelper.MakePiece(PieceHelper.Pawn, MoveColor());
            totalPieceCountWithoutPawnsAndKings--;

            pieceLists[promotedPiece].RemovePieceAtSquare(movedTo);
            pieceLists[movedPiece].AddPieceAtSquare(movedTo);
            pieceBitboards[promotedPiece] = BitBoardUtility.ToggleSquare(pieceBitboards[promotedPiece], movedTo);
            pieceBitboards[pawnPiece] = BitBoardUtility.ToggleSquare(pieceBitboards[pawnPiece], movedTo);
        }

        MovePiece(movedPiece, movedTo, movedFrom);

        // Undo capture
        if (undoingCapture)
        {
            int captureSquare = movedTo;
            int capturedPiece = PieceHelper.MakePiece(capturedPieceType, OpponentColor());

            if (undoingEnPassant)
            {
                captureSquare = movedTo + ((undoingWhiteMove) ? -8 : 8);
            }
            if (capturedPieceType != PieceHelper.Pawn)
            {
                totalPieceCountWithoutPawnsAndKings++;
            }

            // Add back captured piece
            pieceBitboards[capturedPiece] = BitBoardUtility.ToggleSquare(pieceBitboards[capturedPiece], captureSquare);
            colorBitboards[OpponentColorIndex()] = BitBoardUtility.ToggleSquare(colorBitboards[OpponentColorIndex()], captureSquare);
            pieceLists[capturedPiece].AddPieceAtSquare(captureSquare);
            Square[captureSquare] = capturedPiece;
        }


        // Update king
        if (movedPieceType == PieceHelper.King)
        {
            KingSquare[MoveColorIndex()] = movedFrom;

            // Undo castling
            if (moveFlag == Move.CastleFlag)
            {
                int rookPiece = PieceHelper.MakePiece(PieceHelper.Rook, MoveColor());
                boolean kingside = movedTo == BoardHelper.g1 || movedTo == BoardHelper.g8;
                int rookSquareBeforeCastling = kingside ? movedTo + 1 : movedTo - 2;
                int rookSquareAfterCastling = kingside ? movedTo - 1 : movedTo + 1;

                // Undo castling by returning rook to original square
                pieceBitboards[rookPiece] = BitBoardUtility.ToggleSquares(pieceBitboards[rookPiece], rookSquareAfterCastling, rookSquareBeforeCastling);
                colorBitboards[MoveColorIndex()] = BitBoardUtility.ToggleSquares(colorBitboards[MoveColorIndex()], rookSquareAfterCastling, rookSquareBeforeCastling);
                Square[rookSquareAfterCastling] = PieceHelper.None;
                Square[rookSquareBeforeCastling] = rookPiece;
                pieceLists[rookPiece].MovePiece(rookSquareAfterCastling, rookSquareBeforeCastling);
            }
        }

        allPiecesBitboard = colorBitboards[WhiteIndex] | colorBitboards[BlackIndex];
        UpdateSliderBitboards();

        if (!inSearch && !RepetitionPositionHistory.isEmpty())
        {
            RepetitionPositionHistory.pop();
            RepetitionPositionHistoryFen.pop();
        }
        if (!inSearch)
        {
            AllGameMoves.remove(AllGameMoves.size() - 1);
        }

        // Go back to previous state
        gameStateHistory.pop();
        currentGameState = gameStateHistory.peek();
        plyCount--;
        hasCachedInCheckValue = false;
    }

    // Switch side to play without making a move (NOTE: must not be in check when called)
    public void MakeNullMove()
    {
        IsWhiteToMove = !IsWhiteToMove;

        plyCount++;

        long newZobristKey = currentGameState.zobristKey;
        newZobristKey ^= Zobrist.sideToMove;
        newZobristKey ^= Zobrist.enPassantFile[currentGameState.enPassantFile];

        GameState newState = new GameState(PieceHelper.None, 0, currentGameState.castlingRights, currentGameState.fiftyMoveCounter + 1, newZobristKey);
        currentGameState = newState;
        gameStateHistory.push(currentGameState);
        UpdateSliderBitboards();
        hasCachedInCheckValue = true;
        cachedInCheckValue = false;
    }

    public void UnmakeNullMove()
    {

        IsWhiteToMove = !IsWhiteToMove;
        plyCount--;
        gameStateHistory.pop();
        currentGameState = gameStateHistory.peek();
        UpdateSliderBitboards();
        hasCachedInCheckValue = true;
        cachedInCheckValue = false;
    }

    public boolean CalculateInCheckState()
    {
        int kingSquare = KingSquare[MoveColorIndex()];
        long blockers = allPiecesBitboard;

        if (EnemyOrthogonalSliders != 0)
        {
            long rookAttacks = Magic.GetRookAttacks(kingSquare, blockers);
            if ((rookAttacks & EnemyOrthogonalSliders) != 0)
            {
                return true;
            }
        }
        if (EnemyDiagonalSliders != 0)
        {
            long bishopAttacks = Magic.GetBishopAttacks(kingSquare, blockers);
            if ((bishopAttacks & EnemyDiagonalSliders) != 0)
            {
                return true;
            }
        }

        long enemyKnights = pieceBitboards[PieceHelper.MakePiece(PieceHelper.Knight, OpponentColor())];
        if ((Bits.KnightAttacks[kingSquare] & enemyKnights) != 0)
        {
            return true;
        }

        long enemyPawns = pieceBitboards[PieceHelper.MakePiece(PieceHelper.Pawn, OpponentColor())];
        long pawnAttackMask = IsWhiteToMove ? Bits.WhitePawnAttacks[kingSquare] : Bits.BlackPawnAttacks[kingSquare];
        if ((pawnAttackMask & enemyPawns) != 0)
        {
            return true;
        }

        return false;
    }

    public void LoadStartPosition()
    {
        LoadPosition(FenUtility.StartPositionFEN);
    }

    // Load custom position from fen string
    public void LoadPosition(String fen)
    {
        LoadPosition(FenUtility.PositionFromFen(fen));
    }

    public void LoadPosition(FenUtility.PositionInfo posInfo)
    {
        StartPositionInfo = posInfo;
        Initialize();

        // Load pieces into board array and piece lists
        for (int squareIndex = 0; squareIndex < 64; squareIndex++)
        {
            int piece = posInfo.squares.get(squareIndex);
            int pieceType = PieceHelper.PieceType(piece);
            int colourIndex = PieceHelper.IsWhite(piece) ? WhiteIndex : BlackIndex;
            Square[squareIndex] = piece;

            if (piece != PieceHelper.None)
            {
                pieceBitboards[piece] = BitBoardUtility.SetSquare(pieceBitboards[piece], squareIndex);
                colorBitboards[colourIndex] = BitBoardUtility.SetSquare(colorBitboards[colourIndex], squareIndex);

                if (pieceType == PieceHelper.King)
                {
                    KingSquare[colourIndex] = squareIndex;
                }

                pieceLists[piece].AddPieceAtSquare(squareIndex);

                totalPieceCountWithoutPawnsAndKings += (pieceType == PieceHelper.Pawn || pieceType == PieceHelper.King) ? 0 : 1;
            }
        }

        // Side to move
        IsWhiteToMove = posInfo.whiteToMove;

        // Set extra bitboards
        allPiecesBitboard = colorBitboards[WhiteIndex] | colorBitboards[BlackIndex];
        UpdateSliderBitboards();

        // Create gamestate
        int whiteCastle = ((posInfo.whiteCastleKingside) ? 1 << 0 : 0) | ((posInfo.whiteCastleQueenside) ? 1 << 1 : 0);
        int blackCastle = ((posInfo.blackCastleKingside) ? 1 << 2 : 0) | ((posInfo.blackCastleQueenside) ? 1 << 3 : 0);
        int castlingRights = whiteCastle | blackCastle;

        plyCount = (posInfo.moveCount - 1) * 2 + (IsWhiteToMove ? 0 : 1);

        // Set game state (note: calculating zobrist key relies on current game state)
        currentGameState = new GameState(PieceHelper.None, posInfo.epFile, castlingRights, posInfo.fiftyMovePlyCount, 0);
        long zobristKey = Zobrist.CalculateZobristKey(this);
        currentGameState = new GameState(PieceHelper.None, posInfo.epFile, castlingRights, posInfo.fiftyMovePlyCount, zobristKey);

        RepetitionPositionHistory.push(zobristKey);

        gameStateHistory.push(currentGameState);
        RepetitionPositionHistoryFen.push(FenUtility.CurrentFen(this));
    }

    void UpdateSliderBitboards()
    {
        int friendlyRook = PieceHelper.MakePiece(PieceHelper.Rook, MoveColor());
        int friendlyQueen = PieceHelper.MakePiece(PieceHelper.Queen, MoveColor());
        int friendlyBishop = PieceHelper.MakePiece(PieceHelper.Bishop, MoveColor());
        FriendlyOrthogonalSliders = pieceBitboards[friendlyRook] | pieceBitboards[friendlyQueen];
        FriendlyDiagonalSliders = pieceBitboards[friendlyBishop] | pieceBitboards[friendlyQueen];

        int enemyRook = PieceHelper.MakePiece(PieceHelper.Rook, OpponentColor());
        int enemyQueen = PieceHelper.MakePiece(PieceHelper.Queen, OpponentColor());
        int enemyBishop = PieceHelper.MakePiece(PieceHelper.Bishop, OpponentColor());
        EnemyOrthogonalSliders = pieceBitboards[enemyRook] | pieceBitboards[enemyQueen];
        EnemyDiagonalSliders = pieceBitboards[enemyBishop] | pieceBitboards[enemyQueen];
    }

    void Initialize()
    {
        AllGameMoves = new ArrayList<>();
        Square = new int[64];
        KingSquare = new int[2];

        RepetitionPositionHistory = new Stack<>();
        RepetitionPositionHistoryFen = new Stack<>();
        gameStateHistory = new Stack<>();

        currentGameState = new GameState(0, 0, 0, 0, 0);
        plyCount = 0;

        knights = new PieceList[] { new PieceList(10), new PieceList(10) };
        pawns = new PieceList[] { new PieceList(8), new PieceList(8) };
        rooks = new PieceList[] { new PieceList(10), new PieceList(10) };
        bishops = new PieceList[] { new PieceList(10), new PieceList(10) };
        queens = new PieceList[] { new PieceList(9), new PieceList(9) };
        kings = new PieceList[] { new PieceList(1), new PieceList(1) };


        pieceLists = new PieceList[PieceHelper.MaxPieceIndex + 1];
        pieceLists[PieceHelper.WhitePawn] = pawns[WhiteIndex];
        pieceLists[PieceHelper.WhiteKnight] = knights[WhiteIndex];
        pieceLists[PieceHelper.WhiteBishop] = bishops[WhiteIndex];
        pieceLists[PieceHelper.WhiteRook] = rooks[WhiteIndex];
        pieceLists[PieceHelper.WhiteQueen] = queens[WhiteIndex];
        pieceLists[PieceHelper.WhiteKing] = kings[WhiteIndex];

        pieceLists[PieceHelper.BlackPawn] = pawns[BlackIndex];
        pieceLists[PieceHelper.BlackKnight] = knights[BlackIndex];
        pieceLists[PieceHelper.BlackBishop] = bishops[BlackIndex];
        pieceLists[PieceHelper.BlackRook] = rooks[BlackIndex];
        pieceLists[PieceHelper.BlackQueen] = queens[BlackIndex];
        pieceLists[PieceHelper.BlackKing] = kings[BlackIndex];

        totalPieceCountWithoutPawnsAndKings = 0;

        // Initialize bitboards
        pieceBitboards = new long[PieceHelper.MaxPieceIndex + 1];
        colorBitboards = new long[2];
        allPiecesBitboard = 0;
    }
}
