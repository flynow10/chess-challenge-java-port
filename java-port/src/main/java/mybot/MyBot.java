package mybot;

import api.Board;
import api.IChessBot;
import api.Move;
import api.Timer;

public class MyBot implements IChessBot {
    @Override
    public Move Think(Board board, Timer timer) {
        Move[] moves = board.GetLegalMoves();
        return moves[0];
    }
}
