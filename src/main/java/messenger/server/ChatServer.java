package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {
    public static final int DEFAULT_PORT = 5000;




    private final int port;
    private final Database db;
    private final UserDao userDao;
    private final RoomDao roomDao;
    private final MessageDao messageDao;
    private final ChatService chatService;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final Set<Socket> activeSockets = ConcurrentHashMap.newKeySet();
    private volatile boolean running = false;
    private ServerSocket serverSocket;




    public ChatServer(int port, Database db) {
        this.port = port;
        this.db = db;
        this.userDao = new UserDao(db);
        this.roomDao = new RoomDao(db);
        this.messageDao = new MessageDao(db);
        this.chatService = new ChatService(this.userDao, this.roomDao, this.messageDao);
    }

    public ChatServer(int port, ChatService chatService) {
        this.port = port;
        this.db = null;
        this.userDao = new UserDao(null);
        this.roomDao = new RoomDao(null);
        this.messageDao = new MessageDao(null);
        this.chatService = chatService;
    }




    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("Server started on port " + port);




        try {
            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    activeSockets.add(clientSocket);
                    pool.submit(() -> {
                        try {
                            ClientHandler handler = new ClientHandler(
                                    clientSocket, chatService, userDao, roomDao, messageDao);
                            handler.run();
                        } catch (IOException ignored) {
                            closeSocket(clientSocket);
                        } finally {
                            activeSockets.remove(clientSocket);
                        }
                    });



                } catch (IOException e) {
                    if (running) {
                        System.err.println("Accept error: " + e.getMessage());
                    }
                }
            }
        } finally {
            stop();
        }
    }



    public void stop() {
        running = false;
        for (Socket s : activeSockets) {
            closeSocket(s);
        }
        activeSockets.clear();
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        pool.shutdownNow();
    }



    private void closeSocket(Socket socket) {
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }



    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }


        Database db = new Database();
        new ChatServer(port, db).start();
    }
}