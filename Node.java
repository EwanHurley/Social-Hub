import java.util.*;
import java.io.*;

class Node {
    private Boolean[] walls; //top bottom left right
    private char[] players;

    public Node(int size) {
        walls = new Boolean[4];

        for (int i = 0; i < 4; i++) {
            walls[i] = true;
        }

        players = new char[size];
        for (int i = 0; i < size; i++) {
            players[i] = 0;
        }
    }

    public Boolean addPlayer(char player) {
        for (int i = 0; i < players.length; i++) {
            if (players[i] == 0) {
                players[i] = player;
                return true;
            }
        }
        return false;
    }

    public Boolean removePlayer(char player) {
        for (int i = 0; i < players.length; i++) {
            if (players[i] == player) {
                players[i] = 0;
                return true;
            }
        }
        return false;
    }

    public Boolean isFull() {
        for (char p : players) {
            if (p == 0) return false;
        }
        return true;
    }

    public char[] getPlayers() {
        return players;
    }

    public void setWall(int i, Boolean val) {
        if (i > 4 || i < 0) {
            System.err.println("Error: invalid index");
            return;
        }

        walls[i] = val;
    }

    public void setWalls(String node) {
        if (node.length() < 4) {
            System.err.println("Error: invalid size");
            return;
        }

        for (int i = 0; i < 4; i++) {
            if (node.charAt(i) == '0') {
                walls[i] = false;
            } else if (node.charAt(i) == '1') {
                walls[i] = true;
            } else {
                System.err.println("Error: invalid string");
                return;
            }
        }
    }

    public Boolean getWall(int i) {
        if (i > 4 || i < 0) {
            System.err.println("Error: invalid index");
            return false;
        }
        
        return walls[i];
    }

    public void reset() {
        for (int i = 0; i < 4; i++) {
            walls[i] = true;
        }
    }

    public Boolean hasGap() {
        for (int i = 0; i < 4; i++) {
            if (!walls[i]) return true;
        }
        return false;
    }

    public String toString() {
        String ret = "";
        
        for (int i = 0; i < 4; i++) {
            ret += walls[i] ? "1" : "0";
        }

        return ret;
    }
}