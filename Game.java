import java.util.*;
import java.io.*;
import java.net.*;

class Game {
    static String input = "";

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

                while (!text.equals("end")) {
                    message += text + "\n";

                    text = read.readLine();
                }
                
            } catch (IOException e) {
                System.err.println("Error reading from server");
            }

            return message;
        }

        public void run() {
            while (!input.equals("exit")) {
                message = recv();
                if (!message.equals("\n")) System.out.print(message);
            }
        }
    }

    public static void main(String[] args) {
        try (Socket server = new Socket("localhost", 10101)) {
            PrintWriter write = new PrintWriter(server.getOutputStream(), true);
            BufferedReader read = new BufferedReader(new InputStreamReader(server.getInputStream()));

            RecieveHandler handler = new RecieveHandler(read);
            new Thread(handler).start();

            Scanner scan = new Scanner(System.in);

            System.out.println("Connected to server");

            while (!input.equals("exit")) {
                input = scan.nextLine();
                write.println(input);
                write.flush();
            }

            scan.close();
            write.close();
            read.close();
        } catch (IOException e) {
            System.err.println("Error connecting to server");
            System.exit(1);
        }
    }
}