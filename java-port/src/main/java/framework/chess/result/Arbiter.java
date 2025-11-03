package framework.chess.result;

import framework.chess.board.Board;
import framework.chess.helpers.BoardHelper;
import framework.chess.movegen.MoveGenerator;

public class Arbiter
{
    public static boolean IsDrawResult(GameResult result)
    {
        return result == GameResult.DrawByArbiter || result == GameResult.FiftyMoveRule || result ==
        GameResult.Repetition || result == GameResult.Stalemate || result == GameResult.InsufficientMaterial;
    }

    public static boolean IsWinResult(GameResult result)
    {
        return IsWhiteWinsResult(result) || IsBlackWinsResult(result);
    }

    public static boolean IsWhiteWinsResult(GameResult result)
    {
        return result == GameResult.BlackIsMated || result == GameResult.BlackTimeout || result == GameResult.BlackIllegalMove;
    }

    public static boolean IsBlackWinsResult(GameResult result)
    {
        return result == GameResult.WhiteIsMated || result == GameResult.WhiteTimeout || result == GameResult.WhiteIllegalMove;
    }


    public static GameResult GetGameState(Board board)
    {
        MoveGenerator moveGenerator = new MoveGenerator();
        var moves = moveGenerator.GenerateMoves(board);

        // Look for mate/stalemate
        if (moves.length == 0)
        {
            if (moveGenerator.InCheck())
            {
                return (board.IsWhiteToMove) ? GameResult.WhiteIsMated : GameResult.BlackIsMated;
            }
            return GameResult.Stalemate;
        }

        // Fifty move rule
        if (board.currentGameState.fiftyMoveCounter >= 100)
        {
            return GameResult.FiftyMoveRule;
        }

        // Threefold repetition
        int repCount = Math.toIntExact(
                board.RepetitionPositionHistory.stream().filter(x -> x == board.currentGameState.zobristKey).count());
        if (repCount == 3)
        {
            return GameResult.Repetition;
        }

        // Look for insufficient material
        if (InsufficentMaterial(board))
        {
            return GameResult.InsufficientMaterial;
        }
        return GameResult.InProgress;
    }

    // Test for insufficient material (Note: not all cases are implemented)
    public static boolean InsufficentMaterial(Board board)
    {
        // Can't have insufficient material with pawns on the board
        if (board.pawns[Board.WhiteIndex].Count() > 0 || board.pawns[Board.BlackIndex].Count() > 0)
        {
            return false;
        }

        // Can't have insufficient material with queens/rooks on the board
        if (board.FriendlyOrthogonalSliders != 0 || board.EnemyOrthogonalSliders != 0)
        {
            return false;
        }

        // If no pawns, queens, or rooks on the board, then consider knight and bishop cases
        int numWhiteBishops = board.bishops[Board.WhiteIndex].Count();
        int numBlackBishops = board.bishops[Board.BlackIndex].Count();
        int numWhiteKnights = board.knights[Board.WhiteIndex].Count();
        int numBlackKnights = board.knights[Board.BlackIndex].Count();
        int numWhiteMinors = numWhiteBishops + numWhiteKnights;
        int numBlackMinors = numBlackBishops + numBlackKnights;
        int numMinors = numWhiteMinors + numBlackMinors;

        // Lone kings or King vs King + single minor: is insuffient
        if (numMinors <= 1)
        {
            return true;
        }

        // Bishop vs bishop: is insufficient when bishops are same colour complex
        if (numMinors == 2 && numWhiteBishops == 1 && numBlackBishops == 1)
        {
            boolean whiteBishopIsLightSquare = BoardHelper.LightSquare(board.bishops[Board.WhiteIndex].Get(0));
            boolean blackBishopIsLightSquare = BoardHelper.LightSquare(board.bishops[Board.BlackIndex].Get(0));
            return whiteBishopIsLightSquare == blackBishopIsLightSquare;
        }

        return false;


    }
}
