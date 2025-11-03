package framework.chess.movegen.magics;

import framework.chess.board.Coord;
import framework.chess.helpers.BoardHelper;
import framework.chess.movegen.bitboards.BitBoardUtility;

import java.util.ArrayList;
import java.util.List;

public class MagicHelper
{
    public static long[] CreateAllBlockerBitboards(long movementMask)
    {
        // Create a list of the indices of the bits that are set in the movement mask
        List<Integer> moveSquareIndices = new ArrayList<>();
        for (int i = 0; i < 64; i++)
        {
            if (((movementMask >> i) & 1) == 1)
            {
                moveSquareIndices.add(i);
            }
        }

        // Calculate total number of different bitboards (one for each possible arrangement of pieces)
        int numPatterns = 1 << moveSquareIndices.size(); // 2^n
        long[] blockerBitboards = new long[numPatterns];

        // Create all bitboards
        for (int patternIndex = 0; patternIndex < numPatterns; patternIndex++)
        {
            for (int bitIndex = 0; bitIndex < moveSquareIndices.size(); bitIndex++)
            {
                int bit = (patternIndex >> bitIndex) & 1;
                blockerBitboards[patternIndex] |= (long)bit << moveSquareIndices.get(bitIndex);
            }
        }

        return blockerBitboards;
    }


    public static long CreateMovementMask(int squareIndex, boolean ortho)
    {
        long mask = 0;
        Coord[] directions = ortho ? BoardHelper.RookDirections : BoardHelper.BishopDirections;
        Coord startCoord = new Coord(squareIndex);

        for (Coord dir : directions)
        {
            for (int dst = 1; dst < 8; dst++)
            {
                Coord coord =  Coord.Add(startCoord, Coord.Mul(dir, dst));
                Coord nextCoord = Coord.Add(startCoord, Coord.Mul(dir, dst + 1));

                if (nextCoord.IsValidSquare())
                {
                    mask = BitBoardUtility.SetSquare(mask, coord.SquareIndex());
                }
                else { break; }
            }
        }
        return mask;
    }

    public static long LegalMoveBitboardFromBlockers(int startSquare, long blockerBitboard, boolean ortho)
    {
        long bitboard = 0;

        Coord[] directions = ortho ? BoardHelper.RookDirections : BoardHelper.BishopDirections;
        Coord startCoord = new Coord(startSquare);

        for (Coord dir : directions)
        {
            for (int dst = 1; dst < 8; dst++)
            {
                Coord coord = Coord.Add(startCoord, Coord.Mul(dir, dst));

                if (coord.IsValidSquare())
                {
                    bitboard = BitBoardUtility.SetSquare(bitboard, coord.SquareIndex());
                    if (BitBoardUtility.ContainsSquare(blockerBitboard, coord.SquareIndex()))
                    {
                        break;
                    }
                }
                else { break; }
            }
        }

        return bitboard;
    }
}