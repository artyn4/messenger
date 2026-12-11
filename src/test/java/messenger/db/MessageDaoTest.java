package messenger.db;

import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageDaoTest {
    private UserDao userDao;
    private RoomDao roomDao;
    private MessageDao messageDao;







    @BeforeEach
    void setUp() throws Exception {
        Database db = UserDaoTest.testDb();
        userDao = new UserDao(db);
        roomDao = new RoomDao(db);
        messageDao = new MessageDao(db);
        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.execute("DELETE FROM messages");
            st.execute("DELETE FROM users");
            st.execute("DELETE FROM rooms WHERE name <> 'general'");
        }
    }






    @Test
    void saveMessagesAndFindLastInRoomOldestFirst() throws Exception {
        User luka = userDao.register("luka", "1234");
        User nino = userDao.register("nino", "1234");
        Room general = roomDao.findOrCreate("general");
        Room games = roomDao.findOrCreate("games");

        for (int i = 1; i <= 25; i++) {
            messageDao.saveRoomMessage(luka.getId(), general.getId(), "msg-" + i);
        }




        messageDao.saveRoomMessage(nino.getId(), games.getId(), "games-msg");
        Message pm = messageDao.savePrivateMessage(luka.getId(), nino.getId(), "secret-pm");





        assertTrue(pm.getId() > 0);
        assertEquals("luka", pm.getSenderName());
        assertNotNull(pm.getSentAt());





        List<Message> last20 = messageDao.findLastInRoom(general.getId(), 20);
        assertEquals(20, last20.size());
        assertEquals("msg-6", last20.get(0).getText());
        assertEquals("msg-25", last20.get(19).getText());
        assertEquals("luka", last20.get(0).getSenderName());
        assertEquals(27, messageDao.count());
    }
}