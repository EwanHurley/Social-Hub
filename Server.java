//Owner: Ewan Hurley
//Created Nov 12, 2026
//Updated Dec 27, 2026

import java.util.*;
import java.io.*;
import java.net.*;

class Server {
    //static variable initialization
    private static User[] users; //array of users
    private static List<String> chat = Collections.synchronizedList(new ArrayList<>()); //synchronized ArrayList of chat messages
    private static List<Integer> disconnects = Collections.synchronizedList(new ArrayList<>()); //synchronized ArrayList of queue disconnections
    private static Map<String, TicTacToe> boards = Collections.synchronizedMap(new HashMap<>()); //synchronized Map of TicTacToe boards with names
    private static Maze maze = new Maze(10, 10); //maze creation
    private static int queueSize = 0; //the size of the queue
    private static int outQueue = 0; //the number of users who have entered the server from the queue

    static class User {
        String username;
        String mode;
        String board;
        char id;
        int turn;

        public User(String name) {
            username = name;
            board = null;
            mode = "menu";
            id = 0;
            turn = -1;
        }
    }

    //handles chat and game status
    static class PassiveHandler implements Runnable {
        private PrintWriter write;
        private int chatSize = chat.size();
        private int pos;
        private int localUpdate = -1;

        //constructor
        //PrintWriter w - the PrintWriter for I/O
        //int p - the position of the player's username
        public PassiveHandler(PrintWriter w, int p) {
            write = w;
            pos = p;
        }

        //sends a message to the client with valid formatting
        //String message - the message being sent
        private void send(String message) {
            write.println(message.replace('\n', ';'));
        }

        //runs automatically upon creation
        public void run() {
            while (users[pos] != null) { //loops until the user disconnects
                if (chatSize < chat.size()) { //sends the next unread chat message
                    send(chat.get(chatSize));
                    chatSize++;
                }

                if (users[pos].mode.equals("maze") && localUpdate < maze.getUpdate()) {
                    send(maze.printMaze());
                    localUpdate = maze.getUpdate();
                }

                try { //handles TicTacToe updates
                    if (users[pos].board != null && users[pos].turn < boards.get(users[pos].board).getTurn()) { //checks if the game has updated
                        String status;
                        char win = boards.get(users[pos].board).checkWin();
                        Boolean full = boards.get(users[pos].board).checkFull();

                        if (win == users[pos].id) { //set game status
                            status = "You win: \n";
                        } else if (win != ' ' && win != users[pos].id) {
                            status = "You lose: \n";
                        } else if (full) {
                            status = "Draw: \n";
                        } else if ((users[pos].id == 'X' && boards.get(users[pos].board).getTurn() % 2 == 0) || (users[pos].id == 'O' && boards.get(users[pos].board).getTurn() % 2 == 1)) {
                            status = "place <location (1-9)>\nYour turn: \n";
                        } else {
                            status = "Opponent's turn: \n";
                        }
                        
                        send(status + boards.get(users[pos].board).toString()); //send game status followed by game state

                        users[pos].turn++; //update turn
                        
                        if (win != ' ' || full) { //check for win condition or draw
                            String temp = users[pos].board;

                            //reset data
                            users[pos].board = null;
                            users[pos].turn = -1;
                            users[pos].id = 0;

                            try { //sleeps for 100 ms to allow both players to reset data
                                Thread.sleep(100);
                            } catch (InterruptedException e) {
                                System.err.println("Error during passive check");
                                break;
                            }

                            boards.remove(temp); //remove board from map
                        }
                    }
                } catch (NullPointerException p) { //check for opponent disconnect
                    users[pos].board = null; //reset data
                    users[pos].turn = -1;
                    users[pos].id = 0;
                    send("Error: opponent disconnected");
                }

                try { //sleeps for 100 ms to prevent CPU overuse
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    System.err.println("Error during passive check");
                    break;
                }
            }
        }
    }

    //handles all client functions
    static class ClientHandler implements Runnable {
        private Socket client; //the client socket
        private PrintWriter write; //the output writer
        private BufferedReader read; //the input reader

        //variables for state tracking
        private int pos = -1;
        private int queuePos;
        private int x = -1;
        private int y = -1;

        //command options for each mode
        private String[] mainOptions = {"setName <name>", "chat <input...>", "getName", "getNameList", "getChat", "help", "exit"};
        private String[] menuOptions = {"maze", "TicTacToe"};
        private String[] mazeOptions = {"getMaze", "spawn <char> <x> <y>", "despawn", "move <up, down, left, right>"};
        private String[] ticTacToeOptions = {"getBoards", "makeBoard <name>", "joinBoard <name>"};

        //constructor
        //Socket c - the client socket
        //int q - the current position in the queue
        public ClientHandler(Socket c, int q) {
            client = c;
            queuePos = q;

            try { //initializes the I/O objects using the client socket
                write = new PrintWriter(client.getOutputStream(), true);
                read = new BufferedReader(new InputStreamReader(client.getInputStream()));
            } catch (IOException e) {
                System.err.println("Failed to initialize I/O");
            }
        }

        //gets a formatted list of valid commands
        //return String - the formatted list
        private String printOptions() {
            String response = "___" + users[pos].mode + "___\n";
            int curr = 1;

            if (!users[pos].mode.equals("menu")) { //if not in menu, option 1 is menu
                response += "1: menu\n";
                curr++;
            } else { //if in menu, first options are all other modes
                for (String s : menuOptions) {
                    response += curr + ": " + s + "\n";
                    curr++;
                }
            }

            if (users[pos].mode.equals("maze")) { //if in maze, add all maze commands
                for (String s : mazeOptions) {
                    response += curr + ": " + s + "\n";
                    curr++;
                }
            }

            if (users[pos].mode.equals("TicTacToe")) { //if in TicTacToe, add all TicTacToe commands
                if (users[pos].board != null && boards.get(users[pos].board).getTurn() >= 0) { //in game
                    response += curr + ": place <location (1-9)>\n";
                    curr++;
                } else {
                    for (String s : ticTacToeOptions) { //out of game
                        response += curr + ": " + s + "\n";
                        curr++;
                    }
                }
            }

            for (String s : mainOptions) { //add all universal commands to the end
                response += curr + ": " + s + "\n";
                curr++;
            }

            return response.substring(0, response.length() - 1); //returns the formatted string without the final '\n'
        }

        //sends a formatted message to the client
        //String message - the message being sent
        private void send(String message) {
            write.println(message.replace('\n', ';'));
        }

        //despawns the player from the maze
        //return Boolean - true on success
        private Boolean despawn() {
            if (users[pos].id != 0) { //checks if the user has already spawned in
                maze.removePlayer(users[pos].id, x, y); //removes the player from the maze
                users[pos].id = 0; //resets maze state variables
                x = -1;
                y = -1;
                return true;
            }
            return false;
        }

        //checks if an input is a valid main command and returns a response
        //String[] input - the inputted command
        //return String - the response being sent back to the client
        private String mainCommands(String[] input) {
            String response = "";

            if (input[0].equals("setName")) { //changes the player's username
                if (input.length == 2) { //verifies the command length
                    users[pos].username = input[1]; //modifies the player's username
                    response = "confirmed";
                } else {
                    response = "incorrect format: setName <name>";
                }
            } else if (input[0].equals("chat")) { //sends a message to the chat
                if (input.length > 1) { //verifies the input length
                    String temp = input[1]; //saves the message in String format
                    for (int i = 2; i < input.length; i++) {
                        temp += " " + input[i];
                    }
                    chat.add(users[pos].username + ": " + temp); //adds the message to the chat
                    response = "confirmed";
                } else {
                    response = "incorrect format: chat <input...>";
                }
            } else if (input[0].equals("getName")) { //gets the player's username
                response = users[pos].username;
            } else if (input[0].equals("getNameList")) { //gets the current player list
                int index = 1;
                for (int i = 0; i < users.length; i++) {
                    if (users[i] != null) { //adds every valid users[pos].id to the response
                        if (index > 1) response += "\n";
                        response += index + ": " + users[i].username;
                        index++;
                    }
                }
            } else if (input[0].equals("getChat")) { //gets the whole chat
                if (chat.size() == 0) { //checks for valid chat to output
                    response = "chat is empty";
                } else {
                    response = chat.get(0);
                    for (int i = 1; i < chat.size(); i++) {
                        response += "\n" + chat.get(i); //adds the whole chat to response
                    }
                }
            } else if (input[0].equals("help")) { //gets all valid commands
                response = printOptions();
            }

            return response;
        }

        //checks if an input is a valid maze command and returns a response
        //String[] input - the inputted command
        //return String - the response being sent back to the client
        private String mazeCommands(String[] input) {
            String response = "";

            if (input[0].equals("getMaze")) { //gets the maze
                response = maze.printMaze();
            } else if (input[0].equals("spawn")) { //spawns the player into the maze
                if (users[pos].id == 0) { //checks if the user has already spawned in
                    if (input.length != 4 || input[1].length() != 1) { //verifies input length
                        response = "incorrect format: spawn <char> <x> <y>";
                    } else {
                        try {
                            int result = maze.addPlayer(input[1].charAt(0), Integer.parseInt(input[2]), Integer.parseInt(input[3])); //attempts to add the player to the maze
                            switch (result) {
                                case 1: //error 1: users[pos].id already taken
                                    response = "invalid input: select different name";
                                    break;
                                case 2: //error 2: x out of bounds
                                    response = "invalid input: x must be between 0 and " + (maze.getWidth() - 1);
                                    break;
                                case 3: //error 3: y out of bounds
                                    response = "invalid input: y must be between 0 and " + (maze.getHeight() - 1);
                                    break;
                                case 4: //error 4: location is full
                                    response = "invalid input: select different location";
                                    break;
                                default: //success
                                    users[pos].id = input[1].charAt(0); //saves state information
                                    x = Integer.parseInt(input[2]);
                                    y = Integer.parseInt(input[3]);
                            }
                        } catch (NumberFormatException n) { //catches invalid number input
                            response = "incorrect format: spawn <char> <x> <y>";
                        }
                    }
                } else {
                    response = "invalid command: user has already spawned";
                }
            } else if (input[0].equals("despawn")) { //removes the player from the maze
                if (!despawn()) response = "invalid command: user has not spawned yet";
            } else if (input[0].equals("move")) { //moves the player in a direction
                if (input.length != 2 || !(input[1].equals("up") || input[1].equals("down") || input[1].equals("left") || input[1].equals("right"))) {
                    response = "invalid format: move <up, down, left, right>"; //verifies command
                } else if (users[pos].id == 0) { //checks if user has spawned in
                    response = "invalid command: user has not spawned yet";
                } else {
                    if (maze.movePlayer(users[pos].id, x, y, input[1])) { //attempts to move the player
                        switch (input[1]) { //updates player position
                            case "up":
                                y--;
                                break;
                            case "down":
                                y++;
                                break;
                            case "left":
                                x--;
                                break;
                            case "right":
                                x++;
                        }
                    } else {
                        response = "invalid input";
                    }
                }
            }

            return response;
        }

        //checks if an input is a valid TicTacToe command and returns a response
        //String[] input - the inputted command
        //return String - the response being sent back to the client
        private String ticTacToeCommands(String[] input) {
            String response = "";

            try {
                if (input[0].equals("getBoards")) { //gets a list of all board names
                    int curr = 1;
                    for (String n : boards.keySet()) { //add each key to the response
                        response += curr + ": " + n + "\n";
                        curr++;
                    }
                    
                    if (response.length() > 0) {
                        response = response.substring(0, response.length() - 1); //cut out final new line
                    } else {
                        response = "Board list empty";
                    }
                } else if (input[0].equals("makeBoard")) { //adds a board to the map
                    if (input.length != 2) { //validate input length
                        response = "Invalid format: makeBoard <name>";
                    } else if (boards.containsKey(input[1])) { //checks if game already exists
                        response = "Invalid input: game already exists";
                    } else {
                        if (users[pos].board != null && users[pos].id == 'X') boards.remove(users[pos].board); //delete board if already in one
                        boards.put(input[1], new TicTacToe()); //add board to map
                        users[pos].board = input[1]; //update values
                        users[pos].id = 'X';
                        response = "confirmed";
                    }
                } else if (input[0].equals("joinBoard")) { //joins an existing board
                    if (input.length != 2) { //validates input length
                        response = "Invalid format: joinBoard <name>";
                    } else if (!boards.containsKey(input[1])) { //checks if board exists
                        response = "Invalid input: board does not exist";
                    } else if (boards.get(input[1]).getTurn() >= 0) { //checks if board is full
                        response = "Invalid input: board is full";
                    } else {
                        if (users[pos].board != null && users[pos].id == 'X') boards.remove(users[pos].board); //removes board if already in one
                        boards.get(input[1]).setTurn(0); //start board
                        users[pos].board = input[1]; //update values
                        users[pos].id = 'O';
                    }
                } else if (users[pos].board != null && boards.get(users[pos].board).getTurn() >= 0 && input[0].equals("place")) { //places an X or O on the board
                    if (input.length != 2) { //validates input length
                        response = "Invalid format: place <location (1-9)>";
                    } else if ((users[pos].id == 'X' && boards.get(users[pos].board).getTurn() % 2 == 1) || (users[pos].id == 'O' && boards.get(users[pos].board).getTurn() % 2 == 0)) { //checks player turn
                        response = "Invalid input: not your turn";
                    } else {
                        try {
                            if (!boards.get(users[pos].board).addPiece(users[pos].id, Integer.parseInt(input[1]) - 1)) { //checks if location is valid
                                response = "Invalid input: choose another location";
                            }
                        } catch (NumberFormatException n) { //verify input is number
                            response = "Invalid format: place <location (1-9)>";
                        }
                    }
                }
            } catch (NullPointerException p) {} //prevents crash upon opponent disconnect

            return response;
        }

        //checks if an input is a valid mode command and returns a response
        //String[] input - the inputted command
        //return String - the response being sent back to the client
        private String modeCommands(String[] input) {
            String response = "";

            if (!users[pos].mode.equals("menu") && input[0].equals("menu")) { //returns the player to the main menu
                String temp = users[pos].mode;
                users[pos].mode = "menu";
                if (temp.equals("maze")) { //despawns the player if in the maze
                    despawn();
                } else if (temp.equals("TicTacToe")) { //resets TicTacToe variables
                    boards.remove(users[pos].board);
                    users[pos].id = 0;
                    users[pos].board = null;
                    users[pos].turn = -1;
                }
                response = printOptions(); //returns the menu commands
            } else if (input[0].equals("maze") && users[pos].mode.equals("menu")) { //sends the player to the maze
                users[pos].mode = "maze";
                response = printOptions(); //returns the maze commands
            } else if (input[0].equals("TicTacToe") && users[pos].mode.equals("menu")) {
                users[pos].mode = "TicTacToe";
                response = printOptions();
            }

            return response;
        }

        //attempts to join the game
        //return Boolean - true on success
        private Boolean attemptJoin() {
            if (queuePos == 1) {
                for (int i = 0; i < users.length; i++) {
                    if (users[i] == null) { //searches for an open position in the server
                        users[i] = new User("Player" + (i + 1)); //sets default username
                        System.out.println(users[i].username + " connected"); //prints connect message to the server
                        pos = i; //sets player position
                        queueSize--; //updates the queue size
                        outQueue++; //updates the out queue
                        System.out.println("Queue size: " + queueSize); //prints the queue size to the server
                        send("connected"); //sends connect message to the client
                        send(printOptions()); //sends menu commands to the client
                        return true;
                    }
                }
            }

            return false;
        }

        //places the player into the queue until a spot is available
        private Boolean handleQueue() {
            int localOutQueue = outQueue;
            int disPos = disconnects.size(); 

            try {
                if (attemptJoin()) return true; //initial join attempt

                send("Position in queue: " + queuePos); //send the queue position to the client

                while (pos < 0) { //loops until the user exits the queue
                    if (read.readLine() == null) return false; //exits if the user disconnects

                    if (localOutQueue != outQueue) { //updates the player queue position
                        localOutQueue++;
                        queuePos--;
                        send("Position in queue: " + queuePos); //sends the updated queue position to the client
                    }

                    if (disPos < disconnects.size()) { //checks for client disconnects
                        if (queuePos > disconnects.get(disPos)) { //if a client disconnected from a smaller position, update position
                            queuePos--;
                            send("Position in queue: " + queuePos);
                        }

                        disPos++;
                    }

                    if (attemptJoin()) return true; //attempt to join the game

                    try { //sleeps for 100 ms to prevent CPU overuse
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        System.err.println("Error in queue");
                        break;
                    }
                }
            } catch (IOException e) { //catches queue disconnects
                System.err.println("Client disconnected from queue at pos: " + queuePos);
                if (pos < 0) {
                    queueSize--;
                    disconnects.add(queuePos);
                    System.out.println("Queue size: " + queueSize);
                }
            }

            return false;
        }

        //automatically runs on start
        public void run() {
            try {
                String text, response;

                if (handleQueue()) { //send the client into the queue
                    PassiveHandler handler = new PassiveHandler(write, pos); //create passive thread once connected to server
                    new Thread(handler).start();
                }

                while((text = read.readLine()) != null) { //loops until client disconnect
                    if (text == "") continue; //ignores empty inputs
                    
                    System.out.println(users[pos].username +  " sent: " + text); //prints the client input to the server

                    if (text.indexOf(';') != -1) { //handle blacklisted character
                        send("Invalid input: cannot contain semicolon");
                        continue;
                    }

                    String[] message = text.split(" "); //splits the input into words

                    response = mainCommands(message); //checks the main commands

                    if (response.equals("")) response = modeCommands(message); //checks the mode commands

                    if (response.equals("")) {
                        if (users[pos].mode.equals("maze")) response = mazeCommands(message); //checks the maze commands
                        if (users[pos].mode.equals("TicTacToe")) response = ticTacToeCommands(message); //checks the TicTacToe commands
                    }

                    send(response); //send the response to the client
                }

                if (pos >= 0) { //removes userusers[pos].id and despawns player
                    System.out.println(users[pos].username + " disconnected");
                    if (users[pos].mode.equals("maze")) despawn();
                    if (users[pos].mode.equals("TicTacToe")) boards.remove(users[pos].board);
                    users[pos] = null;
                }

                //close I/O and socket
                write.close();
                read.close();
                client.close();
            } catch (IOException e) { //catch I/O exception
                if (pos > -1) { //removes userusers[pos].id and despawns player
                    System.err.println("Failed to read from " + users[pos].username);
                    despawn();
                    users[pos] = null;
                }
            }
        }
    }

    public static void main(String[] args) {
        if (args.length != 1) { //checks for valid CLA length
            System.out.println("Command line format: java Server <max clients (positive int)>");
            System.exit(1);
        } else {
            try {
                int maxLength = Integer.parseInt(args[0]);
                if (maxLength > 0) { //checks if the max length is a valid number
                    users = new User[maxLength]; //initializes the user array
                    for (int i = 0; i < maxLength; i++) {
                        users[i] = null; //sets all users to null
                    }
                } else {
                    System.out.println("Command line format: java Server <max clients (positive int)>");
                    System.exit(1);
                }
            } catch (NumberFormatException n) { //catches invalid number inputs
                System.out.println("Command line format: java Server <max clients (positive int)>");
                System.exit(1);
            }
        }

        ServerSocket server = null; //initialize the server socket

        try {
            server = new ServerSocket(10101); //sets the port to 10101 (temporary)
            server.setReuseAddress(true); //prevents the server from being unable to connect to port
            System.out.println("Starting server");

            maze.generateMaze(); //generates the maze
            System.out.println(maze.printMaze());

            while (true) { //loops until the server closes
                Socket client = server.accept(); //listens for client connection
                System.out.println("Connected to client");

                queueSize++; //update the queue size
                System.out.println("Queue size: " + queueSize);

                ClientHandler handler = new ClientHandler(client, queueSize); //creates a thread to handle the client
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("Server failed to start");
            System.exit(1);
        } finally { //closes the server upon exit
            if (server != null) {
                try {
                    server.close();
                    System.out.println("Server closed");
                } catch (IOException e) {
                    System.err.println("Error closing the server");
                }
            }
        }
    }
}