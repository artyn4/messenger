package messenger.server;

import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;
import messenger.exception.InvalidCommandException;
import messenger.exception.UsernameTakenException;
import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;



import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;


public class ChatService {
    public static final String DEFAULT_ROOM = "general";
    public static final int MAX_MESSAGE_LENGTH = 500;

    private final UserDao userDao;
    private final RoomDao roomDao;
    private final MessageDao messageDao;
    private final CommandParser parser = new CommandParser();


    private final ConcurrentHashMap<String, Recipient> onlineUsers = new ConcurrentHashMap<>();


    private final ConcurrentHashMap<String, Set<String>> roomMembers = new ConcurrentHashMap<>();

    public ChatService(UserDao userDao, RoomDao roomDao, MessageDao messageDao) {
        this.userDao = userDao;
        this.roomDao = roomDao;
        this.messageDao = messageDao;
        roomDao.createIfAbsent(DEFAULT_ROOM);
        roomMembers.putIfAbsent(DEFAULT_ROOM, ConcurrentHashMap.newKeySet());
    }

    \

    public String handleLine(Recipient session, String line) {
        try {

            
            Command cmd = parser.parse(line);
            return execute(session, cmd);
        } catch (InvalidCommandException | UsernameTakenException e) {
            return "err " + e.getMessage();
        } catch (Exception e) {
            return "err Internal server error";
        }
    }

    

    public String execute(Recipient session, Command cmd) {
        if (cmd instanceof Command.Quit) {
            disconnect(session);
            return "bye";
        }



        if (cmd instanceof Command.Register r) {
            validateUsername(r.username());
            if (r.password().length() < 4 || r.password().length() > 100) {
                return "password must be 4...100 characters";

                
            }
            User created = userDao.create(r.username(), hashPassword(r.password()));
            return "OK registered user " + created.getUsername();
        }

        

        if (cmd instanceof Command.Login l) {
            if (session.isAuthenticated()) {
                return "already logged in as " + session.getUsername();

                
            }
            Optional<User> opt = userDao.findByUsername(l.username());
            if (opt.isEmpty() || !opt.get().getPassword().equals(hashPassword(l.password()))) {
                return "invalid username or password";
            }


            
            User user = opt.get();
            String key = user.getUsername().toLowerCase(Locale.ROOT);
            if (onlineUsers.containsKey(key)) {
                return "user already logged in";
            }


            
            session.setUserId(user.getId());
            session.setUsername(user.getUsername());
            onlineUsers.put(key, session);

            

            Room general = roomDao.createIfAbsent(DEFAULT_ROOM);
            roomMembers.computeIfAbsent(general.getName(), k -> ConcurrentHashMap.newKeySet())
                    .add(user.getUsername());
            session.setCurrentRoom(general.getName());

            

            broadcastRoom(general.getName(), "[" + general.getName() + "] * " + user.getUsername() + " joined", session);
            return "Logged in as " + user.getUsername() + " (room: " + general.getName() + ")";
        }

        if (!session.isAuthenticated()) {
            return "Please login or register first";
        }

        return switch (cmd) {
            case Command.Register ignored -> "err Already connected";
            case Command.Login ignored -> "err Already logged in";
                
            case Command.Quit ignored -> "bye!";
            case Command.Join j -> handleJoin(session, j.room());
            case Command.Leave l -> handleLeave(session, l.room());
            case Command.Rooms ignored -> handleRooms();
            case Command.Who ignored -> handleWho(session);
            case Command.Msg m -> handleMsg(session, m.text());
            case Command.Pm pm -> handlePm(session, pm.targetUser(), pm.text());
            case Command.History h -> handleHistory(session, h.target(), h.limit());
                
        };
        
    }

    private String handleJoin(Recipient session, String rawRoom) {
        String roomName = rawRoom.toLowerCase(Locale.ROOT);

        
        if (!roomName.matches("[a-z0-9_]{2,30}")) {
            
            return "ERR Room name must be 2-30 lowercase letters/digits/underscores";
        }

        
        Room room = roomDao.createIfAbsent(roomName);
        roomMembers.computeIfAbsent(room.getName(), k -> ConcurrentHashMap.newKeySet())
                .add(session.getUsername());
        
        session.setCurrentRoom(room.getName());
        
        broadcastRoom(room.getName(), "[" + room.getName() + "] * " + session.getUsername() + " joined", session);
        return "OK Joined #" + room.getName();
    }

    private String handleLeave(Recipient session, String rawRoom) {
        String targetRoom = rawRoom != null ? rawRoom.toLowerCase(Locale.ROOT) : session.getCurrentRoom();
        if (targetRoom == null) {
            return "err Not in any room";
            
        }
        if (DEFAULT_ROOM.equals(targetRoom)) {
            
            return "cannot leave #general";
        }
        Set<String> members = roomMembers.get(targetRoom);
        if (members != null) {
            members.remove(session.getUsername());
        }
        broadcastRoom(targetRoom, "[" + targetRoom + "] * " + session.getUsername() + " left", session);

        if (targetRoom.equals(session.getCurrentRoom())) {
            roomMembers.computeIfAbsent(DEFAULT_ROOM, k -> ConcurrentHashMap.newKeySet())
                    .add(session.getUsername());
            session.setCurrentRoom(DEFAULT_ROOM);
        }
        return "OK Left #" + targetRoom + " (current: #" + session.getCurrentRoom() + ")";
    }


    
    private String handleRooms() {
        List<Room> rooms = roomDao.findAll();
        if (rooms.isEmpty()) {
            return "OK Rooms: none";
        }
        StringJoiner joiner = new StringJoiner(", ");
        for (Room r : rooms) {
            int count = roomMembers.getOrDefault(r.getName(), Set.of()).size();
            joiner.add("#" + r.getName() + " (" + count + ")");
        }
        return "OK Rooms: " + joiner;
    }

    

    private String handleWho(Recipient session) {
        String room = session.getCurrentRoom();
        if (room != null && roomMembers.containsKey(room)) {
            List<String> names = new ArrayList<>(roomMembers.get(room));
            Collections.sort(names);
            return "OK Users in #" + room + ": " + String.join(", ", names);
        }
        List<String> online = new ArrayList<>();
        for (Recipient r : onlineUsers.values()) {
            if (r.getUsername() != null) {
                online.add(r.getUsername());
            }
        }

        
        Collections.sort(online);
        return "OK Online users: " + String.join(", ", online);
    }

    private String handleMsg(Recipient session, String text) {
        if (text.length() > MAX_MESSAGE_LENGTH) {
            return "ERR Message exceeds " + MAX_MESSAGE_LENGTH + " characters";
        }
        String roomName = session.getCurrentRoom();
        if (roomName == null) {
            return "ERR Join a room first with /join <room>";
        }
        Room room = roomDao.findByName(roomName).orElseGet(() -> roomDao.createIfAbsent(roomName));
        messageDao.saveRoomMessage(session.getUserId(), room.getId(), text);
        broadcastRoom(roomName, "[" + roomName + "] " + session.getUsername() + ": " + text, null);
        return "OK Sent";
    }

    private String handlePm(Recipient session, String targetUsername, String text) {
        if (text.length() > MAX_MESSAGE_LENGTH) {
            return "ERR Message exceeds " + MAX_MESSAGE_LENGTH + " characters";
        }
        Optional<User> targetOpt = userDao.findByUsername(targetUsername);
        if (targetOpt.isEmpty()) {
            return "ERR Unknown user: " + targetUsername;
        }
        User target = targetOpt.get();
        messageDao.savePrivateMessage(session.getUserId(), target.getId(), text);

        Recipient targetSession = onlineUsers.get(target.getUsername().toLowerCase(Locale.ROOT));
        if (targetSession != null) {
            targetSession.send("[PM from " + session.getUsername() + "]: " + text);
        }
        return "OK PM to " + target.getUsername() + " delivered";
    }

    private String handleHistory(Recipient session, String target, int limit) {
        if (target.startsWith("@")) {
            String otherName = target.substring(1);
            Optional<User> otherOpt = userDao.findByUsername(otherName);
            if (otherOpt.isEmpty()) {
                return "ERR Unknown user: " + otherName;
            }


            
            User other = otherOpt.get();
            List<Message> msgs = messageDao.findDirectHistory(session.getUserId(), other.getId(), limit);
            if (msgs.isEmpty()) {
                return "OK No PM history with " + other.getUsername();
            

                

            StringBuilder sb = new StringBuilder("OK PM history with ").append(other.getUsername()).append(":");
            for (Message m : msgs) {
                String senderLabel = (m.getSenderId() == session.getUserId())
                        ? session.getUsername()
                        : other.getUsername();


                

                sb.append("\n  ").append(senderLabel).append(": ").append(m.getText());
            }
            return sb.toString();
        } else {

                
            String roomName = target.startsWith("#") ? target.substring(1) : target;
            roomName = roomName.toLowerCase(Locale.ROOT);
            Optional<Room> roomOpt = roomDao.findByName(roomName);
            if (roomOpt.isEmpty()) {
                return "ERR Unknown room: " + roomName;
            }


                
            Room room = roomOpt.get();
            List<Message> msgs = messageDao.findRecentByRoom(room.getId(), limit);
            if (msgs.isEmpty()) {
                return "OK No messages in #" + room.getName();
            }

                
            Map<Integer, String> idToName = new HashMap<>();
            idToName.put(session.getUserId(), session.getUsername());

            StringBuilder sb = new StringBuilder("OK History #").append(room.getName()).append(":");
            for (Message m : msgs) {

                
                String name = idToName.computeIfAbsent(m.getSenderId(), id ->

                                                       
                        userDao.findById(id).map(User::getUsername).orElse("user#" + id));
                sb.append("\n  [").append(room.getName()).append("] ").append(name).append(": ").append(m.getText());
            }
            return sb.toString();
        }
    }



        
    public void disconnect(Recipient session) {
        if (session.getUsername() != null) {
            String username = session.getUsername();
            onlineUsers.remove(username.toLowerCase(Locale.ROOT), session);
            for (Map.Entry<String, Set<String>> entry : roomMembers.entrySet()) {


                
                if (entry.getValue().remove(username)) {
                    broadcastRoom(entry.getKey(), "[" + entry.getKey() + "] * " + username + " disconnected", session);
                }
            }
        }
    }




        
    private void broadcastRoom(String roomName, String formattedMessage, Recipient exclude) {
        Set<String> members = roomMembers.get(roomName);
        if (members == null) {
            return;
        }


        
        for (String member : members) {
            Recipient r = onlineUsers.get(member.toLowerCase(Locale.ROOT));
            if (r != null && r != exclude) {
                r.send(formattedMessage);
            }
        }
    }


        
    private void validateUsername(String username) {
        if (!username.matches("[a-zA-Z0-9_]{3,30}")) {
            throw new InvalidCommandException("Username must be 3..30 letters, digits, or underscores");
        }
    }



    
    private String hashPassword(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }


            
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
