import java.util.*;
import java.io.*;
import java.net.*;

class Game {
    static String input = "";
    static Boolean queue = true;
    static Boolean connected = true;

    static class RecieveHandler implements Runnable {
        static BufferedReader read;
        String message;

        public RecieveHandler(BufferedReader r) {
            read = r;
        }

        private static String recv() {
            String message = "";

            try {
                String text = read.readLine();

                while (text != null && !text.equals("end")) {
                    message += text + "\n";

                    text = read.readLine();
                }
            } catch (IOException e) {
                if (connected) System.err.println("Error reading from server");
                System.exit(1);
            }

            return message;
        }

        public void run() {
            while (connected) {
                message = recv();
                if (!message.equals("\n")) System.out.print(message);
                if (queue && message.equals("connected\n")) {
                    queue = false;
                }
            }
        }
    }

    public static void main(String[] args) {
        try (Socket server = new Socket("localhost", 10101)) {
            System.out.println("Connected to server");

            PrintWriter write = new PrintWriter(server.getOutputStream(), true);
            BufferedReader read = new BufferedReader(new InputStreamReader(server.getInputStream()));

            RecieveHandler handler = new RecieveHandler(read);
            new Thread(handler).start();

            Scanner scan = new Scanner(System.in);

            String input = "";

            while (!input.equals("exit")) {
                if (queue) {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException n) {
                        System.err.println("Error waiting in queue");
                        System.exit(1);
                    }
                } else {
                    input = scan.nextLine();
                }

                write.println(input);
                write.flush();
            }

            connected = false;

            scan.close();
            write.close();
            read.close();
        } catch (IOException e) {
            System.err.println("Error connecting to server");
            System.exit(1);
        }
    }
}