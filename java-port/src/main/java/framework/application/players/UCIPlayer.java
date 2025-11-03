package framework.application.players;

import api.IChessBot;
import api.Timer;
import evilbot.EvilBot;
import framework.application.core.Settings;
import framework.chess.board.Board;
import framework.chess.board.Move;
import framework.chess.helpers.MoveHelper;
import mybot.MyBot;

import java.util.Arrays;
import java.util.Scanner;

public class UCIPlayer {
    final Scanner scanner;
    final IChessBot chessBot;

    Board board;

    public UCIPlayer(IChessBot chessBot) {
        scanner = new Scanner(System.in);
        this.chessBot = chessBot;
        board = new Board();
        board.LoadStartPosition();
        WaitForInput();
    }

    void WaitForInput() {
        String line = scanner.nextLine();
        String[] args = line.split(" ");
        switch (args[0]) {
            case "uci": {
                System.out.println("uciok");
                break;
            }
            case "position": {
                if(args[1].equals("fen")) {
                    board.LoadPosition(String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
                }
                break;
            }
            case "go": {
                GoMessage(args);
                break;
            }
        }
        if(!args[0].equals("quit")) {
            WaitForInput();
        }
    }

    void GoMessage(String[] args) {
        int index = 1;
        api.Board apiBoard = new api.Board(board);
        int timeRemaining = Settings.GameDurationMilliseconds;
        int opponentTimeRemaining = Settings.GameDurationMilliseconds;
        while(index < args.length) {
            switch (args[index]) {
                case "btime":
                case "wtime": {
                    if(board.IsWhiteToMove && args[index].equals("wtime")) {
                        timeRemaining = Integer.parseInt(args[++index]);
                    } else {
                        opponentTimeRemaining = Integer.parseInt(args[++index]);
                    }
                    break;
                }
            }
            index ++;
        }
        Timer timer = new Timer(timeRemaining, opponentTimeRemaining, Settings.GameDurationMilliseconds);
        api.Move apiMove = chessBot.Think(apiBoard, timer);
        System.out.println("bestmove " + MoveHelper.GetMoveNameUCI(new Move(apiMove.RawValue())));
    }

    public static UCIPlayer CreatePlayer(String playerName) throws Exception {
        return switch (playerName) {
            case "MyBot" -> new UCIPlayer(new MyBot());
            case "EvilBot" -> new UCIPlayer(new EvilBot());
            default -> {
                throw new Exception("Invalid name of bot!");
            }
        };
    }
}
