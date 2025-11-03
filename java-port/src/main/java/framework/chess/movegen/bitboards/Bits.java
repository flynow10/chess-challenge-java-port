package framework.chess.movegen.bitboards;

import framework.chess.board.Coord;
import framework.chess.helpers.BoardHelper;

public class Bits {
    public static final long FileA = Long.parseUnsignedLong("101010101010101", 16);
    public static final long FileH = FileA << 7;
    public static final long NotAFile = ~FileA;
    public static final long NotHFile = ~FileH;

    public static final long Rank1 = 0b11111111;
    public static final long Rank2 = Rank1 << (8 * 1);
    public static final long Rank3 = Rank1 << (8 * 2);
    public static final long Rank4 = Rank1 << (8 * 3);
    public static final long Rank5 = Rank1 << (8 * 4);
    public static final long Rank6 = Rank1 << (8 * 5);
    public static final long Rank7 = Rank1 << (8 * 6);
    public static final long Rank8 = Rank1 << (8 * 7);

    public static final long WhiteKingsideMask = 1L << BoardHelper.f1 | 1L << BoardHelper.g1;
    public static final long BlackKingsideMask = 1L << BoardHelper.f8 | 1L << BoardHelper.g8;

    public static final long WhiteQueensideMask2 = 1L << BoardHelper.d1 | 1L << BoardHelper.c1;
    public static final long BlackQueensideMask2 = 1L << BoardHelper.d8 | 1L << BoardHelper.c8;

    public static final long WhiteQueensideMask = WhiteQueensideMask2 | 1L << BoardHelper.b1;
    public static final long BlackQueensideMask = BlackQueensideMask2 | 1L << BoardHelper.b8;

    public static final long[] WhitePassedPawnMask;
    public static final long[] BlackPassedPawnMask;

    // A pawn on 'e4' for example, is considered supported by any pawn on
    // squares: d3, d4, f3, f4
    public static final long[] WhitePawnSupportMask;
    public static final long[] BlackPawnSupportMask;

    public static final long[] FileMask;
    public static final long[] AdjacentFileMasks;

    // 3x3 mask (except along edges of course)
    public static final long[] KingSafetyMask;

    // Mask of 'forward' square. For example, from e4 the forward squares for white are: [e5, e6, e7, e8]
    public static final long[] WhiteForwardFileMask;
    public static final long[] BlackForwardFileMask;

    // Mask of three consecutive files centred at given file index.
    // For example, given file '3', the mask would contains files [2,3,4].
    // Note that for edge files, such as file 0, it would contain files [0,1,2]
    public static final long[] TripleFileMask;


    public static final long[] KnightAttacks;
    public static final long[] KingMoves;
    public static final long[] WhitePawnAttacks;
    public static final long[] BlackPawnAttacks;

    static {
        FileMask = new long[8];
        AdjacentFileMasks = new long[8];

        for (int i = 0; i < 8; i++)
        {
            FileMask[i] = FileA << i;
            long left = i > 0 ? FileA << (i - 1) : 0;
            long right = i < 7 ? FileA << (i + 1) : 0;
            AdjacentFileMasks[i] = left | right;
        }

        TripleFileMask = new long[8];
        for (int i = 0; i < 8; i++)
        {
            int clampedFile = Clamp(i, 1, 6);
            TripleFileMask[i] = FileMask[clampedFile] | AdjacentFileMasks[clampedFile];
        }

        WhitePassedPawnMask = new long[64];
        BlackPassedPawnMask = new long[64];
        WhitePawnSupportMask = new long[64];
        BlackPawnSupportMask = new long[64];
        WhiteForwardFileMask = new long[64];
        BlackForwardFileMask = new long[64];

        for (int square = 0; square < 64; square++)
        {
            int file = BoardHelper.FileIndex(square);
            int rank = BoardHelper.RankIndex(square);
            long adjacentFiles = FileA << Math.max(0, file - 1) | FileA << Math.min(7, file + 1);
            // Passed pawn mask
            long whiteForwardMask = ~((Long.MAX_VALUE) >> (64 - 8 * (rank + 1)));
            long blackForwardMask = ((1L << 8 * rank) - 1);

            WhitePassedPawnMask[square] = (FileA << file | adjacentFiles) & whiteForwardMask;
            BlackPassedPawnMask[square] = (FileA << file | adjacentFiles) & blackForwardMask;
            // Pawn support mask
            long adjacent = (1L << (square - 1) | 1L << (square + 1)) & adjacentFiles;
            WhitePawnSupportMask[square] = adjacent | BitBoardUtility.Shift(adjacent, -8);
            BlackPawnSupportMask[square] = adjacent | BitBoardUtility.Shift(adjacent, +8);

            WhiteForwardFileMask[square] = whiteForwardMask & FileMask[file];
            BlackForwardFileMask[square] = blackForwardMask & FileMask[file];
        }




        KnightAttacks = new long[64];
        KingMoves = new long[64];
        WhitePawnAttacks = new long[64];
        BlackPawnAttacks = new long[64];

        for (int y = 0; y < 8; y++)
        {
            for (int x = 0; x < 8; x++)
            {
                ProcessSquare(x, y);
            }
        }


        KingSafetyMask = new long[64];
        for (int i = 0; i < 64; i++)
        {
            KingSafetyMask[i] = KingMoves[i] | (1L << i);
        }
    }

    static int Clamp(int a, int min, int max) {
        return Math.min(Math.max(a, min), max);
    }

    static void ProcessSquare(int x, int y)
    {
        Coord[] orthoDir = { new Coord(-1, 0), new Coord(0, 1),  new Coord(1, 0), new Coord(0, -1) };
        Coord[] diagDir = { new Coord(-1, -1), new Coord(-1, 1), new Coord(1, 1), new Coord(1, -1) };
        Coord[] knightJumps = { new Coord(-2, -1), new Coord(-2, 1), new Coord(-1, 2), new Coord(1, 2), new Coord(2, 1), new Coord(2, -1), new Coord(1, -2), new Coord(-1, -2) };
        int squareIndex = y * 8 + x;

        for (int dirIndex = 0; dirIndex < 4; dirIndex++)
        {
            int[] validOut = new int[1];
            // Orthogonal and diagonal directions
            for (int dst = 1; dst < 8; dst++)
            {
                int orthoX = x + orthoDir[dirIndex].fileIndex * dst;
                int orthoY = y + orthoDir[dirIndex].rankIndex * dst;
                int diagX = x + diagDir[dirIndex].fileIndex * dst;
                int diagY = y + diagDir[dirIndex].rankIndex * dst;

                if (ValidSquareIndex(orthoX, orthoY, validOut))
                {
                    if (dst == 1)
                    {
                        KingMoves[squareIndex] |= 1L << validOut[0];
                    }
                }

                if (ValidSquareIndex(diagX, diagY, validOut))
                {
                    if (dst == 1)
                    {
                        KingMoves[squareIndex] |= 1L << validOut[0];
                    }
                }
            }

            // Knight jumps
            for (int i = 0; i < knightJumps.length; i++)
            {
                int knightX = x + knightJumps[i].fileIndex;
                int knightY = y + knightJumps[i].rankIndex;
                if (ValidSquareIndex(knightX, knightY, validOut))
                {
                    KnightAttacks[squareIndex] |= 1L << validOut[0];
                }
            }

            // Pawn attacks
            

            if (ValidSquareIndex(x + 1, y + 1, validOut))
            {
                WhitePawnAttacks[squareIndex] |= 1L << validOut[0];
            }
            if (ValidSquareIndex(x - 1, y + 1, validOut))
            {
                WhitePawnAttacks[squareIndex] |= 1L << validOut[0];
            }


            if (ValidSquareIndex(x + 1, y - 1, validOut))
            {
                BlackPawnAttacks[squareIndex] |= 1L << validOut[0];
            }
            if (ValidSquareIndex(x - 1, y - 1, validOut))
            {
                BlackPawnAttacks[squareIndex] |= 1L << validOut[0];
            }


        }

    }

    static boolean ValidSquareIndex(int x, int y, int[] index)
    {
        index[0] = y * 8 + x;
        return x >= 0 && x < 8 && y >= 0 && y < 8;
    }
}
