package evilbot;

import api.*;

import java.util.Random;

public class EvilBot implements IChessBot {
    // Piece values: null, pawn, knight, bishop, rook, queen, king
    int[] pieceValues = { 0, 100, 300, 300, 500, 900, 10000 };

    @Override
    public Move Think(Board board, Timer timer) {
        Move[] allMoves = board.GetLegalMoves();

        // Pick a random move to play if nothing better is found
        Random rng = new Random();
        Move moveToPlay = allMoves[rng.nextInt(allMoves.length)];
        int highestValueCapture = 0;

        for (Move move : allMoves)
        {
            // Always play checkmate in one
            if (MoveIsCheckmate(board, move))
            {
                moveToPlay = move;
                break;
            }

            // Find highest value capture
            Piece capturedPiece = board.GetPiece(move.TargetSquare());
            int capturedPieceValue = pieceValues[capturedPiece.PieceType.index()];

            if (capturedPieceValue > highestValueCapture)
            {
                moveToPlay = move;
                highestValueCapture = capturedPieceValue;
            }
        }

        return moveToPlay;
    }

    // Test if this move gives checkmate
    boolean MoveIsCheckmate(Board board, Move move)
    {
        board.MakeMove(move);
        boolean isMate = board.IsInCheckmate();
        board.UndoMove(move);
        return isMate;
    }
}
