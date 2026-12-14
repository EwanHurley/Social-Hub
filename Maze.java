import java.util.*;
import java.io.*;

class Maze {
    enum Direction {
        UP, DOWN, LEFT, RIGHT
    }

    Node[][] maze;
    int width, height;
    Random rand = new Random();
    Set<Character> players = new HashSet<>();

    public Maze(int w, int h) {
        maze = new Node[h][w];
        width = w;
        height = h;

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                maze[i][j] = new Node(2);
            }
        }
    }

    public Maze(String copy) {
        String[] nodes = copy.split(" ");

        width = Integer.parseInt(nodes[0]);
        height = Integer.parseInt(nodes[1]);

        maze = new Node[height][width];

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                maze[i][j] = new Node(2);
            }
        }

        int x = 0;
        int y = 0;

        for (int i = 2; i < nodes.length; i++) {
            if (i == height * width + 2) break;

            maze[y][x].setWalls(nodes[i]);
            x++;

            if (x == width) {
                x = 0;
                y++;
            }
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public synchronized int addPlayer(char name, int x, int y) {
        if (players.contains(name)) return 1;
        if (x < 0 || x >= width) return 2;
        if (y < 0 || y >= height) return 3;

        Boolean result = maze[y][x].addPlayer(name);
        if (result) {
            players.add(name);
            return 0;
        } else {
            return 4;
        }
    }

    public Boolean removePlayer(char name, int x, int y) {
        if (!players.contains(name)) return false;
        if (maze[y][x].removePlayer(name)) {
            players.remove(name);
            return true;
        }
        return false;
    }

    public synchronized Boolean movePlayer(char name, int x, int y, String dir) {
        if (dir.equals("up") && !maze[y][x].getWall(0) && !maze[y - 1][x].isFull()) {
            removePlayer(name, x, y);
            addPlayer(name, x, y - 1);
        } else if (dir.equals("down") && !maze[y][x].getWall(1) && !maze[y + 1][x].isFull()) {
            removePlayer(name, x, y);
            addPlayer(name, x, y + 1);
        } else if (dir.equals("left") && !maze[y][x].getWall(2) && !maze[y][x - 1].isFull()) {
            removePlayer(name, x, y);
            addPlayer(name, x - 1, y);
        } else if (dir.equals("right") && !maze[y][x].getWall(3) && !maze[y][x + 1].isFull()) {
            removePlayer(name, x, y);
            addPlayer(name, x + 1, y);
        } else {
            return false;
        }
        
        return true;
    }

    public void generateMaze() {
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                maze[i][j].reset();
            }
        }

        Direction init;
        if (rand.nextInt(2) == 0) {
            init = Direction.DOWN;
        } else {
            init = Direction.RIGHT;
        }

        genMazeHelper(0, 0, init);
    }

    private void genMazeHelper(int x, int y, Direction dir) {
        if (maze[y][x].hasGap()) return;

        if (x != 0 || y != 0) {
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

        Direction[] moves = {Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT};

        for (int i = 0; i < 10; i++) { //shuffle
            int m1 = rand.nextInt(4);
            int m2 = rand.nextInt(4);

            while (m1 == m2) {
                m2 = rand.nextInt(4);
            }

            Direction temp = moves[m1];
            moves[m1] = moves[m2];
            moves[m2] = temp;
        }

        for (int i = 0; i < 4; i++) {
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

    public String printMaze() {
        String ret = "";
        String[] rows = new String[(2 * height) + 1];

        for (int i = 0; i < rows.length; i++) {
            rows[i] = "##";
        }

        for (int i = 0; i < (4 * width); i++) {
            rows[0] += "#";
        }

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                char[] players = maze[i][j].getPlayers();

                for (char p : players) {
                    if (p == 0) {
                        rows[(2 * i) + 1] += " ";
                    } else {
                        rows[(2 * i) + 1] += p;
                    }
                }

                rows[(2 * i) + 1] += (maze[i][j].getWall(3)) ? "##" : "  ";
                rows[(2 * i) + 2] += (maze[i][j].getWall(1)) ? "##" : "  ";
                rows[(2 * i) + 2] += "##";
            }
        }

        for (String row : rows) {
            ret += row + "\n";
        }

        return ret;
    }

    public String toString() {
        String ret = "";

        ret += width + " " + height + " ";

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                ret += maze[i][j].toString() + " ";
            }
        }

        return ret;
    }
}