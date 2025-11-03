using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using ChessChallenge.API;

public class MyBot : IChessBot
{
    private Process botProcess;

    private bool displayOutput = true;

    public static string JAVA_PATH = "/Users/natewagner/Code/MiniProjects/chess-challenge-java/java-port/run.sh";

    public static List<Process> Processes = new();

    private StreamWriter Ins() => botProcess.StandardInput;

    private StreamReader Outs() => botProcess.StandardOutput;
    
    public MyBot()
    {
        var botExecutable = JAVA_PATH;
        displayOutput = false;

        botProcess = new();
        Processes.Add(botProcess);
        botProcess.StartInfo.RedirectStandardOutput = true;
        botProcess.StartInfo.RedirectStandardInput = true;
        botProcess.StartInfo.FileName = botExecutable;
        botProcess.StartInfo.Arguments = "uci EvilBot";
        botProcess.Start();

        Ins().WriteLine("uci");
        string? line;
        var isOk = false;

        while ((line = Outs().ReadLine()) != null)
        {
            if (line == "uciok")
            {
                isOk = true;
                break;
            }
        }

        if (!isOk)
        {
            throw new Exception("Failed to communicate with stockfish");
        }
        Ins().WriteLine("ucinewgame");
    }

    public Move Think(Board board, Timer timer)
    {
        Ins().WriteLine($"position fen {board.GetFenString()}");

        string me = "w",
            other = "b";
        if (!board.IsWhiteToMove)
        {
            (me, other) = (other, me);
        }
        Ins()
            .WriteLine(
                $"go {me}time {timer.MillisecondsRemaining} {other}time {timer.OpponentMillisecondsRemaining}"
            );
        /* Ins().WriteLine($"go movetime 100"); */

        string? line;
        Move? move = null;

        while ((line = Outs().ReadLine()) != null)
        {
            if (displayOutput)
            {
                Console.WriteLine(line.Substring(0, Math.Min(72, line.Length)));
            }
            if (line.StartsWith("bestmove"))
            {
                var moveStr = line.Split()[1];
                move = new Move(moveStr, board);

                break;
            }
        }

        if (move == null)
        {
            throw new Exception("Engine crashed");
        }

        return (Move)move;
    }
}