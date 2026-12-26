import java.util.*;
import java.io.*;
import java.net.*;

class Server {
    //static variable initialization
    static String[] users; //array of usernames
    static String[] tBoards; //array of TicTacToe board names
    static int[] tTurns; //array of TicTacToe turns
    static char[] names; //array of names for games
    static List<String> chat = Collections.synchronizedList(new ArrayList<>()); //synchronized ArrayList of chat messages
    static List<Integer> disconnects = Collections.synchronizedList(new ArrayList<>()); //synchronized ArrayList of queue disconnections
    static Map<String, TicTacToe> boards = Collections.synchronizedMap(new HashMap<>()); //synchronized Map of TicTacToe boards with names
    static Maze maze = new Maze(10, 10); //maze creation
    static int queueSize = 0; //the size of the queue
    static int outQueue = 0; //the number of users who have entered the server from the queue

    //handles chat and game status
    static class PassiveHandler implements Runnable {
        PrintWriter write;
        int chatSize = chat.size();
        int pos;
        int localUpdate = maze.getUpdate();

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

                if (localUpdate < maze.getUpdate()) {
                    send(maze.printMaze());
                    localUpdate = maze.getUpdate();
                }

                try { //handles TicTacToe updates
                    if (tBoards[pos] != null && tTurns[pos] < boards.get(tBoards[pos]).getTurn()) { //checks if the game has updated
                        String status;
                        char win = boards.get(tBoards[pos]).checkWin();
                        Boolean full = boards.get(tBoards[pos]).checkFull();

                        if (win == names[pos]) { //set game status
                            status = "You win: \n";
                        } else if (win != ' ' && win != names[pos]) {
                            status = "You lose: \n";
                        } else if (full) {
                            status = "Draw: \n";
                        } else if ((names[pos] == 'X' && boards.get(tBoards[pos]).getTurn() % 2 == 0) || (names[pos] == 'O' && boards.get(tBoards[pos]).getTurn() % 2 == 1)) {
                            status = "place <location (1-9)>\nYour turn: \n";
                        } else {
                            status = "Opponent's turn: \n";
                        }
                        
                        send(status + boards.get(tBoards[pos]).toString()); //send game status followed by game state

                        tTurns[pos]++; //update turn
                        
                        if (win != ' ' || full) { //check for win condition or draw
                            String temp = tBoards[pos];

                            //reset data
                            tBoards[pos] = null;
                            tTurns[pos] = -1;
                            names[pos] = 0;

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
                    tBoards[pos] = null; //reset data
                    tTurns[pos] = -1;
                    names[pos] = 0;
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
        Socket client; //the client socket
        PrintWriter write; //the output writer
        BufferedReader read; //the input reader

        //variables for state tracking
        int pos = -1;
        int queuePos;
        int x = -1;
        int y = -1;
        String mode = "menu";

        //command options for each mode
        String[] mainOptions = {"setName <name>", "chat <input...>", "getName", "getNameList", "getChat", "help", "exit"};
        String[] menuOptions = {"maze", "TicTacToe"};
        String[] mazeOptions = {"getMaze", "spawn <char> <x> <y>", "despawn", "move <up, down, left, right>"};
        String[] ticTacToeOptions = {"getBoards", "makeBoard <name>", "joinBoard <name>"};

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
            String response = "___" + mode + "___\n";
            int curr = 1;

            if (!mode.equals("menu")) { //if not in menu, option 1 is menu
                response += "1: menu\n";
                curr++;
            } else { //if in menu, first options are all other modes
                for (String s : menuOptions) {
                    response += curr + ": " + s + "\n";
                    curr++;
                }
            }

            if (mode.equals("maze")) { //if in maze, add all maze commands
                for (String s : mazeOptions) {
                    response += curr + ": " + s + "\n";
                    curr++;
                }
            }

            if (mode.equals("TicTacToe")) { //if in TicTacToe, add all TicTacToe commands
                if (tBoards[pos] != null && boards.get(tBoards[pos]).turn >= 0) { //in game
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
            if (names[pos] != 0) { //checks if the user has already spawned in
                maze.removePlayer(names[pos], x, y); //removes the player from the maze
                names[pos] = 0; //resets maze state variables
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
                    users[pos] = input[1]; //modifies the player's username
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
                    chat.add(users[pos] + ": " + temp); //adds the message to the chat
                    response = "confirmed";
                } else {
                    response = "incorrect format: chat <input...>";
                }
            } else if (input[0].equals("getName")) { //gets the player's username
                response = users[pos];
            } else if (input[0].equals("getNameList")) { //gets the current player list
                int index = 1;
                for (int i = 0; i < users.length; i++) {
                    if (users[i] != null) { //adds every valid names[pos] to the response
                        if (index > 1) response += "\n";
                        response += index + ": " + users[i];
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
                if (names[pos] == 0) { //checks if the user has already spawned in
                    if (input.length != 4 || input[1].length() != 1) { //verifies input length
                        response = "incorrect format: spawn <char> <x> <y>";
                    } else {
                        try {
                            int result = maze.addPlayer(input[1].charAt(0), Integer.parseInt(input[2]), Integer.parseInt(input[3])); //attempts to add the player to the maze
                            switch (result) {
                                case 1: //error 1: names[pos] already taken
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
                                    names[pos] = input[1].charAt(0); //saves state information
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
                } else if (names[pos] == 0) { //checks if user has spawned in
                    response = "invalid command: user has not spawned yet";
                } else {
                    if (maze.movePlayer(names[pos], x, y, input[1])) { //attempts to move the player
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
                        if (tBoards[pos] != null && names[pos] == 'X') boards.remove(tBoards[pos]); //delete board if already in one
                        boards.put(input[1], new TicTacToe()); //add board to map
                        tBoards[pos] = input[1]; //update values
                        names[pos] = 'X';
                        response = "confirmed";
                    }
                } else if (input[0].equals("joinBoard")) { //joins an existing board
                    if (input.length != 2) { //validates input length
                        response = "Invalid format: joinBoard <name>";
                    } else if (!boards.containsKey(input[1])) { //checks if board exists
                        response = "Invalid input: board does not exist";
                    } else if (boards.get(input[1]).turn >= 0) { //checks if board is full
                        response = "Invalid input: board is full";
                    } else {
                        if (tBoards[pos] != null && names[pos] == 'X') boards.remove(tBoards[pos]); //removes board if already in one
                        boards.get(input[1]).setTurn(0); //start board
                        tBoards[pos] = input[1]; //update values
                        names[pos] = 'O';
                    }
                } else if (tBoards[pos] != null && boards.get(tBoards[pos]).turn >= 0 && input[0].equals("place")) { //places an X or O on the board
                    if (input.length != 2) { //validates input length
                        response = "Invalid format: place <location (1-9)>";
                    } else if ((names[pos] == 'X' && boards.get(tBoards[pos]).turn % 2 == 1) || (names[pos] == 'O' && boards.get(tBoards[pos]).turn % 2 == 0)) { //checks player turn
                        response = "Invalid input: not your turn";
                    } else {
                        try {
                            if (!boards.get(tBoards[pos]).addPiece(names[pos], Integer.parseInt(input[1]) - 1)) { //checks if location is valid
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

            if (!mode.equals("menu") && input[0].equals("menu")) { //returns the player to the main menu
                if (mode.equals("maze")) { //despawns the player if in the maze
                    despawn();
                } else if (mode.equals("TicTacToe")) { //resets TicTacToe variables
                    boards.remove(tBoards[pos]);
                    names[pos] = 0;
                    tBoards[pos] = null;
                    tTurns[pos] = -1;
                }
                mode = "menu";
                response = printOptions(); //returns the menu commands
            } else if (input[0].equals("maze") && mode.equals("menu")) { //sends the player to the maze
                mode = "maze";
                response = printOptions(); //returns the maze commands
            } else if (input[0].equals("TicTacToe") && mode.equals("menu")) {
                mode = "TicTacToe";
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
                        users[i] = "Player" + (i + 1); //sets default username
                        System.out.println(users[i] + " connected"); //prints connect message to the server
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
            int disPos = 0; 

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
                    
                    System.out.println(users[pos] +  " sent: " + text); //prints the client input to the server

                    if (text.indexOf(';') != -1) { //handle blacklisted character
                        send("Invalid input: cannot contain semicolon");
                        continue;
                    }

                    String[] message = text.split(" "); //splits the input into words

                    response = mainCommands(message); //checks the main commands

                    if (response.equals("")) response = modeCommands(message); //checks the mode commands

                    if (response.equals("")) {
                        if (mode.equals("maze")) response = mazeCommands(message); //checks the maze commands
                        if (mode.equals("TicTacToe")) response = ticTacToeCommands(message); //checks the TicTacToe commands
                    }

                    send(response); //send the response to the client
                }

                if (pos >= 0) { //removes usernames[pos] and despawns player
                    System.out.println(users[pos] + " disconnected");
                    users[pos] = null;
                    if (mode.equals("maze")) despawn();
                    if (mode.equals("TicTacToe")) boards.remove(tBoards[pos]);
                }

                //close I/O and socket
                write.close();
                read.close();
                client.close();
            } catch (IOException e) { //catch I/O exception
                if (pos > -1) { //removes usernames[pos] and despawns player
                    System.err.println("Failed to read from " + users[pos]);
                    users[pos] = null;
                    despawn();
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
                    users = new String[maxLength]; //initializes the arrays
                    tBoards = new String[maxLength];
                    tTurns = new int[maxLength];
                    names = new char[maxLength];
                    for (int i = 0; i < maxLength; i++) {
                        users[i] = null; //sets all usernames/boards to null
                        tBoards[i] = null;
                        tTurns[i] = -1; //sets all turns to -1
                        names[i] = 0; //sets all names to 0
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