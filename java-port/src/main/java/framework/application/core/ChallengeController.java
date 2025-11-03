package framework.application.core;

import api.Timer;
import evilbot.EvilBot;
import framework.application.players.ChessPlayer;
import framework.application.players.HumanPlayer;
import framework.chess.board.Board;
import framework.chess.board.Move;
import framework.chess.helpers.FenUtility;
import framework.chess.helpers.MoveHelper;
import framework.chess.movegen.MoveGenerator;
import framework.chess.result.Arbiter;
import framework.chess.result.GameResult;
import mybot.MyBot;

import java.util.Random;

import static framework.application.core.Settings.*;

public class ChallengeController {
    public enum PlayerType {
        Human,
        MyBot,
        EvilBot
    }

    final Random rng;
    int gameID;
    boolean isPlaying;
    Board board;

    public ChessPlayer PlayerWhite;
    public ChessPlayer PlayerBlack;

    float lastMoveMadeTime;
    boolean isWaitingToPlayMove;
    Move moveToPlay;
    float playMoveTime;
    public boolean HumanWasWhiteLastGame;

    // Bot match state
    final String[] botMatchStartFens = {FenUtility.StartPositionFEN};
    int botMatchGameIndex;
    public BotMatchStats BotStatsA;
    public BotMatchStats BotStatsB;
    boolean botAPlaysWhite;


    // Bot task
//    AutoResetEvent botTaskWaitHandle;
    boolean hasBotTaskException;
    Exception botExInfo;

    // Other
    final MoveGenerator moveGenerator;
//    final int tokenCount;
//    final int debugTokenCount;
    final StringBuilder pgns;

    public ChallengeController() {
        rng = new Random();
        moveGenerator = new MoveGenerator();
        board = new Board();
        pgns = new StringBuilder();

        BotStatsA = new BotMatchStats("IBot");
        BotStatsB = new BotMatchStats("IBot");
        StartNewGame(PlayerType.Human, PlayerType.MyBot);
    }

    public void StartNewGame(PlayerType whiteType, PlayerType blackType)
    {
        // End any ongoing game
        EndGame(GameResult.DrawByArbiter, false, false);
        gameID = rng.nextInt();

        // Stop prev task and create a new one
//        if (RunBotsOnSeparateThread)
//        {
//            // Allow task to terminate
//            botTaskWaitHandle.Set();
//            // Create new task
//            botTaskWaitHandle = new AutoResetEvent(false);
//            Task.Factory.StartNew(BotThinkerThread, TaskCreationOptions.LongRunning);
//        }
        // Board Setup
        board = new Board();
        boolean isGameWithHuman = whiteType == PlayerType.Human || blackType == PlayerType.Human;
        int fenIndex = isGameWithHuman ? 0 : botMatchGameIndex / 2;
        board.LoadPosition(botMatchStartFens[fenIndex % botMatchStartFens.length]);

        // Player Setup
        PlayerWhite = CreatePlayer(whiteType);
        PlayerBlack = CreatePlayer(blackType);
        PlayerWhite.SubscribeToMoveChosenEventIfHuman(this::OnMoveChosen);
        PlayerBlack.SubscribeToMoveChosenEventIfHuman(this::OnMoveChosen);

        PrintBoard();
        // Start
        isPlaying = true;
        NotifyTurnToMove();
    }

    Move GetBotMove()
    {
        api.Board botBoard = new api.Board(board);
        try
        {
            Timer timer = new Timer(PlayerToMove().TimeRemainingMs(), PlayerNotOnMove().TimeRemainingMs(), GameDurationMilliseconds, IncrementMilliseconds);
            api.Move move = PlayerToMove().Bot.Think(botBoard, timer);
            return new Move(move.RawValue());
        }
        catch (Exception e)
        {
            System.out.println("An error occurred while bot was thinking.\n" + e);
            hasBotTaskException = true;
            botExInfo = e;
        }
        return Move.NullMove();
    }

    void NotifyTurnToMove()
    {
        //playerToMove.NotifyTurnToMove(board);
        if (PlayerToMove().IsHuman())
        {
            PlayerToMove().Human.SetPosition(FenUtility.CurrentFen(board));
            PlayerToMove().Human.NotifyTurnToMove();
        }
        else
        {
//            if (RunBotsOnSeparateThread)
//            {
//                botTaskWaitHandle.Set();
//            }
//            else
//            {
                double startThinkTime = System.nanoTime();
                var move = GetBotMove();
                double thinkDuration = (System.nanoTime() - startThinkTime)/1e6;
                PlayerToMove().UpdateClock(thinkDuration);
                OnMoveChosen(move);
//            }
        }
    }

    ChessPlayer CreatePlayer(PlayerType type)
    {
        return switch(type)
        {
            case MyBot -> new ChessPlayer(new MyBot(), type, GameDurationMilliseconds);
            case EvilBot -> new ChessPlayer(new EvilBot(), type, GameDurationMilliseconds);
            default -> new ChessPlayer(new HumanPlayer(), type);
        };
    }

    void OnMoveChosen(Move chosenMove)
    {
        if (IsLegal(chosenMove))
        {
            PlayerToMove().AddIncrement(IncrementMilliseconds);
            if (PlayerToMove().IsBot())
            {
                moveToPlay = chosenMove;
                PlayMove(moveToPlay);
//                isWaitingToPlayMove = true;
//                playMoveTime = lastMoveMadeTime + MinMoveDelay;
            }
            else
            {
                PlayMove(chosenMove);
            }
        }
        else
        {
            String moveName = MoveHelper.GetMoveNameUCI(chosenMove);
            String log = "Illegal move: " + moveName + " in position: " + FenUtility.CurrentFen(board);
            System.out.println(log);
            GameResult result = PlayerToMove() == PlayerWhite ? GameResult.WhiteIllegalMove : GameResult.BlackIllegalMove;
            EndGame(result);
        }
    }

    void PlayMove(Move move)
    {
        if (isPlaying)
        {
            board.MakeMove(move, false);

            GameResult result = Arbiter.GetGameState(board);
            if (result == GameResult.InProgress)
            {
                PrintBoard();
                NotifyTurnToMove();
            }
            else
            {
                EndGame(result);
                PrintBoard();
            }
        }
    }

    void EndGame(GameResult result) {
        EndGame(result, true, true);
    }

    void EndGame(GameResult result, boolean log, boolean autoStartNextBotMatch)
    {
        if (isPlaying)
        {
            isPlaying = false;
            isWaitingToPlayMove = false;
            gameID = -1;

            if (log)
            {
                System.out.println("Game Over: " + result);
            }

//            string pgn = PGNCreator.CreatePGN(board, result, GetPlayerName(PlayerWhite), GetPlayerName(PlayerBlack));
//            pgns.AppendLine(pgn);

            // If 2 bots playing each other, start next game automatically.
            if (PlayerWhite.IsBot() && PlayerBlack.IsBot())
            {
                UpdateBotMatchStats(result);
                botMatchGameIndex++;
                int numGamesToPlay = botMatchStartFens.length * 2;

                if (botMatchGameIndex < numGamesToPlay && autoStartNextBotMatch)
                {
                    botAPlaysWhite = !botAPlaysWhite;
//                    int startNextGameDelayMs = 600;
//                    System.Timers.Timer autoNextTimer = new(startNextGameDelayMs);
//                    int originalGameID = gameID;
//                    autoNextTimer.Elapsed += (s, e) => AutoStartNextBotMatchGame(originalGameID, autoNextTimer);
//                    autoNextTimer.AutoReset = false;
//                    autoNextTimer.Start();

                }
                else if (autoStartNextBotMatch)
                {
                    System.out.println("Match finished");
                }
            }
        }
    }

    void UpdateBotMatchStats(GameResult result)
    {
        UpdateStats(BotStatsA, botAPlaysWhite, result);
        UpdateStats(BotStatsB, !botAPlaysWhite, result);
    }

    void UpdateStats(BotMatchStats stats, boolean isWhiteStats, GameResult result)
    {
        // Draw
        if (Arbiter.IsDrawResult(result))
        {
            stats.NumDraws++;
        }
        // Win
        else if (Arbiter.IsWhiteWinsResult(result) == isWhiteStats)
        {
            stats.NumWins++;
        }
        // Loss
        else
        {
            stats.NumLosses++;
            stats.NumTimeouts += (result == GameResult.WhiteTimeout || result == GameResult.BlackTimeout) ? 1 : 0;
            stats.NumIllegalMoves += (result == GameResult.WhiteIllegalMove || result == GameResult.BlackIllegalMove) ? 1 : 0;
        }
    }

    ChessPlayer PlayerToMove() {
        return board.IsWhiteToMove ? PlayerWhite : PlayerBlack;
    }
    ChessPlayer PlayerNotOnMove() {
        return board.IsWhiteToMove ? PlayerBlack : PlayerWhite;
    }

    public int TotalGameCount() {
        return botMatchStartFens.length * 2;
    }
    public int CurrGameNumber() {
        return Math.min(TotalGameCount(), botMatchGameIndex + 1);
    }

    boolean IsLegal(Move givenMove)
    {
        var moves = moveGenerator.GenerateMoves(board);
        for (var legalMove : moves)
        {
            if (givenMove.Value() == legalMove.Value())
            {
                return true;
            }
        }

        return false;
    }

    void PrintBoard() {
        api.Board apiBoard = new api.Board(board);
        System.out.println(apiBoard);
    }

    public static class BotMatchStats
    {
        public String BotName;
        public int NumWins;
        public int NumLosses;
        public int NumDraws;
        public int NumTimeouts;
        public int NumIllegalMoves;

        public BotMatchStats(String name) {
            BotName = name;
        }


    }
}
