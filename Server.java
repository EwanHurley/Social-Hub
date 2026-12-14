import java.util.*;
import java.io.*;
import java.net.*;

class Server {
    static List<String> users = Collections.synchronizedList(new ArrayList<>());
    static List<String> chat = Collections.synchronizedList(new ArrayList<>());
    static Maze maze = new Maze(10, 10);

    //handles chat and game status
    static class PassiveHandler implements Runnable {
        PrintWriter write;
        int chatSize = chat.size();
        int pos;

        public PassiveHandler(PrintWriter w, int p) {
            write = w;
            pos = p;
        }

        private void send(String message) {
            write.println(message);
            write.println("end");
        }

        public void run() {
            while (users.get(pos) != null) {
                if (chatSize < chat.size()) {
                    send(chat.get(chatSize));
                    chatSize++;
                }

                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    System.err.println("Error during passive check");
                    break;
                }
            }
        }
    }

    static class ClientHandler implements Runnable {
        Socket client;
        int pos;
        char name = 0;
        int x = -1;
        int y = -1;

        public ClientHandler(Socket c, int p) {
            client = c;
            pos = p;
        }

        private void send(PrintWriter write, String message) {
            write.println(message);
            write.println("end");
        }

        private Boolean despawn() {
            if (name != 0) {
                maze.removePlayer(name, x, y);
                name = 0;
                x = -1;
                y = -1;
                return true;
            }
            return false;
        }

        public void run() {
            PrintWriter write;
            BufferedReader read;

            try {
                String text, response;

                write = new PrintWriter(client.getOutputStream(), true);
                read = new BufferedReader(new InputStreamReader(client.getInputStream()));

                PassiveHandler handler = new PassiveHandler(write, pos);
                new Thread(handler).start();

                while((text = read.readLine()) != null) {
                    System.out.println(users.get(pos) +  " sent: " + text);
                    String[] message = text.split(" ");
                    response = "";

                    if (message[0].equals("setName")) {
                        if (message.length == 2) {
                            users.set(pos, message[1]);
                            response = "confirmed";
                        } else {
                            response = "incorrect format: setName <name>";
                        }
                    } else if (message[0].equals("chat")) {
                        if (message.length > 1) {
                            String temp = message[1];
                            for (int i = 2; i < message.length; i++) {
                                temp += " " + message[i];
                            }
                            chat.add(users.get(pos) + ": " + temp);
                            response = "confirmed";
                        } else {
                            response = "incorrect format: chat <message>";
                        }
                    } else if (message[0].equals("getName")) {
                        response = users.get(pos);
                    } else if (message[0].equals("getNameList")) {
                        int index = 1;
                        for (int i = 0; i < users.size(); i++) {
                            if (users.get(i) != null) {
                                if (index > 1) response += "\n";
                                response += index + ": " + users.get(i);
                                index++;
                            }
                        }
                    } else if (message[0].equals("getChat")) {
                        if (chat.size() == 0) {
                            response = "chat is empty";
                        } else {
                            response = chat.get(0);
                            for (int i = 1; i < chat.size(); i++) {
                                response += "\n" + chat.get(i);
                            }
                        }
                    } else if (message[0].equals("getMaze")) {
                        response = maze.printMaze();
                    } else if (message[0].equals("spawn")) {
                        if (name == 0) {
                            if (message.length != 4 || message[1].length() != 1) {
                                response = "incorrect format: spawn <char> <x> <y>";
                            } else {
                                try {
                                    int result = maze.addPlayer(message[1].charAt(0), Integer.parseInt(message[2]), Integer.parseInt(message[3]));
                                    switch (result) {
                                        case 1:
                                            response = "invalid input: select different name";
                                            break;
                                        case 2:
                                            response = "invalid input: x must be between 0 and " + (maze.getWidth() - 1);
                                            break;
                                        case 3:
                                            response = "invalid input: y must be between 0 and " + (maze.getHeight() - 1);
                                            break;
                                        case 4:
                                            response = "invalid input: select different location";
                                            break;
                                        default:
                                            response = maze.printMaze();
                                            name = message[1].charAt(0);
                                            x = Integer.parseInt(message[2]);
                                            y = Integer.parseInt(message[3]);
                                    }
                                } catch (NumberFormatException n) {
                                    response = "incorrect format: spawn <char> <x> <y>";
                                }
                            }
                        } else {
                            response = "invalid command: user has already spawned";
                        }
                    } else if (message[0].equals("despawn")) {
                        response = (despawn()) ? maze.printMaze() : "invalid command: user has not spawned yet";
                    } else if (message[0].equals("move")) {
                        if (message.length != 2 || !(message[1].equals("up") || message[1].equals("down") || message[1].equals("left") || message[1].equals("right"))) {
                            response = "invalid format: move <up, down, left, right>";
                        } else if (name == 0) {
                            response = "invalid command: user has not spawned yet";
                        } else {
                            if (maze.movePlayer(name, x, y, message[1])) {
                                response = maze.printMaze();
                                switch (message[1]) {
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

                    send(write, response);
                }

                System.out.println(users.get(pos) + " disconnected");
                users.set(pos, null);
                despawn();

                write.close();
                read.close();
                client.close();
            } catch (IOException e) {
                System.err.println("Error connecting to client");
            }
        }
    }

    public static void main(String[] args) {
        ServerSocket server = null;
        try {
            server = new ServerSocket(10101);
            server.setReuseAddress(true);
            System.out.println("Starting server");

            maze.generateMaze();
            System.out.println(maze.printMaze());

            while (true) {
                Socket client = server.accept();
                System.out.println("Connected to client " + client.getRemoteSocketAddress());

                int playerPos = 0;
                Boolean expand = true;
                for (int i = 0; i < users.size(); i++) {
                    if (users.get(i) == null) {
                        expand = false;
                        playerPos = i;
                    }
                }
                if (expand) {
                    playerPos = users.size();
                    users.add("Player" + (playerPos + 1));
                } else {
                    users.set(playerPos, "Player" + (playerPos + 1));
                }

                ClientHandler handler = new ClientHandler(client, playerPos);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("Server failed to start");
            System.exit(1);
        } finally {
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