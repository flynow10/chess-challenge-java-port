package framework.chess.helpers;

import api.Board;
import api.PieceType;
import api.Square;
import framework.chess.board.Coord;
import framework.chess.board.Move;
import framework.chess.board.PieceHelper;
import framework.chess.movegen.MoveGenerator;

public class MoveHelper {
    public static StringMove CreateMoveFromName(String moveNameUCI, Board board) {
        int indexStart = BoardHelper.SquareIndexFromName(moveNameUCI.charAt(0) + "" + moveNameUCI.charAt(1));
        int indexTarget = BoardHelper.SquareIndexFromName(moveNameUCI.charAt(2) + "" + moveNameUCI.charAt(3));
        char promoteChar = moveNameUCI.length() > 3 ? moveNameUCI.charAt(moveNameUCI.length() - 1) : ' ';

        PieceType promotePieceType = switch (promoteChar) {
            case 'q' -> PieceType.Queen;
            case 'r' -> PieceType.Rook;
            case 'n' -> PieceType.Knight;
            case 'b' -> PieceType.Bishop;
            default -> PieceType.None;
        };

        Square startSquare = new Square(indexStart);
        Square targetSquare = new Square(indexTarget);


        PieceType movedPieceType = board.GetPiece(startSquare).PieceType;
        PieceType capturedPieceType = board.GetPiece(targetSquare).PieceType;

        // Figure out move flag
        int flag = Move.NoFlag;

        if (movedPieceType == PieceType.Pawn) {
            if (targetSquare.Rank() == 7 || targetSquare.Rank() == 0) {
                flag = switch (promotePieceType) {
                    case Queen -> Move.PromoteToQueenFlag;
                    case Rook -> Move.PromoteToRookFlag;
                    case Knight -> Move.PromoteToKnightFlag;
                    case Bishop -> Move.PromoteToBishopFlag;
                    default -> 0;
                };
            } else {
                if (Math.abs(targetSquare.Rank() - startSquare.Rank()) == 2) {
                    flag = Move.PawnTwoUpFlag;
                }
                // En-passant
                else if (startSquare.File() != targetSquare.File() && board.GetPiece(targetSquare).IsNull()) {
                    flag = Move.EnPassantCaptureFlag;
                }
            }
        } else if (movedPieceType == PieceType.King) {
            if (Math.abs(startSquare.File() - targetSquare.File()) > 1) {
                flag = Move.CastleFlag;
            }
        }

        Move coreMove = new Move(startSquare.Index, targetSquare.Index, flag);
        return new StringMove(coreMove, movedPieceType, capturedPieceType);
    }

    // Converts a moveName into internal move representation
    // Name is expected in UCI format: "e2e4"
    // Promotions can be written with or without equals sign, for example: "e7e8=q" or "e7e8q"
    public static Move GetMoveFromUCIName(String moveName, framework.chess.board.Board board)
    {

        int startSquare = BoardHelper.SquareIndexFromName(moveName.substring(0, 2));
        int targetSquare = BoardHelper.SquareIndexFromName(moveName.substring(2, 4));

        int movedPieceType = PieceHelper.PieceType(board.Square[startSquare]);
        Coord startCoord = new Coord(startSquare);
        Coord targetCoord = new Coord(targetSquare);

        // Figure out move flag
        int flag = Move.NoFlag;

        if (movedPieceType == PieceHelper.Pawn)
        {
            // Promotion
            if (moveName.length() > 4)
            {
                flag = switch(moveName.charAt(moveName.length() - 1))
                {
                    case 'q' -> Move.PromoteToQueenFlag;
                            case 'r' -> Move.PromoteToRookFlag;
                            case 'n' -> Move.PromoteToKnightFlag;
                            case 'b' -> Move.PromoteToBishopFlag;
                            default -> Move.NoFlag;
                };
            }
            // Double pawn push
            else if (Math.abs(targetCoord.rankIndex - startCoord.rankIndex) == 2)
            {
                flag = Move.PawnTwoUpFlag;
            }
            // En-passant
            else if (startCoord.fileIndex != targetCoord.fileIndex && board.Square[targetSquare] == PieceHelper.None)
            {
                flag = Move.EnPassantCaptureFlag;
            }
        }
        else if (movedPieceType == PieceHelper.King)
        {
            if (Math.abs(startCoord.fileIndex - targetCoord.fileIndex) > 1)
            {
                flag = Move.CastleFlag;
            }
        }

        return new Move(startSquare, targetSquare, flag);
    }

    // Get name of move in UCI format
    // Examples: "e2e4", "e7e8q"
    public static String GetMoveNameUCI(Move move)
    {
        if (move.IsNull())
        {
            return "Null";
        }
        String startSquareName = BoardHelper.SquareNameFromIndex(move.StartSquareIndex());
        String endSquareName = BoardHelper.SquareNameFromIndex(move.TargetSquareIndex());
        String moveName = startSquareName + endSquareName;
        if (move.IsPromotion())
        {
            switch (move.MoveFlag())
            {
                case Move.PromoteToRookFlag:
                    moveName += "r";
                    break;
                case Move.PromoteToKnightFlag:
                    moveName += "n";
                    break;
                case Move.PromoteToBishopFlag:
                    moveName += "b";
                    break;
                case Move.PromoteToQueenFlag:
                    moveName += "q";
                    break;
            }
        }
        return moveName;
    }

    // Get name of move in Standard Algebraic Notation (SAN)
    // Examples: "e4", "Bxf7+", "O-O", "Rh8#", "Nfd2"
    // Note, the move must not yet have been made on the board
    public static String GetMoveNameSAN(Move move, framework.chess.board.Board board)
    {
        if (move.IsNull())
        {
            return "Null";
        }
        int movePieceType = PieceHelper.PieceType(board.Square[move.StartSquareIndex()]);
        int capturedPieceType = PieceHelper.PieceType(board.Square[move.TargetSquareIndex()]);

        if (move.MoveFlag() == Move.CastleFlag)
        {
            int delta = move.TargetSquareIndex() - move.StartSquareIndex();
            if (delta == 2)
            {
                return "O-O";
            }
            else if (delta == -2)
            {
                return "O-O-O";
            }
        }

        MoveGenerator moveGen = new MoveGenerator();
        String moveNotation = GetSymbolFromPieceType(movePieceType);

        // check if any ambiguity exists in notation (e.g if e2 can be reached via Nfe2 and Nbe2)
        if (movePieceType != PieceHelper.Pawn && movePieceType != PieceHelper.King)
        {
            var allMoves = moveGen.GenerateMoves(board);

            for (Move altMove : allMoves)
            {

                if (altMove.StartSquareIndex() != move.StartSquareIndex() && altMove.TargetSquareIndex() == move.TargetSquareIndex())
                { // if moving to same square from different square
                    if (PieceHelper.PieceType(board.Square[altMove.StartSquareIndex()]) == movePieceType)
                    { // same piece type
                        int fromFileIndex = BoardHelper.FileIndex(move.StartSquareIndex());
                        int alternateFromFileIndex = BoardHelper.FileIndex(altMove.StartSquareIndex());
                        int fromRankIndex = BoardHelper.RankIndex(move.StartSquareIndex());
                        int alternateFromRankIndex = BoardHelper.RankIndex(altMove.StartSquareIndex());

                        if (fromFileIndex != alternateFromFileIndex)
                        { // pieces on different files, thus ambiguity can be resolved by specifying file
                            moveNotation += BoardHelper.fileNames.charAt(fromFileIndex);
                            break; // ambiguity resolved
                        }
                        else if (fromRankIndex != alternateFromRankIndex)
                        {
                            moveNotation += BoardHelper.rankNames.charAt(fromRankIndex);
                            break; // ambiguity resolved
                        }
                    }
                }

            }
        }

        if (capturedPieceType != 0)
        { // add 'x' to indicate capture
            if (movePieceType == PieceHelper.Pawn)
            {
                moveNotation += BoardHelper.fileNames.charAt(BoardHelper.FileIndex(move.StartSquareIndex()));
            }
            moveNotation += "x";
        }
        else
        { // check if capturing ep
            if (move.MoveFlag() == Move.EnPassantCaptureFlag)
            {
                moveNotation += BoardHelper.fileNames.charAt(BoardHelper.FileIndex(move.StartSquareIndex())) + "x";
            }
        }

        moveNotation += BoardHelper.fileNames.charAt(BoardHelper.FileIndex(move.TargetSquareIndex()));
        moveNotation += BoardHelper.rankNames.charAt(BoardHelper.RankIndex(move.TargetSquareIndex()));

        // add promotion piece
        if (move.IsPromotion())
        {
            int promotionPieceType = move.PromotionPieceType();
            moveNotation += "=" + GetSymbolFromPieceType(promotionPieceType);
        }

        board.MakeMove(move, true);
        var legalResponses = moveGen.GenerateMoves(board);
        // add check/mate symbol if applicable
        if (moveGen.InCheck())
        {
            if (legalResponses.length == 0)
            {
                moveNotation += "#";
            }
            else
            {
                moveNotation += "+";
            }
        }
        board.UndoMove(move, true);

        return moveNotation;
    }

    static String GetSymbolFromPieceType(int pieceType)
    {
        switch (pieceType)
        {
            case PieceHelper.Rook:
                return "R";
            case PieceHelper.Knight:
                return "N";
            case PieceHelper.Bishop:
                return "B";
            case PieceHelper.Queen:
                return "Q";
            case PieceHelper.King:
                return "K";
            default:
                return "";
        }
    }

    public static Move GetMoveFromSAN(framework.chess.board.Board board, String algebraicMove)
    {
        MoveGenerator moveGenerator = new MoveGenerator();

        // Remove unrequired info from move string
        algebraicMove = algebraicMove.replace("+", "").replace("#", "").replace("x", "").replace("-", "");
        var allMoves = moveGenerator.GenerateMoves(board);

        Move move = new Move();

        for (Move moveToTest : allMoves)
        {
            move = moveToTest;

            int moveFromIndex = move.StartSquareIndex();
            int moveToIndex = move.TargetSquareIndex();
            int movePieceType = PieceHelper.PieceType(board.Square[moveFromIndex]);
            Coord fromCoord = BoardHelper.CoordFromIndex(moveFromIndex);
            Coord toCoord = BoardHelper.CoordFromIndex(moveToIndex);
            if (algebraicMove == "OO")
            { // castle kingside
                if (movePieceType == PieceHelper.King && moveToIndex - moveFromIndex == 2)
                {
                    return move;
                }
            }
            else if (algebraicMove == "OOO")
            { // castle queenside
                if (movePieceType == PieceHelper.King && moveToIndex - moveFromIndex == -2)
                {
                    return move;
                }
            }
            // Is pawn move if starts with any file indicator (e.g. 'e'4. Note that uppercase B is used for bishops)
            else if (BoardHelper.fileNames.indexOf(algebraicMove.charAt(0)) != -1)
            {
                if (movePieceType != PieceHelper.Pawn)
                {
                    continue;
                }
                if (BoardHelper.fileNames.indexOf(algebraicMove.charAt(0)) == fromCoord.fileIndex)
                { // correct starting file
                    if (algebraicMove.contains("="))
                    { // is promotion
                        if (toCoord.rankIndex == 0 || toCoord.rankIndex == 7)
                        {

                            if (algebraicMove.length() == 5) // pawn is capturing to promote
                            {
                                char targetFile = algebraicMove.charAt(1);
                                if (BoardHelper.fileNames.indexOf(targetFile) != toCoord.fileIndex)
                                {
                                    // Skip if not moving to correct file
                                    continue;
                                }
                            }
                            char promotionChar = algebraicMove.charAt(algebraicMove.length() - 1);

                            if (move.PromotionPieceType() != GetPieceTypeFromSymbol(promotionChar))
                            {
                                continue; // skip this move, incorrect promotion type
                            }

                            return move;
                        }
                    }
                    else
                    {

                        char targetFile = algebraicMove.charAt(algebraicMove.length() - 2);
                        char targetRank = algebraicMove.charAt(algebraicMove.length() - 1);

                        if (BoardHelper.fileNames.indexOf(targetFile) == toCoord.fileIndex)
                        { // correct ending file
                            if (Character.toString(targetRank).equals(Integer.toString(toCoord.rankIndex + 1)))
                            { // correct ending rank
                                break;
                            }
                        }
                    }
                }
            }
            else
            { // regular piece move

                char movePieceChar = algebraicMove.charAt(0);
                if (GetPieceTypeFromSymbol(movePieceChar) != movePieceType)
                {
                    continue; // skip this move, incorrect move piece type
                }

                char targetFile = algebraicMove.charAt(algebraicMove.length() - 2);
                char targetRank = algebraicMove.charAt(algebraicMove.length() - 1);
                if (BoardHelper.fileNames.indexOf(targetFile) == toCoord.fileIndex)
                { // correct ending file
                    if (Character.toString(targetRank).equals(Integer.toString(toCoord.rankIndex + 1)))
                    { // correct ending rank

                        if (algebraicMove.length() == 4)
                        { // addition char present for disambiguation (e.g. Nbd7 or R7e2)
                            char disambiguationChar = algebraicMove.charAt(1);

                            if (BoardHelper.fileNames.indexOf(disambiguationChar) != -1)
                            { // is file disambiguation
                                if (BoardHelper.fileNames.indexOf(disambiguationChar) != fromCoord.fileIndex)
                                { // incorrect starting file
                                    continue;
                                }
                            }
                            else
                            { // is rank disambiguation
                                if (!Character.toString(disambiguationChar)
                                        .equals(Integer.toString(fromCoord.rankIndex + 1)))
                                { // incorrect starting rank
                                    continue;
                                }

                            }
                        }
                        break;
                    }
                }
            }
        }
        return move;
    }

    static int GetPieceTypeFromSymbol(char symbol)
    {
        return switch (symbol) {
            case 'R' -> PieceHelper.Rook;
            case 'N' -> PieceHelper.Knight;
            case 'B' -> PieceHelper.Bishop;
            case 'Q' -> PieceHelper.Queen;
            case 'K' -> PieceHelper.King;
            default -> PieceHelper.None;
        };
    }

    public static class StringMove {
        public final Move move;
        public final PieceType pieceType;
        public final PieceType captureType;

        public StringMove(Move move, PieceType pieceType, PieceType captureType) {
            this.move = move;
            this.pieceType = pieceType;
            this.captureType = captureType;
        }
    }
}