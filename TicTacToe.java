//Owner: Ewan Hurley
//Created Dec 23, 2026
//Updated Dec 27, 2026

class TicTacToe {
    private char[] board = new char[9]; //initialize board
    private int turn = -1; //game has not started

    //constructor
    public TicTacToe() {
        for (int i = 0; i < 9; i++) {
            board[i] = ' '; //sets all spaces blank
        }
    }

    //adds a piece to the board
    //char p - the piece
    //int i - the index for the piece
    //return Boolean - true on success
    public Boolean addPiece(char p, int i) {
        if (i < 0 || i > 8 || board[i] != ' ') return false; //return false if space is valid

        board[i] = p; //add piece to board
        turn++; //update turn
        return true;
    }

    //checks if a player has won
    //return char - the winning player (space by default)
    public char checkWin() {
        char temp;

        if (turn < 5) return ' '; //no winner before turn 5

        for (int i = 0; i < 3; i++) { //checks for horizontal win
            temp = board[i * 3];
            if (temp != ' ' && temp == board[(i * 3) + 1] && temp == board[(i * 3) + 2]) return temp;
        }

        for (int i = 0; i < 3; i++) { //checks for vertical win
            temp = board[i];
            if (temp != ' ' && temp == board[3 + i] && temp == board[6 + i]) return temp;
        }

        temp = board[4]; //checks for diagonal win
        if (temp != ' ' && ((temp == board[0] && temp == board[8]) || (temp == board[2] && temp == board[6]))) return temp;

        return ' ';
    }

    //gets the turn
    //return int - turn
    public int getTurn() {
        return turn;
    }

    //sets the turn
    //int t - the new turn
    public void setTurn(int t) {
        turn = t;
    }

    //checks if the board is full
    //return Boolean - results
    public Boolean checkFull() {
        for (char b : board) { //returns false if there is a blank space
            if (b == ' ') return false;
        }

        return true;
    }

    //gets the board in string format
    //return String - the board as a String
    public String toString() {
        return " " + board[0] + " | " + board[1] + " | " + board[2] + "\n-----------\n "
        + board[3] + " | " + board[4] + " | " + board[5] + "\n-----------\n "
        + board[6] + " | " + board[7] + " | " + board[8];
    }
}