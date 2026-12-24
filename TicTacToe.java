class TicTacToe {
    char[] board = new char[9];
    int turn = -1;

    public TicTacToe() {
        for (int i = 0; i < 9; i++) {
            board[i] = ' ';
        }
    }

    public Boolean addPiece(char p, int i) {
        if (board[i] != ' ') return false;

        board[i] = p;
        turn++;
        return true;
    }

    public char checkWin() {
        char temp;

        for (int i = 0; i < 3; i++) {
            temp = board[i * 3];
            if (temp != ' ' && temp == board[(i * 3) + 1] && temp == board[(i * 3) + 2]) return temp;
        }

        for (int i = 0; i < 3; i++) {
            temp = board[i];
            if (temp != ' ' && temp == board[3 + i] && temp == board[6 + i]) return temp;
        }

        temp = board[4];
        if (temp != ' ' && ((temp == board[0] && temp == board[8]) || (temp == board[2] && temp == board[6]))) return temp;

        return ' ';
    }

    public Boolean checkFull() {
        for (char b : board) {
            if (b == ' ') return false;
        }

        return true;
    }

    public void reset() {
        for (int i = 0; i < 9; i++) {
            board[i] = ' ';
        }
        turn = -1;
    }

    public String toString() {
        return " " + board[0] + " | " + board[1] + " | " + board[2] + "\n-----------\n "
        + board[3] + " | " + board[4] + " | " + board[5] + "\n-----------\n "
        + board[6] + " | " + board[7] + " | " + board[8];
    }
}