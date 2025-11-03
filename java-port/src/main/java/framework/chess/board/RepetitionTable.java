package framework.chess.board;

import java.util.Collections;

public class RepetitionTable
{
    final long[] hashes;
    final int[] startIndices;
    int count;

    public RepetitionTable()
    {
        int size = 1024;
        hashes = new long[size - 1];
        startIndices = new int[size];
    }

    public void Init(Board board)
    {
        Long[] initialHashes = board.RepetitionPositionHistory.stream().sorted(Collections.reverseOrder()).toArray(Long[]::new);
        count = initialHashes.length;

        for (int i = 0; i < initialHashes.length; i++)
        {
            hashes[i] = initialHashes[i];
            startIndices[i] = 0;
        }
        startIndices[count] = 0;
    }


    public void Push(long hash, boolean reset)
    {
        // Check bounds just in case
        if (count < hashes.length)
        {
            hashes[count] = hash;
            startIndices[count + 1] = reset ? count : startIndices[count];
            count++;
        }
    }

    public void TryPop()
    {
        count = Math.max(0, count - 1);
    }

    public boolean Contains(long h)
    {
        int s = startIndices[count];
        // up to count-1 so that curr position is not counted
        for (int i = s; i < count - 1; i++)
        {
            if (hashes[i] == h)
            {
                return true;
            }
        }
        return false;
    }
}