package framework.chess.helpers;

import framework.chess.board.Board;
import framework.chess.board.Coord;
import framework.chess.board.Move;
import framework.chess.board.PieceHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collector;
import java.util.stream.Collectors;

public class FenUtility {
    public static final String StartPositionFEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    // Load position from fen String
    public static PositionInfo PositionFromFen(String fen) {

        return new PositionInfo(fen);
    }

    public static String CurrentFen(Board board) {
        return CurrentFen(board, true);
    }

    /// <summary>
    /// Get the fen String of the current position
    /// When alwaysIncludeEPSquare is true the en passant square will be included
    /// in the fen String even if no enemy pawn is in a position to capture it.
    /// </summary>
    public static String CurrentFen(Board board, boolean alwaysIncludeEPSquare) {
        String fen = "";
        for (int rank = 7; rank >= 0; rank--) {
            int numEmptyFiles = 0;
            for (int file = 0; file < 8; file++) {
                int i = rank * 8 + file;
                int piece = board.Square[i];
                if (piece != 0) {
                    if (numEmptyFiles != 0) {
                        fen += numEmptyFiles;
                        numEmptyFiles = 0;
                    }
                    boolean isBlack = PieceHelper.IsColor(piece, PieceHelper.Black);
                    int pieceType = PieceHelper.PieceType(piece);
                    char pieceChar = ' ';
                    switch (pieceType) {
                        case PieceHelper.Rook:
                            pieceChar = 'R';
                            break;
                        case PieceHelper.Knight:
                            pieceChar = 'N';
                            break;
                        case PieceHelper.Bishop:
                            pieceChar = 'B';
                            break;
                        case PieceHelper.Queen:
                            pieceChar = 'Q';
                            break;
                        case PieceHelper.King:
                            pieceChar = 'K';
                            break;
                        case PieceHelper.Pawn:
                            pieceChar = 'P';
                            break;
                    }
                    fen += (isBlack) ? ((Character) pieceChar).toString().toLowerCase() : pieceChar;
                } else {
                    numEmptyFiles++;
                }

            }
            if (numEmptyFiles != 0) {
                fen += numEmptyFiles;
            }
            if (rank != 0) {
                fen += '/';
            }
        }

        // Side to move
        fen += ' ';
        fen += (board.IsWhiteToMove) ? 'w' : 'b';

        // Castling
        boolean whiteKingside = (board.currentGameState.castlingRights & 1) == 1;
        boolean whiteQueenside = (board.currentGameState.castlingRights >> 1 & 1) == 1;
        boolean blackKingside = (board.currentGameState.castlingRights >> 2 & 1) == 1;
        boolean blackQueenside = (board.currentGameState.castlingRights >> 3 & 1) == 1;
        fen += ' ';
        fen += (whiteKingside) ? "K" : "";
        fen += (whiteQueenside) ? "Q" : "";
        fen += (blackKingside) ? "k" : "";
        fen += (blackQueenside) ? "q" : "";
        fen += ((board.currentGameState.castlingRights) == 0) ? "-" : "";

        // En-passant
        fen += ' ';
        int epFileIndex = board.currentGameState.enPassantFile - 1;
        int epRankIndex = (board.IsWhiteToMove) ? 5 : 2;

        boolean isEnPassant = epFileIndex != -1;
        boolean includeEP = alwaysIncludeEPSquare || EnPassantCanBeCaptured(epFileIndex, epRankIndex, board);
        if (isEnPassant && includeEP) {
            fen += BoardHelper.SquareNameFromCoordinate(epFileIndex, epRankIndex);
        } else {
            fen += '-';
        }

        // 50 move counter
        fen += ' ';
        fen += board.currentGameState.fiftyMoveCounter;

        // Full-move count (should be one at start, and increase after each move by black)
        fen += ' ';
        fen += (board.plyCount / 2) + 1;

        return fen;
    }

    static boolean EnPassantCanBeCaptured(int epFileIndex, int epRankIndex, Board board) {
        Coord captureFromA = new Coord(epFileIndex - 1, epRankIndex + (board.IsWhiteToMove ? -1 : 1));
        Coord captureFromB = new Coord(epFileIndex + 1, epRankIndex + (board.IsWhiteToMove ? -1 : 1));
        int epCaptureSquare = new Coord(epFileIndex, epRankIndex).SquareIndex();
        int friendlyPawn = PieceHelper.MakePiece(PieceHelper.Pawn, board.MoveColor());


        return CanCapture(board, captureFromA, epCaptureSquare, friendlyPawn) || CanCapture(board, captureFromB,
                epCaptureSquare, friendlyPawn);


    }

    static boolean CanCapture(Board board, Coord from, int epCaptureSquare, int friendlyPawn) {
        boolean isPawnOnSquare = board.Square[from.SquareIndex()] == friendlyPawn;
        if (from.IsValidSquare() && isPawnOnSquare) {
            Move move = new Move(from.SquareIndex(), epCaptureSquare, Move.EnPassantCaptureFlag);
            board.MakeMove(move);
            board.MakeNullMove();
            boolean wasLegalMove = !board.CalculateInCheckState();

            board.UnmakeNullMove();
            board.UndoMove(move);
            return wasLegalMove;
        }

        return false;
    }

    public static String FlipFen(String fen) {
        String flippedFen = "";
        String[] sections = fen.split(" ");

        List<Character> invertedFenChars = new ArrayList<>();
        String[] fenRanks = sections[0].split("/");

        for (int i = fenRanks.length - 1; i >= 0; i--) {
            String rank = fenRanks[i];
            for (char c : rank.toCharArray()) {
                flippedFen += InvertCase(c);
            }
            if (i != 0) {
                flippedFen += '/';
            }
        }

        flippedFen += " " + (sections[1].charAt(0) == 'w' ? 'b' : 'w');
        String castlingRights = sections[2];
        String flippedRights = "";
        for (char c : "kqKQ".toCharArray()) {
            if (castlingRights.indexOf(c) != -1) {
                flippedRights += InvertCase(c);
            }
        }
        flippedFen += " " + (flippedRights.length() == 0 ? "-" : flippedRights);

        String ep = sections[3];
        String flippedEp = ep.charAt(0) + "";
        if (ep.length() > 1) {
            flippedEp += ep.charAt(1) == '6' ? '3' : '6';
        }
        flippedFen += " " + flippedEp;
        flippedFen += " " + sections[4] + " " + sections[5];


        return flippedFen;

    }

    static char InvertCase(char c) {
        if (Character.isLowerCase(c)) {
            return Character.toUpperCase(c);
        }
        return Character.toLowerCase(c);
    }

    public static class PositionInfo {
        public final String fen;
        public final List<Integer> squares;

        // Castling rights
        public final boolean whiteCastleKingside;
        public final boolean whiteCastleQueenside;
        public final boolean blackCastleKingside;
        public final boolean blackCastleQueenside;
        // En passant file (1 is a-file, 8 is h-file, 0 means none)
        public final int epFile;
        public final boolean whiteToMove;
        // Number of half-moves since last capture or pawn advance
        // (starts at 0 and increments after each player's move)
        public final int fiftyMovePlyCount;
        // Total number of moves played in the game
        // (starts at 1 and increments after black's move)
        public final int moveCount;

        public PositionInfo(String fen) {
            this.fen = fen;
            int[] squarePieces = new int[64];

            String[] sections = fen.split(" ");

            int file = 0;
            int rank = 7;

            for (char symbol : sections[0].toCharArray()) {
                if (symbol == '/') {
                    file = 0;
                    rank--;
                } else {
                    if (Character.isDigit(symbol)) {
                        file += (int) Character.getNumericValue(symbol);
                    } else {
                        int pieceColour = (Character.isUpperCase(symbol)) ? PieceHelper.White : PieceHelper.Black;
                        int pieceType = switch (Character.toLowerCase(symbol)) {
                            case 'k' -> PieceHelper.King;
                            case 'p' -> PieceHelper.Pawn;
                            case 'n' -> PieceHelper.Knight;
                            case 'b' -> PieceHelper.Bishop;
                            case 'r' -> PieceHelper.Rook;
                            case 'q' -> PieceHelper.Queen;
                            default -> PieceHelper.None;
                        };

                        squarePieces[rank * 8 + file] = pieceType | pieceColour;
                        file++;
                    }
                }
            }

            squares = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                squares.add(squarePieces[i]);
            }


            whiteToMove = (sections[1].equals("w"));

            String castlingRights = sections[2];
            whiteCastleKingside = castlingRights.contains("K");
            whiteCastleQueenside = castlingRights.contains("Q");
            blackCastleKingside = castlingRights.contains("k");
            blackCastleQueenside = castlingRights.contains("q");

            if (sections.length > 3) {
                String enPassantFileName = String.valueOf(sections[3].charAt(0));
                if (BoardHelper.fileNames.contains(enPassantFileName)) {
                    epFile = BoardHelper.fileNames.indexOf(enPassantFileName) + 1;
                } else {
                    epFile = 0;
                }
            } else {
                epFile = 0;
            }

            // Half-move clock
            if (sections.length > 4) {
                fiftyMovePlyCount = Integer.parseInt(sections[4]);
            } else {
                fiftyMovePlyCount = 0;
            }
            // Full move number
            if (sections.length > 5) {
                moveCount = Integer.parseInt(sections[5]);
            } else {
                moveCount = 0;
            }
        }
    }
}
