package messenger.db;

import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;



import java.util.List;
import java.util.UUID;



import static org.junit.jupiter.api.Assertions.*;



class MessageDaoTest {
    private static UserDao userDao;
    private static RoomDao roomDao;
    private static MessageDao messageDao;

    @BeforeAll
    static void setup() {
        Database db = new Database(
                "jdbc:mysql://localhost:3306/messenger_test?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
                System.getProperty("db.user", "root"),
                System.getProperty("db.password", "admin4444")
        );


        userDao = new UserDao(db);
        roomDao = new RoomDao(db);
        messageDao = new MessageDao(db);
    }


    @Test
    void saveAndLoadRoomAndPrivateMessages() {
        String u1Name = "m1_" + UUID.randomUUID().toString().substring(0, 6);
        String u2Name = "m2_" + UUID.randomUUID().toString().substring(0, 6);
        User u1 = userDao.create(u1Name, "pw");
        User u2 = userDao.create(u2Name, "pw");
        Room general = roomDao.createIfAbsent("general");

        messageDao.saveRoomMessage(u1.getId(), general.getId(), "hello room");
        messageDao.savePrivateMessage(u1.getId(), u2.getId(), "hello pm");

        List<Message> roomMsgs = messageDao.findRecentByRoom(general.getId(), 10);
        assertFalse(roomMsgs.isEmpty());

        List<Message> pmMsgs = messageDao.findDirectHistory(u1.getId(), u2.getId(), 10);
        assertEquals(1, pmMsgs.size());
        assertEquals("hello pm", pmMsgs.get(0).getText());
    }
}