package framework.application.players;

import framework.application.helpers.ConsoleHelper;
import framework.chess.board.Board;
import framework.chess.board.Move;
import framework.chess.helpers.MoveHelper;
import framework.chess.movegen.MoveGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Consumer;

public class HumanPlayer {
    public final List<Consumer<Move>> MoveChosen = new ArrayList<>();

    final Board board;
    final Scanner scanner;

    public HumanPlayer() {
        board = new Board();
        board.LoadStartPosition();
        scanner = new Scanner(System.in);
    }

    public void SetPosition(String fen)
    {
        board.LoadPosition(fen);
    }

    public void NotifyTurnToMove() {
        ConsoleHelper.Log();
        ConsoleHelper.Log("Enter your move (ex: \"e2e4\", \"f7f8q\"): ", false);
        String moveString = scanner.nextLine();
        Move move = Move.NullMove();
        try {
            move = MoveHelper.GetMoveFromUCIName(moveString, board);
        } catch (Exception e) {
            // ignored
        }
        while(!TryMakeMove(move)) {
            ConsoleHelper.DeleteLine(2);
            ConsoleHelper.Log("\nInvalid Move!\nEnter your move (ex: \"e2e4\", \"f7f8q\"): ", false);
            moveString = scanner.nextLine();
            try {
                move = MoveHelper.GetMoveFromUCIName(moveString, board);
            } catch (Exception e) {
                // ignored
            }
        }
    }

    boolean TryMakeMove(Move move)
    {
        boolean isLegal = false;

        MoveGenerator generator = new MoveGenerator();
        var legalMoves = generator.GenerateMoves(board);
        for (var legalMove : legalMoves)
        {
            if (legalMove.StartSquareIndex() == move.StartSquareIndex() && legalMove.TargetSquareIndex() == move.TargetSquareIndex() && legalMove.PromotionPieceType() == move.PromotionPieceType())
            {
                isLegal = true;
                move = legalMove;
                break;
            }
        }

        if (isLegal)
        {
            for (Consumer<Move> moveConsumer : MoveChosen) {
                moveConsumer.accept(move);
            }
        }
        return isLegal;
    }
}
