package api;

import framework.chess.helpers.BoardHelper;

import java.util.Objects;

public final class Square {
    /// <summary>
    /// Value from 0 to 7 representing files 'a' to 'h'
    /// </summary>
    public int File() {
        return BoardHelper.FileIndex(Index);
    }
    /// <summary>
    /// Value from 0 to 7 representing ranks '1' to '8'
    /// </summary>
    public int Rank() {
        return BoardHelper.RankIndex(Index);
    }
    /// <summary>
    /// Value from 0 to 63. The values map to the board like so:
    /// 0 � 7 : a1 � h1, 8 � 15 : a2 � h2, ..., 56 � 63 : a8 � h8
    /// </summary>
    public final int Index;

    /// <summary>
    /// The algebraic name of the square, e.g. "e4"
    /// </summary>
    public String Name() {
        return BoardHelper.SquareNameFromIndex(Index);
    }

    /// <summary>
    /// Create a square from its algebraic name, e.g. "e4"
    /// </summary>
    public Square(String name)
    {
        Index = BoardHelper.SquareIndexFromName(name);
    }

    /// <summary>
    /// Create a square from an index [0, 63]
    /// </summary>
    public Square(int index)
    {
        Index = index;
    }

    /// <summary>
    /// Create a square from a file and rank [0, 7]
    /// </summary>
    public Square(int file, int rank)
    {
        Index = BoardHelper.IndexFromCoord(file, rank);
    }

    @Override
    public String toString()
    {
        return Name() +  "(Index = " + Index + ", File = " + File() + ", Rank = " + Rank() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Square square)) return false;
        return Index == square.Index;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(Index);
    }
}
