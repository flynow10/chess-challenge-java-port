package api;

public class Timer {
    /// <summary>
    /// The amount of time (in milliseconds) that each player started the game with
    /// </summary>
    public final int GameStartTimeMilliseconds;

    /// <summary>
    /// The amount of time (in milliseconds) that gets added to the clock after each turn
    /// </summary>
    public final int IncrementMilliseconds;

    /// <summary>
    /// Amount of time elapsed since the current player started thinking (in milliseconds)
    /// </summary>
    public int MillisecondsElapsedThisTurn() {
        return (int) ((System.nanoTime() - startTime)/1e6);
    }

    /// <summary>
    /// Amount of time left on the clock for the current player (in milliseconds)
    /// </summary>
    public int MillisecondsRemaining() {
        return Math.max(0, millisRemainingAtStartOfTurn - MillisecondsElapsedThisTurn());
    }

    /// <summary>
    /// Amount of time left on the clock for the other player (in milliseconds)
    /// </summary>
    public final int OpponentMillisecondsRemaining;

    final long startTime;
    final int millisRemainingAtStartOfTurn;

    public Timer(int millisRemaining)
    {
        millisRemainingAtStartOfTurn = millisRemaining;
        startTime = System.nanoTime();
        GameStartTimeMilliseconds = 0;
        IncrementMilliseconds = 0;
        OpponentMillisecondsRemaining = 0;
    }

    public Timer(int remainingMs, int opponentRemainingMs, int startingMs) {
        this(remainingMs, opponentRemainingMs, startingMs, 0);
    }

    public Timer(int remainingMs, int opponentRemainingMs, int startingMs, int incrementMs)
    {
        millisRemainingAtStartOfTurn = remainingMs;
        startTime = System.nanoTime();
        GameStartTimeMilliseconds = startingMs;
        OpponentMillisecondsRemaining = opponentRemainingMs;
        IncrementMilliseconds = incrementMs;
    }

    @Override
    public String toString()
    {
        return "Game start time: " + GameStartTimeMilliseconds + " ms. Turn elapsed time: " + MillisecondsElapsedThisTurn() + " ms. My time remaining: " + MillisecondsRemaining() + " Opponent time remaining: " + OpponentMillisecondsRemaining + " ms.";
    }
}
