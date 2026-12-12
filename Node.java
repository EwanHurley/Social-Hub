import java.util.*;
import java.io.*;

class Node {
    private Boolean[] walls; //top bottom left right

    public Node() {
        walls = new Boolean[4];

        for (int i = 0; i < 4; i++) {
            walls[i] = true;
        }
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