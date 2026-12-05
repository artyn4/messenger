package messenger.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ChatService chatService;

    public ClientHandler(Socket socket, ChatService chatService) {
        this.socket = socket;
        this.chatService = chatService;
    }

    @Override
    public void run() {
        Recipient session = null;
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
            session = new Recipient(s);
            session.send("Connected to Messenger. Use /register <user> <pass> or /login <user> <pass>");

            String line;
            while ((line = in.readLine()) != null) {
                String response = chatService.handleLine(session, line);
                session.send(response);
                if ("BYE".equals(response)) {
                    break;
                }
            }
        } catch (IOException ignored) {
            // Client disconnected abruptly
        } finally {
            if (session != null) {
                chatService.disconnect(session);
            }
        }
    }
}