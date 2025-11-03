package framework.application.players;

import api.IChessBot;
import framework.application.core.ChallengeController;
import framework.chess.board.Move;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class ChessPlayer {
    public final ChallengeController.PlayerType PlayerType;
    public final IChessBot Bot;
    public final HumanPlayer Human;

    double secondsElapsed;
    int incrementAddedMs;
    int baseTimeMs;

    public ChessPlayer(Object instance, ChallengeController.PlayerType type) {
        this(instance, type, Integer.MAX_VALUE);
    }

    public ChessPlayer(Object instance, ChallengeController.PlayerType type, int baseTimeMs) {
        PlayerType = type;
        Bot = instance instanceof IChessBot bot ? bot : null;
        Human = instance instanceof HumanPlayer human ? human : null;
        this.baseTimeMs = baseTimeMs;
    }

    public boolean IsHuman() {
        return Human != null;
    }
    public boolean IsBot() {
        return Bot != null;
    }

    public void UpdateClock(double dt)
    {
        secondsElapsed += dt;
    }

    public void AddIncrement(int incrementMs)
    {
        incrementAddedMs += incrementMs;
    }

    public int TimeRemainingMs()
    {
        if (baseTimeMs == Integer.MAX_VALUE)
        {
            return baseTimeMs;
        }
        return (int)Math.ceil(Math.max(0, baseTimeMs - secondsElapsed * 1000.0 + incrementAddedMs));
    }

    public void SubscribeToMoveChosenEventIfHuman(Consumer<Move> action)
    {
        if (Human != null)
        {
            Human.MoveChosen.add(action);
        }
    }
}
