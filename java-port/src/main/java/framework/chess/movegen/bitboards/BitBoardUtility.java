package framework.chess.movegen.bitboards;

public class BitBoardUtility {
    // Get index of least significant set bit in given 64bit value. Also clears the bit to zero.
    public static int PopLSB(Long[] b)
    {
        int i = Long.numberOfTrailingZeros(b[0]);
        b[0] &= (b[0] - 1);
        return i;
    }

    public static int PopCount(long x)
    {
        return Long.bitCount(x);
    }

    public static long SetSquare(long bitboard, int squareIndex)
    {
        return bitboard | 1L << squareIndex;
    }

    public static long ClearSquare(long bitboard, int squareIndex)
    {
        return bitboard & ~(1L << squareIndex);
    }


    public static long ToggleSquare(long bitboard, int squareIndex)
    {
        return bitboard ^ 1L << squareIndex;
    }

    public static long ToggleSquares(long bitboard, int squareA, int squareB)
    {
        return bitboard ^ (1L << squareA | 1L << squareB);
    }

    public static boolean ContainsSquare(long bitboard, int square)
    {
        return ((bitboard >> square) & 1) != 0;
    }

    public static long PawnAttacks(long pawnBitboard, boolean isWhite)
    {
        // Pawn attacks are calculated like so: (example given with white to move)

        // The first half of the attacks are calculated by shifting all pawns north-east: northEastAttacks = pawnBitboard << 9
        // Note that pawns on the h file will be wrapped around to the a file, so then mask out the a file: northEastAttacks &= notAFile
        // (Any pawns that were originally on the a file will have been shifted to the b file, so a file should be empty).

        // The other half of the attacks are calculated by shifting all pawns north-west. This time the h file must be masked out.
        // Combine the two halves to get a bitboard with all the pawn attacks: northEastAttacks | northWestAttacks

        if (isWhite)
        {
            return ((pawnBitboard << 9) & Bits.NotAFile) | ((pawnBitboard << 7) & Bits.NotHFile);
        }

        return ((pawnBitboard >> 7) & Bits.NotAFile) | ((pawnBitboard >> 9) & Bits.NotHFile);
    }


    public static long Shift(long bitboard, int numSquaresToShift)
    {
        if (numSquaresToShift > 0)
        {
            return bitboard << numSquaresToShift;
        }
        else
        {
            return bitboard >> -numSquaresToShift;
        }

    }

    public static long ProtectedPawns(long pawns, boolean isWhite)
    {
        long attacks = PawnAttacks(pawns, isWhite);
        return attacks & pawns;
    }

    public static long LockedPawns(long whitePawns, long blackPawns)
    {
        long pushUp = whitePawns << 8;
        long pushDown = blackPawns >> 8;
        return (whitePawns & pushDown) | (blackPawns & pushUp);
    }
}
