//Owner: Ewan Hurley
//Created Nov 23, 2026
//Updated Dec 27, 2026

import java.util.*;
import java.io.*;

class Maze {
    enum Direction {
        UP, DOWN, LEFT, RIGHT
    }

    private Node[][] maze; //2D array of nodes
    private int width, height;
    private Random rand = new Random(); //define random
    private Set<Character> players = new HashSet<>(); //set of all players in the maze
    private int update = 0;

    //constructor
    //int w - width
    //int h - height
    public Maze(int w, int h) {
        maze = new Node[h][w];
        width = w;
        height = h;

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                maze[i][j] = new Node(2); //initialize all nodes to hold 2 players
            }
        }
    }

    //gets the width
    //return int - width
    public int getWidth() {
        return width;
    }

    //gets the height
    //return int - height
    public int getHeight() {
        return height;
    }

    public int getUpdate() {
        return update;
    }

    //attempts to add a player to the maze (thread safe)
    //char name - player name
    //int x - player x
    //int y - player y
    //return int - number corresponding to results
    public synchronized int addPlayer(char name, int x, int y) {
        if (players.contains(name)) return 1; //returns 1 if name already in use
        if (x < 0 || x >= width) return 2; //returns 2 if x is invalid
        if (y < 0 || y >= height) return 3; //returns 3 if y is invalid

        if (maze[y][x].addPlayer(name)) { //adds the player to the node
            players.add(name); //adds player to set upon success and returns 0
            update++;
            return 0;
        } else {
            return 4; //returns 4 if node is full
        }
    }

    //attempts to remove a player from a node
    //char name - player name
    //int x - player x
    //int y - player y
    //return int - number corresponding to results
    public Boolean removePlayer(char name, int x, int y) {
        if (!players.contains(name)) return false; //return false if player isn't in maze
        if (maze[y][x].removePlayer(name)) { //remove player from node
            players.remove(name); //remove player from set upon success and return true
            update++;
            return true;
        }
        return false;
    }

    //attempts to move a player in a direction (thread safe)
    //char name - player name
    //int x - player x
    //int y - player y
    //String dir - direction
    //return Boolean - results
    public synchronized Boolean movePlayer(char name, int x, int y, String dir) {
        if (dir.equals("up") && !maze[y][x].getWall(0) && !maze[y - 1][x].isFull()) { //checks if up possible
            removePlayer(name, x, y);
            addPlayer(name, x, y - 1);
        } else if (dir.equals("down") && !maze[y][x].getWall(1) && !maze[y + 1][x].isFull()) { //checks if down possible
            removePlayer(name, x, y);
            addPlayer(name, x, y + 1);
        } else if (dir.equals("left") && !maze[y][x].getWall(2) && !maze[y][x - 1].isFull()) { //checks if left possible
            removePlayer(name, x, y);
            addPlayer(name, x - 1, y);
        } else if (dir.equals("right") && !maze[y][x].getWall(3) && !maze[y][x + 1].isFull()) { //checks if right possible
            removePlayer(name, x, y);
            addPlayer(name, x + 1, y);
        } else {
            return false;
        }
        
        update++;
        return true;
    }

    //generates the maze using a helper function
    public void generateMaze() {
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                maze[i][j].reset(); //resets the maze
            }
        }

        genMazeHelper(0, 0, Direction.DOWN); //calls recursive method
    }

    //recursive helper function for generating the maze
    //int x - the x position
    //int y - the y position
    //Direction dir - the direction that the previous call moved in
    private void genMazeHelper(int x, int y, Direction dir) {
        if (maze[y][x].hasGap()) return; //ends current branch's search if it collides with a path

        if (x != 0 || y != 0) { //sets walls on all calls except the initial call
            switch (dir) {
                case UP:
                    maze[y+1][x].setWall(0, false);
                    maze[y][x].setWall(1, false);
                    break;
                case DOWN:
                    maze[y-1][x].setWall(1, false);
                    maze[y][x].setWall(0, false);
                    break;
                case LEFT:
                    maze[y][x+1].setWall(2, false);
                    maze[y][x].setWall(3, false);
                    break;
                case RIGHT:
                    maze[y][x-1].setWall(3, false);
                    maze[y][x].setWall(2, false);
                    break;
            }
        }

        Direction[] moves = {Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT}; //array of possible moves

        for (int i = 0; i < 10; i++) { //shuffle 10 times
            int m1 = rand.nextInt(4);
            int m2 = rand.nextInt(4);

            while (m1 == m2) {
                m2 = rand.nextInt(4);
            }

            Direction temp = moves[m1]; //randomly swap 2 positions in the array
            moves[m1] = moves[m2];
            moves[m2] = temp;
        }

        for (int i = 0; i < 4; i++) { //recursively attempt to move in all 4 directions
            if (moves[i] == Direction.UP && y > 0) {
                genMazeHelper(x, y - 1, moves[i]);
            } else if (moves[i] == Direction.DOWN && y < height - 1) {
                genMazeHelper(x, y + 1, moves[i]);
            } else if (moves[i] == Direction.LEFT && x > 0) {
                genMazeHelper(x - 1, y, moves[i]);
            } else if (moves[i] == Direction.RIGHT && x < width - 1) {
                genMazeHelper(x + 1, y, moves[i]);
            }
        }
    }

    //gets the maze in String format
    //return String - the String format
    public String printMaze() {
        String ret = "";
        String[] rows = new String[(2 * height) + 1]; //Array of Strings for each row of the output

        for (int i = 0; i < rows.length; i++) { //set up top wall
            rows[i] = "##";
        }

        for (int i = 0; i < (4 * width); i++) { //set up left wall
            rows[0] += "#";
        }

        for (int i = 0; i < height; i++) { //get every node
            for (int j = 0; j < width; j++) {
                char[] players = maze[i][j].getPlayers(); //gets the player list from the node

                for (char p : players) {
                    if (p == 0) { //add players to the Strings
                        rows[(2 * i) + 1] += " ";
                    } else {
                        rows[(2 * i) + 1] += p;
                    }
                }

                rows[(2 * i) + 1] += (maze[i][j].getWall(3)) ? "##" : "  "; //add right walls
                rows[(2 * i) + 2] += (maze[i][j].getWall(1)) ? "##" : "  "; //add bottom walls
                rows[(2 * i) + 2] += "##"; //bottom-right corners
            }
        }

        for (String row : rows) { //add each String to the results
            ret += row + "\n";
        }

        return ret.substring(0, ret.length() - 1);
    }
}