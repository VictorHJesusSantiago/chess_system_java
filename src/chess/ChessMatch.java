package chess;

import boardgame.Board;
import boardgame.Piece;
import boardgame.Position;
import chess.pieces.Bishop;
import chess.pieces.King;
import chess.pieces.Knight;
import chess.pieces.Pawn;
import chess.pieces.Queen;
import chess.pieces.Rook;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ChessMatch {
    private int turn;
    private Color currentPlayer;
    private Board board;
    private boolean check;
    private boolean checkMate;
    private ChessPiece enPassantVulnerable;
    private ChessPiece promoted;
    

    private List<Piece> piecesOnTheBoard = new ArrayList<>();
    private List<Piece> capturedPieces = new ArrayList<>();
    
    public ChessMatch() {
        board = new Board(8, 8);
        turn = 1;
        currentPlayer = Color.WHITE;
        initialSetup();
    }
    
    public int getTurn(){
        return turn;
    }

    public Color getCurrentPlayer(){
        return currentPlayer;
    }
    
    public boolean getCheck(){
        return check;
    }
    
    public boolean getCheckMate(){
        return checkMate;
    }
    
    
    public ChessPiece getEnPassantVulnerable(){
        return enPassantVulnerable;
    }
    
    public ChessPiece getPromoted(){
        return promoted;
    }
    
    public ChessPiece[][] getPieces() {
        ChessPiece[][] mat = new ChessPiece[board.getRows()][board.getColumns()];
        for (int i = 0; i < board.getRows(); i++) {
            for (int j = 0; j < board.getColumns(); j++) {
                mat[i][j] = (ChessPiece) board.piece(i, j);

            }
        }
        return mat;

    }

    
    public boolean[][] possibleMoves(ChessPosition sourcePosition){
        Position position = sourcePosition.toPosition();
        validateSourcePosition(position);
        return board.piece(position).possibleMoves();
    }
    
    public ChessPiece performChessMove(ChessPosition sourcePosition, ChessPosition targetPosition){
        if (checkMate) {
            throw new ChessException("A partida já terminou.");
        }
        Position source = sourcePosition.toPosition();
        Position target = targetPosition.toPosition();
        validateSourcePosition(source);
        validateTargetPosition(source, target);
        Piece capturedPiece = makeMove(source, target);
        
        if(testCheck(currentPlayer)){
            undoMove(source, target, capturedPiece);
            throw new ChessException("Você não pode se colocar em xeque.");
        }
        
        ChessPiece movedPiece = (ChessPiece)board.piece(target);

        if (movedPiece instanceof Pawn
                && Math.abs(target.getRow() - source.getRow()) == 2) {
            enPassantVulnerable = movedPiece;
        } else {
            enPassantVulnerable = null;
        }
        
        promoted = null;
        if((movedPiece instanceof Pawn)){
            if(movedPiece.getColor() == Color.WHITE && target.getRow() == 0 || (movedPiece.getColor() == Color.BLACK && target.getRow() == 7)){
                promoted = (ChessPiece)board.piece(target);
                promoted = promotePawn("Q");
            }
        }
        
        check = (testCheck(opponent(currentPlayer))) ? true : false;
        
        if(testCheckMate(opponent(currentPlayer))){
            checkMate = true;
        }
        else{
            nextTurn();
        }
        
        return (ChessPiece) capturedPiece;
    }
    
    public ChessPiece replacePromotedPiece(String type){
        if(promoted == null){
            throw new IllegalStateException ("Não há peça para ser promovida.");
        }
        boolean wasCheckMate = checkMate;
        Color movingPlayer = promoted.getColor();
        ChessPiece replacement = promotePawn(type);
        promoted = replacement;

        currentPlayer = movingPlayer;
        checkMate = false;
        check = testCheck(opponent(movingPlayer));
        if (testCheckMate(opponent(movingPlayer))) {
            if (!wasCheckMate) {
                turn--;
            }
            checkMate = true;
        } else {
            if (wasCheckMate) {
                turn++;
            }
            currentPlayer = opponent(movingPlayer);
        }
        return replacement;
    }

    private ChessPiece promotePawn(String type) {
        if (!"B".equals(type) && !"H".equals(type) && !"R".equals(type) && !"Q".equals(type)) {
            throw new ChessException("Tipo de promoção inválido.");
        }
        Position pos = promoted.getChessPosition().toPosition();
        Piece pawn = board.removePiece(pos);
        piecesOnTheBoard.remove(pawn);
        ChessPiece newPiece = newPiece(type, promoted.getColor());
        board.placePiece(newPiece, pos);
        piecesOnTheBoard.add(newPiece);
        return newPiece;
    }
    
    private ChessPiece newPiece(String type, Color color){
        if(type.equals("B")) return new Bishop(board, color);
        if(type.equals("H")) return new Knight(board, color);
        if(type.equals("Q")) return new Queen(board, color);
        return new Rook(board, color);
        
    }
    
    private Piece makeMove(Position source, Position target){
        ChessPiece p = (ChessPiece)board.removePiece(source);
        p.increaseMoveCount();
        Piece capturedPiece = board.removePiece(target);
        board.placePiece(p, target);
       
       if(capturedPiece != null){
           piecesOnTheBoard.remove(capturedPiece);
           capturedPieces.add(capturedPiece);
       }
       
       if(p instanceof King && target.getColumn() == source.getColumn() + 2){
           Position sourceT = new Position(source.getRow(), source.getColumn() + 3);
           Position targetT = new Position(source.getRow(), source.getColumn() + 1);
           ChessPiece rook = (ChessPiece)board.removePiece(sourceT);
           board.placePiece(rook, targetT);
           rook.increaseMoveCount();
       }
       
       if(p instanceof King && target.getColumn() == source.getColumn() - 2){
           Position sourceT = new Position(source.getRow(), source.getColumn() - 4);
           Position targetT = new Position(source.getRow(), source.getColumn() - 1);
           ChessPiece rook = (ChessPiece)board.removePiece(sourceT);
           board.placePiece(rook, targetT);
           rook.increaseMoveCount();
       }
       
       if(p instanceof Pawn){
           if(source.getColumn() != target.getColumn() && capturedPiece == null){
               Position pawnPosition;
               if(p.getColor() == Color.WHITE){
                   pawnPosition = new Position(target.getRow() + 1, target.getColumn());
               }
               else{
                   pawnPosition = new Position(target.getRow() - 1, target.getColumn());
               }
               capturedPiece = board.removePiece(pawnPosition);
               capturedPieces.add(capturedPiece);
               piecesOnTheBoard.remove(capturedPiece);
           }
       }
       
        return capturedPiece;
    }
    
    private void undoMove(Position source, Position target, Piece capturedPiece){
        ChessPiece p = (ChessPiece)board.removePiece(target);
        p.decreaseMoveCount();
        board.placePiece(p, source);
        
        if(capturedPiece != null){
            board.placePiece(capturedPiece, target);
            capturedPieces.remove(capturedPiece);
            piecesOnTheBoard.add(capturedPiece);
        }
        
       if(p instanceof King && target.getColumn() == source.getColumn() + 2){
           Position sourceT = new Position(source.getRow(), source.getColumn() + 3);
           Position targetT = new Position(source.getRow(), source.getColumn() + 1);
           ChessPiece rook = (ChessPiece)board.removePiece(targetT);
           board.placePiece(rook, sourceT);
           rook.decreaseMoveCount();
       }
       
       if(p instanceof King && target.getColumn() == source.getColumn() - 2){
           Position sourceT = new Position(source.getRow(), source.getColumn() - 4);
           Position targetT = new Position(source.getRow(), source.getColumn() - 1);
           ChessPiece rook = (ChessPiece)board.removePiece(targetT);
           board.placePiece(rook, sourceT);
           rook.decreaseMoveCount();
       }
       
       if(p instanceof Pawn){
           boolean enPassantCapture = capturedPiece == enPassantVulnerable
                   && ((p.getColor() == Color.WHITE && source.getRow() == 3 && target.getRow() == 2)
                   || (p.getColor() == Color.BLACK && source.getRow() == 4 && target.getRow() == 5));
           if(source.getColumn() != target.getColumn() && enPassantCapture){
               ChessPiece pawn = (ChessPiece)board.removePiece(target);
               Position pawnPosition;
               if(p.getColor() == Color.WHITE){
                   pawnPosition = new Position(3, target.getColumn());
               }
               else{
                   pawnPosition = new Position(4, target.getColumn());
               }
               board.placePiece(pawn, pawnPosition);
           }
       }
    }
    
    
    private void validateSourcePosition(Position position){
        if(!board.thereIsaPiece(position)){
            throw new ChessException("Não há peça na posicão procurada.");
        }
        if(currentPlayer!= ((ChessPiece)board.piece(position)).getColor()){
            throw new ChessException("A peça escolhida não é sua.");
        }
        if(!board.piece(position).isThereAnyPossibleMove()){
            throw new ChessException("Não existem movimentos possíveis para a peça escolhida.");
        }
    }
    
    private void validateTargetPosition(Position source, Position target){
        if(!board.piece(source).possibleMove(target)){
            throw new ChessException("A peça escolhida não pode ser movida para a posição de destino.");
        }
        if (board.piece(target) instanceof King) {
            throw new ChessException("O rei não pode ser capturado; a partida termina em xeque-mate.");
        }
    }
    
    private void nextTurn(){
        turn ++;
        currentPlayer = (currentPlayer == Color.WHITE) ? Color.BLACK : Color.WHITE;
    }
    
    private Color opponent(Color color){
        return (color == Color.WHITE) ? Color.BLACK : Color.WHITE;
    }
    
    private ChessPiece King(Color color){
        List<Piece> list = piecesOnTheBoard.stream().filter(x -> ((ChessPiece)x).getColor() == color).collect(Collectors.toList());
        for(Piece p : list){
            if(p instanceof King){
                return (ChessPiece)p;
            }
        }
        throw new IllegalStateException("Não há " + color + " King no tabuleiro.");
    }
    
    private boolean testCheck(Color color){
        Position kingPosition = King(color).getChessPosition().toPosition();
        List<Piece> opponentPieces = piecesOnTheBoard.stream().filter(x -> ((ChessPiece)x).getColor() == opponent(color)).collect(Collectors.toList());
        for(Piece p : opponentPieces){
            boolean[][] mat = p instanceof King king ? king.possibleAttacks() : p.possibleMoves();
            if(mat[kingPosition.getRow()][kingPosition.getColumn()]){
                return true;
            }
        }
        return false;
    }

    /** Temporarily places a king on a transit square to check whether that square is attacked. */
    public boolean isKingSquareSafe(ChessPiece king, Position square) {
        Position original = king.getChessPosition().toPosition();
        ChessPiece removed = (ChessPiece) board.removePiece(original);
        try {
            board.placePiece(removed, square);
            return !testCheck(king.getColor());
        } finally {
            if (board.piece(square) == removed) {
                board.removePiece(square);
            }
            board.placePiece(removed, original);
        }
    }
    
    private boolean testCheckMate(Color color){
        if(!testCheck(color)){
            return false;
        }
        List<Piece> list = piecesOnTheBoard.stream().filter(x -> ((ChessPiece)x).getColor() == color).collect(Collectors.toList());
        for(Piece p : list){
            boolean [][] mat = p.possibleMoves();
            for(int i=0; i<board.getRows(); i++){
                for(int j=0; j<board.getColumns(); j++){
                    if(mat[i][j]){
                        Position source = ((ChessPiece)p).getChessPosition().toPosition();
                        Position target = new Position(i, j);
                        if (board.piece(target) instanceof King) {
                            continue;
                        }
                        Piece capturedPiece = makeMove(source, target);
                        boolean testCheck = testCheck(color);
                        undoMove(source, target, capturedPiece);
                        if(!testCheck){
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }
    
    private void placeNewPiece(char column, int row, ChessPiece piece) {
        board.placePiece(piece, new ChessPosition(column, row).toPosition());
        piecesOnTheBoard.add(piece);
    }

    private void initialSetup() {
       
        placeNewPiece('a', 1, new Rook(board, Color.WHITE));
        placeNewPiece('b', 1, new Knight(board, Color.WHITE));
        placeNewPiece('c', 1, new Bishop(board, Color.WHITE));
        placeNewPiece('d', 1, new Queen(board, Color.WHITE));
        placeNewPiece('e', 1, new King(board, Color.WHITE, this));
        placeNewPiece('f', 1, new Bishop(board, Color.WHITE));
        placeNewPiece('g', 1, new Knight(board, Color.WHITE));
        placeNewPiece('h', 1, new Rook(board, Color.WHITE));
        placeNewPiece('a', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('b', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('c', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('d', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('e', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('f', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('g', 2, new Pawn(board, Color.WHITE, this));
        placeNewPiece('h', 2, new Pawn(board, Color.WHITE, this));

        placeNewPiece('a', 8, new Rook(board, Color.BLACK));
        placeNewPiece('b', 8, new Knight(board, Color.BLACK));
        placeNewPiece('c', 8, new Bishop(board, Color.BLACK));
        placeNewPiece('d', 8, new Queen(board, Color.BLACK));
        placeNewPiece('e', 8, new King(board, Color.BLACK, this));
        placeNewPiece('f', 8, new Bishop(board, Color.BLACK));
        placeNewPiece('g', 8, new Knight(board, Color.BLACK));
        placeNewPiece('h', 8, new Rook(board, Color.BLACK));
        placeNewPiece('a', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('b', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('c', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('d', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('e', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('f', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('g', 7, new Pawn(board, Color.BLACK, this));
        placeNewPiece('h', 7, new Pawn(board, Color.BLACK, this));
    }
}
