package messenger.server;

import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;
import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;



import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;



import static org.junit.jupiter.api.Assertions.*;

class ChatServiceTest {
    private FakeUserDao userDao;
    private FakeRoomDao roomDao;
    private FakeMessageDao messageDao;

    private ChatService service;



    @BeforeEach
    void setUp() {
        userDao = new FakeUserDao();
        roomDao = new FakeRoomDao();
        messageDao = new FakeMessageDao();
        service = new ChatService(userDao, roomDao, messageDao);
    }



    private Recipient dummyRecipient() {
        try (ServerSocket ss = new ServerSocket(0)) {
            Socket clientSide = new Socket("localhost", ss.getLocalPort());
            Socket serverSide = ss.accept();
            clientSide.close();


            return new Recipient(serverSide);


        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }



    @Test
    void requiresAuthBeforeRoomActions() {
        Recipient r = dummyRecipient();
        assertTrue(service.handleLine(r, "/who").startsWith("err"));
    }



    @Test
    void registerLoginJoinAndSendMessage() {
        Recipient r = dummyRecipient();
        assertTrue(service.handleLine(r, "/register person2 pass123").startsWith("ok"));
        assertTrue(service.handleLine(r, "/login person2 pass123").startsWith("ok"));
        assertTrue(service.handleLine(r, "/join java").startsWith("ok"));

        assertEquals("ok Sent", service.handleLine(r, "hi room"));

        assertEquals(1, messageDao.saved.size());
    }


    static class FakeUserDao extends UserDao {
        private final AtomicInteger seq = new AtomicInteger(1);
        private final Map<String, User> byName = new HashMap<>();
        private final Map<Integer, User> byId = new HashMap<>();


        FakeUserDao() {
            super(null);
        }



        @Override
        public User create(String username, String passwordHash) {
            User u = new User(seq.getAndIncrement(), username, passwordHash, LocalDateTime.now());
            byName.put(username.toLowerCase(Locale.ROOT), u);
            byId.put(u.getId(), u);
            return u;
        }



        @Override
        public Optional<User> findByUsername(String username) {
            return Optional.ofNullable(byName.get(username.toLowerCase(Locale.ROOT)));
        }




        @Override
        public Optional<User> findById(int id) {
            return Optional.ofNullable(byId.get(id));
        }
    }



    static class FakeRoomDao extends RoomDao {
        private final AtomicInteger seq = new AtomicInteger(1);
        private final Map<String, Room> byName = new LinkedHashMap<>();

        FakeRoomDao() {
            super(null);
            byName.put("general", new Room(seq.getAndIncrement(), "general", LocalDateTime.now()));
        }



        @Override
        public Room createIfAbsent(String name) {
            return byName.computeIfAbsent(name, n -> new Room(seq.getAndIncrement(), n, LocalDateTime.now()));
        }



        @Override
        public Optional<Room> findByName(String name) {
            return Optional.ofNullable(byName.get(name));
        }



        @Override
        public List<Room> findAll() {
            return new ArrayList<>(byName.values());
        }
    }



    static class FakeMessageDao extends MessageDao {
        private final AtomicInteger seq = new AtomicInteger(1);
        private final List<Message> saved = new ArrayList<>();

        FakeMessageDao() {
            super(null);
        }



        @Override
        public Message saveRoomMessage(int senderId, int roomId, String text) {
            Message m = new Message(seq.getAndIncrement(), senderId, roomId, null, text, LocalDateTime.now());
            saved.add(m);
            return m;
        }



        @Override
        public Message savePrivateMessage(int senderId, int receiverId, String text) {
            Message m = new Message(seq.getAndIncrement(), senderId, null, receiverId, text, LocalDateTime.now());
            saved.add(m);
            return m;
        }




        @Override
        public List<Message> findRecentByRoom(int roomId, int limit) {
            return saved.stream()
                    .filter(m -> Objects.equals(m.getRoomId(), roomId))
                    .limit(limit)
                    .toList();
        }



        @Override
        public List<Message> findDirectHistory(int userA, int userB, int limit) {
            return saved.stream()
                    .filter(m -> m.getRoomId() == null)
                    .limit(limit)
                    .toList();



        }
    }
}