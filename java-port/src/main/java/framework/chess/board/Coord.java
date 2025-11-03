package framework.chess.board;

import framework.chess.helpers.BoardHelper;

public class Coord implements Comparable<Coord> {
    public final int fileIndex;
    public final int rankIndex;

    public Coord(int fileIndex, int rankIndex)
    {
        this.fileIndex = fileIndex;
        this.rankIndex = rankIndex;
    }

    public Coord(int squareIndex)
    {
        this.fileIndex = BoardHelper.FileIndex(squareIndex);
        this.rankIndex = BoardHelper.RankIndex(squareIndex);
    }

    public boolean IsLightSquare()
    {
        return (fileIndex + rankIndex) % 2 != 0;
    }

    @Override
    public int compareTo(Coord other) {
        return (fileIndex == other.fileIndex && rankIndex == other.rankIndex) ? 0 : 1;
    }

    public boolean IsValidSquare() {
        return fileIndex >= 0 && fileIndex < 8 && rankIndex >= 0 && rankIndex < 8;
    }

    public int SquareIndex() {
        return BoardHelper.IndexFromCoord(this);
    }

    public static Coord Add(Coord a, Coord b) {
        return new Coord(a.fileIndex + b.fileIndex, a.rankIndex + b.rankIndex);
    }

    public static Coord Sub(Coord a, Coord b) {
        return new Coord(a.fileIndex - b.fileIndex, a.rankIndex - b.rankIndex);
    }

    public static Coord Mul(Coord a, int m) {
        return new Coord(a.fileIndex * m, a.rankIndex * m);
    }
}
