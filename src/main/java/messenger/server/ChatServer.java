package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {
    public static final int DEFAULT_PORT = 5555;

    private final int port;
    private final ChatService chatService;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public ChatServer(int port, ChatService chatService) {
        this.port = port;
        this.chatService = chatService;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("ChatServer listening on port " + port);

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                pool.submit(new ClientHandler(clientSocket, chatService));
            } catch (IOException e) {
                if (running) {
                    System.err.println("Accept error: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        pool.shutdownNow();
    }

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        Database db = new Database();
        ChatService service = new ChatService(
                new UserDao(db),
                new RoomDao(db),
                new MessageDao(db)
        );
        new ChatServer(port, service).start();
    }
}