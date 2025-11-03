package framework.chess.movegen.magics;
import static framework.chess.movegen.magics.PrecomputedMagics.*;

public class Magic
{
    // Rook and bishop mask bitboards for each origin square.
    // A mask is simply the legal moves available to the piece from the origin square
    // (on an empty board), except that the moves stop 1 square before the edge of the board.
    public static final long[] RookMask;
    public static final long[] BishopMask;

    public static final long[][] RookAttacks;
    public static final long[][] BishopAttacks;


    public static long GetSliderAttacks(int square, long blockers, boolean ortho)
    {
        return ortho ? GetRookAttacks(square, blockers) : GetBishopAttacks(square, blockers);
    }

    public static long GetRookAttacks(int square, long blockers)
    {
        long key = ((blockers & RookMask[square]) * RookMagics[square]) >>> RookShifts[square];
        return RookAttacks[square][Math.toIntExact(key)];
    }

    public static long GetBishopAttacks(int square, long blockers)
    {
        long key = ((blockers & BishopMask[square]) * BishopMagics[square]) >>> BishopShifts[square];
        return BishopAttacks[square][Math.toIntExact(key)];
    }


    static
    {
        RookMask = new long[64];
        BishopMask = new long[64];

        for (int squareIndex = 0; squareIndex < 64; squareIndex++)
        {
            RookMask[squareIndex] = MagicHelper.CreateMovementMask(squareIndex, true);
            BishopMask[squareIndex] = MagicHelper.CreateMovementMask(squareIndex, false);
        }

        RookAttacks = new long[64][];
        BishopAttacks = new long[64][];

        for (int i = 0; i < 64; i++)
        {
            RookAttacks[i] = CreateTable(i, true, RookMagics[i], RookShifts[i]);
            BishopAttacks[i] = CreateTable(i, false, BishopMagics[i], BishopShifts[i]);
        }

    }

    static long[] CreateTable(int square, boolean rook, long magic, int leftShift)
    {
        int numBits = 64 - leftShift;
        int lookupSize = 1 << numBits;
        long[] table = new long[lookupSize];

        long movementMask = MagicHelper.CreateMovementMask(square, rook);
        long[] blockerPatterns = MagicHelper.CreateAllBlockerBitboards(movementMask);

        for (long pattern : blockerPatterns)
        {
            long index = (pattern * magic) >>> leftShift;
            long moves = MagicHelper.LegalMoveBitboardFromBlockers(square, pattern, rook);
            table[Math.toIntExact(index)] = moves;
        }

        return table;
    }

}