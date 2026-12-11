package messenger.client;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;



public class ChatClient {
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5000;



    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        AtomicBoolean active = new AtomicBoolean(true);



        Socket socket;
        try {
            socket = new Socket(host, port);
            System.out.println("Connected to " + host + ":" + port);
        } catch (IOException e) {
            System.out.println("Cannot connect to " + host + ":" + port + ". Is the server running?");
            return;
        }

        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8)),
                     true);
             BufferedReader console = new BufferedReader(
                     new InputStreamReader(System.in, StandardCharsets.UTF_8))) {

            Thread listenerThread = new Thread(
                    new ServerListener(in, active::get, System.out::println, () -> {
                        if (active.getAndSet(false)) {
                            System.out.println("Disconnected from server.");
                        }
                    }),



                    "server-listener");
            listenerThread.setDaemon(true);
            listenerThread.start();




            String input;
            while (active.get() && (input = console.readLine()) != null) {
                out.println(input);
                if ("QUIT".equalsIgnoreCase(input.trim()) || "/quit".equalsIgnoreCase(input.trim())) {
                    active.set(false);
                    break;
                }
            }


        } catch (IOException e) {
            if (active.getAndSet(false)) {
                System.out.println("Disconnected from server.");
            }



        } finally {
            active.set(false);
            try {
                if (!socket.isClosed()) {
                    socket.close();
                }


            } catch (IOException ignored) {
            }
        }
    }
}