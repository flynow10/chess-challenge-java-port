package api;

import framework.chess.movegen.bitboards.BitBoardUtility;
import framework.chess.movegen.bitboards.Bits;
import framework.chess.movegen.magics.Magic;
import framework.chess.movegen.magics.PrecomputedMagics;

/// <summary>
/// Helper class for working with bitboards.
/// Bitboards are represented with the long type (unsigned 64 bit integer).
/// </summary>
public class BitboardHelper
{
    /// <summary>
    /// Set the given square on the bitboard to 1.
    /// </summary>
    public static long SetSquare(long bitboard, Square square)
    {
        return bitboard | 1L << square.Index;
    }
    /// <summary>
    /// Clear the given square on the bitboard to 0.
    /// </summary>
    public static long ClearSquare(long bitboard, Square square)
    {
        return bitboard & ~(1L << square.Index);
    }

    /// <summary>
    /// Toggle the given square on the bitboard between 0 and 1.
    /// </summary>
    public static long ToggleSquare(long bitboard, Square square)
    {
        return bitboard ^ 1L << square.Index;
    }

    /// <summary>
    /// Returns true if the given square is set to 1 on the bitboard, otherwise false.
    /// </summary>
    public static boolean SquareIsSet(long bitboard, Square square)
    {
        return ((bitboard >> square.Index) & 1) != 0;
    }


    /// <summary>
    /// Returns index of the first bit that is set to 1. The bit will also be cleared to zero.
    /// This can be useful for efficiently iterating over all the set squares in a bitboard.
    /// </summary>
//    public static int ClearAndGetIndexOfLSB(long bitboard)
//    {
//        return BitBoardUtility.PopLSB(ref bitboard);
//    }

    /// <summary>
    /// Returns the number of bits that set to 1 in the given bitboard.
    /// </summary>
    public static int GetNumberOfSetBits(long bitboard)
    {
        return BitBoardUtility.PopCount(bitboard);
    }

    /// <summary>
    /// Returns a bitboard where each bit that is set to 1 represents a square that the given piece type is
    /// able to attack. These attacks are calculated from the given square, and take the given board state into
    /// account (so queen, rook, and bishop attacks will be blocked by pieces that are in the way).
    /// The isWhite parameter determines the direction of pawn captures.
    /// </summary>
    public static long GetPieceAttacks(PieceType pieceType, Square square, Board board, boolean isWhite)
    {
        return switch(pieceType)
        {
            case Pawn -> GetPawnAttacks(square, isWhite);
                    case Knight -> GetKnightAttacks(square);
                    case Bishop -> GetBishopAttacks(square, board.AllPiecesBitboard());
                    case Rook -> GetRookAttacks(square, board.AllPiecesBitboard());
                    case Queen -> GetQueenAttacks(square, board.AllPiecesBitboard());
                    case King -> GetKingAttacks(square);
            default -> 0;
        };
    }

    /// <summary>
    /// Returns a bitboard where each bit that is set to 1 represents a square that the given piece type is
    /// able to attack. These attacks are calculated from the given square, and take the given blockers into
    /// account (so queen, rook, and bishop attacks will be blocked by pieces that are in the way).
    /// The isWhite parameter determines the direction of pawn captures.
    /// </summary>
    public static long GetPieceAttacks(PieceType pieceType, Square square, long blockers, boolean isWhite)
    {
        return switch(pieceType)
        {
            case Pawn -> GetPawnAttacks(square, isWhite);
                    case Knight -> GetKnightAttacks(square);
                    case Bishop -> GetBishopAttacks(square, blockers);
                    case Rook -> GetRookAttacks(square, blockers);
                    case Queen -> GetQueenAttacks(square, blockers);
                    case King -> GetKingAttacks(square);
                    default -> 0;
        };
    }

    /// <summary>
    /// Returns a bitboard where each bit that is set to 1 represents a square that the given
    /// sliding piece type is able to attack. These attacks are calculated from the given square,
    /// and take the given board state into account (so attacks will be blocked by pieces that are in the way).
    /// Valid only for sliding piece types (queen, rook, and bishop).
    /// </summary>
    public static long GetSliderAttacks(PieceType pieceType, Square square, Board board)
    {
        return switch(pieceType)
        {
            case Rook -> GetRookAttacks(square, board.AllPiecesBitboard());
                    case Bishop -> GetBishopAttacks(square, board.AllPiecesBitboard());
                    case Queen -> GetQueenAttacks(square, board.AllPiecesBitboard());
            default -> 0;
        };
    }

    /// <summary>
    /// Returns a bitboard where each bit that is set to 1 represents a square that the given
    /// sliding piece type is able to attack. These attacks are calculated from the given square,
    /// and take the given blocker bitboard into account (so attacks will be blocked by pieces that are in the way).
    /// Valid only for sliding piece types (queen, rook, and bishop).
    /// </summary>
    public static long GetSliderAttacks(PieceType pieceType, Square square, long blockers)
    {
        return switch(pieceType)
        {
            case Rook -> GetRookAttacks(square, blockers);
                    case Bishop -> GetBishopAttacks(square, blockers);
                    case Queen -> GetQueenAttacks(square, blockers);
            default -> 0;
        };
    }
    /// <summary>
    /// Gets a bitboard of squares that a knight can attack from the given square.
    /// </summary>
    public static long GetKnightAttacks(Square square) {
        return Bits.KnightAttacks[square.Index];
    }
    /// <summary>
    /// Gets a bitboard of squares that a king can attack from the given square.
    /// </summary>
    public static long GetKingAttacks(Square square) {
        return Bits.KingMoves[square.Index];
    }

    /// <summary>
    /// Gets a bitboard of squares that a pawn (of the given colour) can attack from the given square.
    /// </summary>
    public static long GetPawnAttacks(Square square, boolean isWhite)
    {
        return isWhite ? Bits.WhitePawnAttacks[square.Index] : Bits.BlackPawnAttacks[square.Index];
    }

//    /// <summary>
//    /// A debug function for visualizing bitboards.
//    /// Highlights the squares that are set to 1 in the given bitboard with a red colour.
//    /// Highlights the squares that are set to 0 in the given bitboard with a blue colour.
//    /// </summary>
//    public static void VisualizeBitboard(long bitboard)
//    {
//        BitboardDebugState.BitboardDebugVisualizationRequested = true;
//        BitboardDebugState.BitboardToVisualize = bitboard;
//    }
//
//    /// <summary>
//    /// Clears the bitboard debug visualization
//    /// </summary>
//    public static void StopVisualizingBitboard() {
//        BitboardDebugState.BitboardDebugVisualizationRequested = false;
//    }

    static long GetRookAttacks(Square square, long blockers)
    {
        long mask = Magic.RookMask[square.Index];
        long magic = PrecomputedMagics.RookMagics[square.Index];
        int shift = PrecomputedMagics.RookShifts[square.Index];

        long key = ((blockers & mask) * magic) >> shift;
        return Magic.RookAttacks[square.Index][Math.toIntExact(key)];
    }

    static long GetBishopAttacks(Square square, long blockers)
    {
        long mask = Magic.BishopMask[square.Index];
        long magic = PrecomputedMagics.BishopMagics[square.Index];
        int shift = PrecomputedMagics.BishopShifts[square.Index];

        long key = ((blockers & mask) * magic) >> shift;
        return Magic.BishopAttacks[square.Index][Math.toIntExact(key)];
    }

    static long GetQueenAttacks(Square square, long blockers)
    {
        return GetRookAttacks(square, blockers) | GetBishopAttacks(square, blockers);
    }
}