package framework.chess.movegen;

import framework.chess.board.Board;
import framework.chess.board.Move;
import framework.chess.board.PieceHelper;
import framework.chess.board.PieceList;
import framework.chess.helpers.BoardHelper;
import framework.chess.movegen.bitboards.BitBoardUtility;
import framework.chess.movegen.bitboards.Bits;
import framework.chess.movegen.magics.Magic;

import java.util.Arrays;

import static framework.chess.movegen.PrecomputedMoveData.*;

public class MoveGenerator
{
    public static final int MaxMoves = 218;
    //public enum PromotionMode { All, QueenOnly, QueenAndKnight }
    public enum PromotionMode { All, QueenOnly, QueenAndKnight }

    public PromotionMode promotionsToGenerate = PromotionMode.All;

    // ---- Instance variables ----
    boolean isWhiteToMove;
    int friendlyColor;
    int opponentColor;
    int friendlyKingSquare;
    int friendlyIndex;
    int enemyIndex;

    boolean inCheck;
    boolean inDoubleCheck;

    // If in check, this bitboard contains squares in line from checking piece up to king
    // If not in check, all bits are set to 1
    long checkRayBitmask;

    long pinRays;
    long notPinRays;
    long opponentAttackMapNoPawns;
    public long opponentAttackMap;
    public long opponentPawnAttackMap;
    long opponentSlidingAttackMap;

    boolean generateQuietMoves;
    Board board;
    int currMoveIndex;

    long enemyPieces;
    long friendlyPieces;
    long allPieces;
    long emptySquares;
    long emptyOrEnemySquares;
    // If only captures should be generated, this will have 1s only in positions of enemy pieces.
    // Otherwise it will have 1s everywhere.
    long moveTypeMask;

    public Move[] GenerateMoves(Board board) {
        return GenerateMoves(board, true);
    }

    public Move[] GenerateMoves(Board board, boolean includeQuietMoves)
    {
        Move[] moves = new Move[MaxMoves];
        return GenerateMoves(board, moves, includeQuietMoves);
    }

    public Move[] GenerateMoves(Board board, Move[] moves) {
        return GenerateMoves(board, moves, true);
    }

    // Generates list of legal moves in current position.
    // Quiet moves (non captures) can optionally be excluded. This is used in quiescence search.
    public Move[] GenerateMoves(Board board, Move[] moves, boolean includeQuietMoves)
    {
        this.board = board;
        generateQuietMoves = includeQuietMoves;

        Init();

        GenerateKingMoves(moves);

        // Only king moves are valid in a double check position, so can return early.
        if (!inDoubleCheck)
        {
            GenerateSlidingMoves(moves);
            GenerateKnightMoves(moves);
            GeneratePawnMoves(moves);
        }

        return Arrays.copyOfRange(moves, 0, currMoveIndex);
    }

    // Note, this will only return correct value after GenerateMoves() has been called in the current position
    public boolean InCheck()
    {
        return inCheck;
    }

    void Init()
    {
        // Reset state
        currMoveIndex = 0;
        inCheck = false;
        inDoubleCheck = false;
        checkRayBitmask = 0;
        pinRays = 0;

        // Store some info for convenience
        isWhiteToMove = board.MoveColor() == PieceHelper.White;
        friendlyColor = board.MoveColor();
        opponentColor = board.OpponentColor();
        friendlyKingSquare = board.KingSquare[board.MoveColorIndex()];
        friendlyIndex = board.MoveColorIndex();
        enemyIndex = 1 - friendlyIndex;

        // Store some bitboards for convenience
        enemyPieces = board.colorBitboards[enemyIndex];
        friendlyPieces = board.colorBitboards[friendlyIndex];
        allPieces = board.allPiecesBitboard;
        emptySquares = ~allPieces;
        emptyOrEnemySquares = emptySquares | enemyPieces;
        moveTypeMask = generateQuietMoves ? Long.MAX_VALUE : enemyPieces;

        CalculateAttackData();
    }

    void GenerateKingMoves(Move[] moves)
    {
        long legalMask = ~(opponentAttackMap | friendlyPieces);
        long kingMoves = Bits.KingMoves[friendlyKingSquare] & legalMask & moveTypeMask;
        while (kingMoves != 0)
        {
            Long[] out = {kingMoves};
            int targetSquare = BitBoardUtility.PopLSB(out);
            kingMoves = out[0];
            moves[currMoveIndex++] = new Move(friendlyKingSquare, targetSquare);
        }

        // Castling
        if (!inCheck && generateQuietMoves)
        {
            long castleBlockers = opponentAttackMap | board.allPiecesBitboard;
            if (board.currentGameState.HasKingsideCastleRight(board.IsWhiteToMove))
            {
                long castleMask = board.IsWhiteToMove ? Bits.WhiteKingsideMask : Bits.BlackKingsideMask;
                if ((castleMask & castleBlockers) == 0)
                {
                    int targetSquare = board.IsWhiteToMove ? BoardHelper.g1 : BoardHelper.g8;
                    moves[currMoveIndex++] = new Move(friendlyKingSquare, targetSquare, Move.CastleFlag);
                }
            }
            if (board.currentGameState.HasQueensideCastleRight(board.IsWhiteToMove))
            {
                long castleMask = board.IsWhiteToMove ? Bits.WhiteQueensideMask2 : Bits.BlackQueensideMask2;
                long castleBlockMask = board.IsWhiteToMove ? Bits.WhiteQueensideMask : Bits.BlackQueensideMask;
                if ((castleMask & castleBlockers) == 0 && (castleBlockMask & board.allPiecesBitboard) == 0)
                {
                    int targetSquare = board.IsWhiteToMove ? BoardHelper.c1 : BoardHelper.c8;
                    moves[currMoveIndex++] = new Move(friendlyKingSquare, targetSquare, Move.CastleFlag);
                }
            }
        }
    }

    void GenerateSlidingMoves(Move[] moves)
    {
        // Limit movement to empty or enemy squares, and must block check if king is in check.
        long moveMask = emptyOrEnemySquares & checkRayBitmask & moveTypeMask;

        long orthogonalSliders = board.FriendlyOrthogonalSliders;
        long diagonalSliders = board.FriendlyDiagonalSliders;

        // Pinned pieces cannot move if king is in check
        if (inCheck)
        {
            orthogonalSliders &= ~pinRays;
            diagonalSliders &= ~pinRays;
        }

        // Ortho
        while (orthogonalSliders != 0)
        {
            Long[] out = {orthogonalSliders};
            int startSquare = BitBoardUtility.PopLSB(out);
            orthogonalSliders = out[0];
            long moveSquares = Magic.GetRookAttacks(startSquare, allPieces) & moveMask;

            // If piece is pinned, it can only move along the pin ray
            if (IsPinned(startSquare))
            {
                moveSquares &= alignMask[startSquare][friendlyKingSquare];
            }

            while (moveSquares != 0)
            {
                out[0] = moveSquares;
                int targetSquare = BitBoardUtility.PopLSB(out);
                moveSquares = out[0];
                moves[currMoveIndex++] = new Move(startSquare, targetSquare);
            }
        }

        // Diag
        while (diagonalSliders != 0)
        {
            Long[] out = {diagonalSliders};
            int startSquare = BitBoardUtility.PopLSB(out);
            diagonalSliders = out[0];
            long moveSquares = Magic.GetBishopAttacks(startSquare, allPieces) & moveMask;

            // If piece is pinned, it can only move along the pin ray
            if (IsPinned(startSquare))
            {
                moveSquares &= alignMask[startSquare][friendlyKingSquare];
            }

            while (moveSquares != 0)
            {
                out[0] = moveSquares;
                int targetSquare = BitBoardUtility.PopLSB(out);
                moveSquares = out[0];
                moves[currMoveIndex++] = new Move(startSquare, targetSquare);
            }
        }
    }


    void GenerateKnightMoves(Move[] moves)
    {
        int friendlyKnightPiece = PieceHelper.MakePiece(PieceHelper.Knight, board.MoveColor());
        // bitboard of all non-pinned knights
        long knights = board.pieceBitboards[friendlyKnightPiece] & notPinRays;
        long moveMask = emptyOrEnemySquares & checkRayBitmask & moveTypeMask;

        while (knights != 0)
        {
            Long[] out = {knights};
            int knightSquare = BitBoardUtility.PopLSB(out);
            knights = out[0];
            long moveSquares = Bits.KnightAttacks[knightSquare] & moveMask;

            while (moveSquares != 0)
            {
                out[0] = moveSquares;
                int targetSquare = BitBoardUtility.PopLSB(out);
                moveSquares = out[0];
                moves[currMoveIndex++] = new Move(knightSquare, targetSquare);
            }
        }
    }

    void GeneratePawnMoves(Move[] moves)
    {
        int pushDir = board.IsWhiteToMove ? 1 : -1;
        int pushOffset = pushDir * 8;

        int friendlyPawnPiece = PieceHelper.MakePiece(PieceHelper.Pawn, board.MoveColor());
        long pawns = board.pieceBitboards[friendlyPawnPiece];

        long promotionRankMask = board.IsWhiteToMove ? Bits.Rank8 : Bits.Rank1;

        long singlePush = (BitBoardUtility.Shift(pawns, pushOffset)) & emptySquares;

        long pushPromotions = singlePush & promotionRankMask & checkRayBitmask;


        long captureEdgeFileMask = board.IsWhiteToMove ? Bits.NotAFile : Bits.NotHFile;
        long captureEdgeFileMask2 = board.IsWhiteToMove ? Bits.NotHFile : Bits.NotAFile;
        long captureA = BitBoardUtility.Shift(pawns & captureEdgeFileMask, pushDir * 7) & enemyPieces;
        long captureB = BitBoardUtility.Shift(pawns & captureEdgeFileMask2, pushDir * 9) & enemyPieces;

        long singlePushNoPromotions = singlePush & ~promotionRankMask & checkRayBitmask;

        long capturePromotionsA = captureA & promotionRankMask & checkRayBitmask;
        long capturePromotionsB = captureB & promotionRankMask & checkRayBitmask;

        captureA &= checkRayBitmask & ~promotionRankMask;
        captureB &= checkRayBitmask & ~promotionRankMask;

        // Single / double push
        if (generateQuietMoves)
        {
            // Generate single pawn pushes
            while (singlePushNoPromotions != 0)
            {
                Long[] out = {singlePushNoPromotions};
                int targetSquare = BitBoardUtility.PopLSB(out);
                singlePushNoPromotions = out[0];
                int startSquare = targetSquare - pushOffset;
                if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
                {
                    moves[currMoveIndex++] = new Move(startSquare, targetSquare);
                }
            }

            // Generate double pawn pushes
            long doublePushTargetRankMask = board.IsWhiteToMove ? Bits.Rank4 : Bits.Rank5;
            long doublePush = BitBoardUtility.Shift(singlePush, pushOffset) & emptySquares & doublePushTargetRankMask & checkRayBitmask;

            while (doublePush != 0)
            {
                Long[] out = {doublePush};
                int targetSquare = BitBoardUtility.PopLSB(out);
                doublePush = out[0];
                int startSquare = targetSquare - pushOffset * 2;
                if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
                {
                    moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PawnTwoUpFlag);
                }
            }
        }

        // Captures
        while (captureA != 0)
        {
            Long[] out = {captureA};
            int targetSquare = BitBoardUtility.PopLSB(out);
            captureA = out[0];
            int startSquare = targetSquare - pushDir * 7;

            if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
            {
                moves[currMoveIndex++] = new Move(startSquare, targetSquare);
            }
        }

        while (captureB != 0)
        {
            Long[] out = {captureB};
            int targetSquare = BitBoardUtility.PopLSB(out);
            captureB = out[0];
            int startSquare = targetSquare - pushDir * 9;

            if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
            {
                moves[currMoveIndex++] = new Move(startSquare, targetSquare);
            }
        }



        // Promotions
        while (pushPromotions != 0)
        {
            Long[] out = {pushPromotions};
            int targetSquare = BitBoardUtility.PopLSB(out);
            pushPromotions = out[0];
            int startSquare = targetSquare - pushOffset;
            if (!IsPinned(startSquare))
            {
                GeneratePromotions(startSquare, targetSquare, moves);
            }
        }


        while (capturePromotionsA != 0)
        {
            Long[] out = {capturePromotionsA};
            int targetSquare = BitBoardUtility.PopLSB(out);
            capturePromotionsA = out[0];
            int startSquare = targetSquare - pushDir * 7;

            if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
            {
                GeneratePromotions(startSquare, targetSquare, moves);
            }
        }

        while (capturePromotionsB != 0)
        {
            Long[] out = {capturePromotionsB};
            int targetSquare = BitBoardUtility.PopLSB(out);
            capturePromotionsB = out[0];
            int startSquare = targetSquare - pushDir * 9;

            if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
            {
                GeneratePromotions(startSquare, targetSquare, moves);
            }
        }

        // En passant
        if (board.currentGameState.enPassantFile > 0)
        {
            int epFileIndex = board.currentGameState.enPassantFile - 1;
            int epRankIndex = board.IsWhiteToMove ? 5 : 2;
            int targetSquare = epRankIndex * 8 + epFileIndex;
            int capturedPawnSquare = targetSquare - pushOffset;

            if (BitBoardUtility.ContainsSquare(checkRayBitmask, capturedPawnSquare))
            {
                long pawnsThatCanCaptureEp = pawns & BitBoardUtility.PawnAttacks(1L << targetSquare, !board.IsWhiteToMove);

                while (pawnsThatCanCaptureEp != 0)
                {
                    Long[] out = {pawnsThatCanCaptureEp};
                    int startSquare = BitBoardUtility.PopLSB(out);
                    pawnsThatCanCaptureEp = out[0];
                    if (!IsPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare])
                    {
                        if (!InCheckAfterEnPassant(startSquare, targetSquare, capturedPawnSquare))
                        {
                            moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.EnPassantCaptureFlag);
                        }
                    }
                }
            }
        }
    }

    void GeneratePromotions(int startSquare, int targetSquare, Move[] moves)
    {
        moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToQueenFlag);
        // Don't generate non-queen promotions in q-search
        if (generateQuietMoves)
        {
            if (promotionsToGenerate == MoveGenerator.PromotionMode.All)
            {
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToKnightFlag);
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToRookFlag);
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToBishopFlag);
            }
            else if (promotionsToGenerate == MoveGenerator.PromotionMode.QueenAndKnight)
            {
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToKnightFlag);
            }
        }
    }

    boolean IsPinned(int square)
    {
        return ((pinRays >> square) & 1) != 0;
    }

    void GenSlidingAttackMap()
    {
        opponentSlidingAttackMap = 0;

        UpdateSlideAttack(board.EnemyOrthogonalSliders, true);
        UpdateSlideAttack(board.EnemyDiagonalSliders, false);

    }
    void UpdateSlideAttack(long pieceBoard, boolean ortho)
    {
        long blockers = board.allPiecesBitboard & ~(1L << friendlyKingSquare);

        while (pieceBoard != 0)
        {
            Long[] out = {pieceBoard};
            int startSquare = BitBoardUtility.PopLSB(out);
            pieceBoard = out[0];
            long moveBoard = Magic.GetSliderAttacks(startSquare, blockers, ortho);

            opponentSlidingAttackMap |= moveBoard;
        }
    }

    void CalculateAttackData()
    {
        GenSlidingAttackMap();
        // Search squares in all directions around friendly king for checks/pins by enemy sliding pieces (queen, rook, bishop)
        int startDirIndex = 0;
        int endDirIndex = 8;

        if (board.queens[enemyIndex].Count() == 0)
        {
            startDirIndex = (board.rooks[enemyIndex].Count() > 0) ? 0 : 4;
            endDirIndex = (board.bishops[enemyIndex].Count() > 0) ? 8 : 4;
        }

        for (int dir = startDirIndex; dir < endDirIndex; dir++)
        {
            boolean isDiagonal = dir > 3;
            long slider = isDiagonal ? board.EnemyDiagonalSliders : board.EnemyOrthogonalSliders;
            if ((dirRayMask[dir][friendlyKingSquare] & slider) == 0)
            {
                continue;
            }

            int n = numSquaresToEdge[friendlyKingSquare][dir];
            int directionOffset = directionOffsets[dir];
            boolean isFriendlyPieceAlongRay = false;
            long rayMask = 0;

            for (int i = 0; i < n; i++)
            {
                int squareIndex = friendlyKingSquare + directionOffset * (i + 1);
                rayMask |= 1L << squareIndex;
                int piece = board.Square[squareIndex];

                // This square contains a piece
                if (piece != PieceHelper.None)
                {
                    if (PieceHelper.IsColor(piece, friendlyColor))
                    {
                        // First friendly piece we have come across in this direction, so it might be pinned
                        if (!isFriendlyPieceAlongRay)
                        {
                            isFriendlyPieceAlongRay = true;
                        }
                        // This is the second friendly piece we've found in this direction, therefore pin is not possible
                        else
                        {
                            break;
                        }
                    }
                    // This square contains an enemy piece
                    else
                    {
                        int pieceType = PieceHelper.PieceType(piece);

                        // Check if piece is in bitmask of pieces able to move in current direction
                        if (isDiagonal && PieceHelper.IsDiagonalSlider(pieceType) || !isDiagonal && PieceHelper.IsOrthogonalSlider(pieceType))
                        {
                            // Friendly piece blocks the check, so this is a pin
                            if (isFriendlyPieceAlongRay)
                            {
                                pinRays |= rayMask;
                            }
                            // No friendly piece blocking the attack, so this is a check
                            else
                            {
                                checkRayBitmask |= rayMask;
                                inDoubleCheck = inCheck; // if already in check, then this is double check
                                inCheck = true;
                            }
                            break;
                        }
                        else
                        {
                            // This enemy piece is not able to move in the current direction, and so is blocking any checks/pins
                            break;
                        }
                    }
                }
            }
            // Stop searching for pins if in double check, as the king is the only piece able to move in that case anyway
            if (inDoubleCheck)
            {
                break;
            }
        }

        notPinRays = ~pinRays;

        long opponentKnightAttacks = 0;
        long knights = board.pieceBitboards[PieceHelper.MakePiece(PieceHelper.Knight, board.OpponentColor())];
        long friendlyKingBoard = board.pieceBitboards[PieceHelper.MakePiece(PieceHelper.King, board.MoveColor())];

        while (knights != 0)
        {
            Long[] out = {knights};
            int knightSquare = BitBoardUtility.PopLSB(out);
            knights = out[0];
            long knightAttacks = Bits.KnightAttacks[knightSquare];
            opponentKnightAttacks |= knightAttacks;

            if ((knightAttacks & friendlyKingBoard) != 0)
            {
                inDoubleCheck = inCheck;
                inCheck = true;
                checkRayBitmask |= 1L << knightSquare;
            }
        }

        // Pawn attacks
        PieceList opponentPawns = board.pawns[enemyIndex];
        opponentPawnAttackMap = 0;

        long opponentPawnsBoard = board.pieceBitboards[PieceHelper.MakePiece(PieceHelper.Pawn, board.OpponentColor())];
        opponentPawnAttackMap = BitBoardUtility.PawnAttacks(opponentPawnsBoard, !isWhiteToMove);
        if (BitBoardUtility.ContainsSquare(opponentPawnAttackMap, friendlyKingSquare))
        {
            inDoubleCheck = inCheck; // if already in check, then this is double check
            inCheck = true;
            long possiblePawnAttackOrigins = board.IsWhiteToMove ? Bits.WhitePawnAttacks[friendlyKingSquare] : Bits.BlackPawnAttacks[friendlyKingSquare];
            long pawnCheckMap = opponentPawnsBoard & possiblePawnAttackOrigins;
            checkRayBitmask |= pawnCheckMap;
        }

        int enemyKingSquare = board.KingSquare[enemyIndex];

        opponentAttackMapNoPawns = opponentSlidingAttackMap | opponentKnightAttacks | Bits.KingMoves[enemyKingSquare];
        opponentAttackMap = opponentAttackMapNoPawns | opponentPawnAttackMap;

        if (!inCheck)
        {
            checkRayBitmask = Long.MAX_VALUE;
        }
    }

    // Test if capturing a pawn with en-passant reveals a sliding piece attack against the king
    // Note: this is only used for cases where pawn appears to not be pinned due to opponent pawn being on same rank
    // (therefore only need to check orthogonal sliders)
    boolean InCheckAfterEnPassant(int startSquare, int targetSquare, int epCaptureSquare)
    {
        long enemyOrtho = board.EnemyOrthogonalSliders;

        if (enemyOrtho != 0)
        {
            long maskedBlockers = (allPieces ^ (1L << epCaptureSquare | 1L << startSquare | 1L << targetSquare));
            long rookAttacks = Magic.GetRookAttacks(friendlyKingSquare, maskedBlockers);
            return (rookAttacks & enemyOrtho) != 0;
        }

        return false;
    }
}