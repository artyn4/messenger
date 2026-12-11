package messenger.server;

import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;
import messenger.model.Room;
import messenger.model.User;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable, Recipient {
    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private final ChatService chat;
    private final UserDao users;
    private final RoomDao rooms;
    private final MessageDao messages;

    private User user;
    private Room currentRoom;

    public ClientHandler(Socket socket,
                         ChatService chat,
                         UserDao users,
                         RoomDao rooms,
                         MessageDao messages) throws IOException {
        this.socket = socket;
        this.chat = chat;
        this.users = users;
        this.rooms = rooms;
        this.messages = messages;
        this.in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(
                new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)),
                true);
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String response = chat.executeLine(this, line);
                if (response != null && !response.isEmpty()) {
                    send(response);
                }
                if ("OK Bye!".equals(response)) {
                    break;
                }
            }
        } catch (IOException ignored) {




        } finally {
            logout();
            closeQuietly();
        }
    }

    @Override
    public synchronized void send(String line) {
        if (out != null) {
            out.println(line);
        }
    }




    @Override
    public String getUsername() {
        return user != null ? user.getUsername() : null;
    }

    @Override
    public String getCurrentRoom() {
        return currentRoom != null ? currentRoom.getName() : null;
    }

    public boolean isAuthenticated() {
        return user != null;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Room getCurrentRoomEntity() {
        return currentRoom;
    }

    public void setCurrentRoom(Room currentRoom) {
        this.currentRoom = currentRoom;
    }

    public void clearSession() {
        this.user = null;
        this.currentRoom = null;
    }





    private void logout() {
        if (user != null) {
            String uname = user.getUsername();
            String roomName = getCurrentRoom();
            chat.removeOnline(uname);
            clearSession();
            if (uname != null && roomName != null) {
                chat.broadcastToRoom(roomName, "INFO " + uname + " left " + roomName, uname);
            }
        }
    }




    private void closeQuietly() {
        try {
            in.close();
        } catch (IOException ignored) {
        }
        out.close();
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }
}