//Owner: Ewan Hurley
//Created Nov 12, 2026
//Updated Dec 27, 2026

import java.util.*;
import java.io.*;
import java.net.*;

class Game {
    private static Boolean queue = true;
    private static Boolean connected = true;

    //passively handles input from server
    static class RecieveHandler implements Runnable {
        static BufferedReader read;
        String message;

        //constructor
        //BufferedReader r - the BufferedReader for input
        public RecieveHandler(BufferedReader r) {
            read = r;
        }

        //translates recieved data
        //return String - the formatted data
        private static String recv() {
            String message = "";

            try {
                message = read.readLine(); //reads a line of data from the server
                if (message != null) {
                    message = message.replace(';', '\n');
                } else {
                    message = "";
                }
            } catch (IOException e) { //handles server disconnect
                if (connected) System.err.println("Error reading from server");
                System.exit(1);
            }

            return message + "\n";
        }

        //automatically runs upon creation
        public void run() {
            String message;

            while (connected) { //loops until disconnect
                message = recv(); //reads from the server

                if (queue && message.equals("connected\n")) { //exits the queue
                    queue = false;
                    continue;
                }

                if (!message.equals("\n")) System.out.print(message); //prints non-empty messages
            }
        }
    }

    public static void main(String[] args) {
        try (Socket server = new Socket("localhost", 10101)) { //connects to the server on port 10101 (temporary)
            System.out.println("Connected to server");

            //creates I/O objects
            PrintWriter write = new PrintWriter(server.getOutputStream(), true);
            BufferedReader read = new BufferedReader(new InputStreamReader(server.getInputStream()));

            //creates a thread to handle input
            RecieveHandler handler = new RecieveHandler(read);
            new Thread(handler).start();

            Scanner scan = new Scanner(System.in); //create a scanner for user input

            String input = "";

            while (!input.equals("exit")) { //loops until the user exits
                if (queue) { //sleeps for 100 ms if in queue
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        System.err.println("Error waiting in queue");
                        System.exit(1);
                    }
                } else { //accepts user input if out of queue
                    try {
                        input = scan.nextLine();
                    } catch (NoSuchElementException n) {
                        break;
                    }
                }

                write.println(input); //write the input to the server and flush the buffer
                write.flush();
            }

            connected = false;

            //close scanner and I/O objects
            scan.close();
            write.close();
            read.close();
        } catch (IOException e) { //handles unexpected disconnects
            System.err.println("Error connecting to server");
            System.exit(1);
        }
    }
}