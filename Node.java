//Owner: Ewan Hurley
//Created Nov 23, 2026
//Updated Dec 27, 2026

import java.util.*;
import java.io.*;

class Node {
    private Boolean[] walls; //top bottom left right
    private char[] players; //array of players in the node

    //constructor
    //int size - the max players in the node
    public Node(int size) {
        walls = new Boolean[4];

        for (int i = 0; i < 4; i++) { //set all walls to true by default
            walls[i] = true;
        }

        players = new char[size]; //set up player list
        for (int i = 0; i < size; i++) {
            players[i] = 0;
        }
    }

    //tries to add a player to the node
    //char player - the player being added
    //return Boolean - true on success
    public Boolean addPlayer(char player) {
        for (int i = 0; i < players.length; i++) {
            if (players[i] == 0) { //searches for an empty space and adds the player
                players[i] = player;
                return true;
            }
        }
        return false;
    }

    //tries to remove a player from the node
    //char player - the player being removed
    //return Boolean - true on success
    public Boolean removePlayer(char player) {
        for (int i = 0; i < players.length; i++) {
            if (players[i] == player) { //checks if the player exists and removes them
                players[i] = 0;
                return true;
            }
        }
        return false;
    }

    //checks if the player list is full
    //return Boolean - true if full
    public Boolean isFull() {
        for (char p : players) { //returns false if 1 space is empty
            if (p == 0) return false;
        }
        return true;
    }

    //gets the player list
    //return char[] - the player list
    public char[] getPlayers() {
        return players;
    }

    //modifies the value of a wall
    //int i - the wall
    //Boolean val - the new value of the wall
    public void setWall(int i, Boolean val) {
        if (i > 4 || i < 0) { //checks if i is valid
            System.err.println("Error: invalid index");
            return;
        }

        walls[i] = val;
    }

    //modifies all of the walls based on a string
    //String node - combination of '1' and '0'
    public void setWalls(String node) {
        if (node.length() < 4) { //checks if the String is too small
            System.err.println("Error: invalid size");
            return;
        }

        for (int i = 0; i < 4; i++) { //changes each wall
            if (node.charAt(i) == '0') {
                walls[i] = false;
            } else if (node.charAt(i) == '1') {
                walls[i] = true;
            } else { //catches invalid inputs
                System.err.println("Error: invalid string");
                return;
            }
        }
    }

    //gets the value of a wall
    //int i - the wall
    //return Boolean - the value
    public Boolean getWall(int i) {
        if (i > 4 || i < 0) { //verifies i
            System.err.println("Error: invalid index");
            return false;
        }
        
        return walls[i];
    }

    //resets the node to defaults
    public void reset() {
        for (int i = 0; i < 4; i++) {
            walls[i] = true; //sets every wall to true
        }
    }

    //checks if there is an empty wall
    //Boolean - results
    public Boolean hasGap() {
        for (int i = 0; i < 4; i++) { //returns true if a wall is empty
            if (!walls[i]) return true;
        }
        return false;
    }

    //converts the Node to a String
    //return String - String version of the node
    public String toString() {
        String ret = "";
        
        for (int i = 0; i < 4; i++) { //writes 1 on true and 0 on false
            ret += walls[i] ? "1" : "0";
        }

        return ret;
    }
}