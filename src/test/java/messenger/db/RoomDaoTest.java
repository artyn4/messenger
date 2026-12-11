package messenger.db;

import messenger.model.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;




class RoomDaoTest {
    private RoomDao roomDao;






    @BeforeEach
    void setUp() throws Exception {
        Database db = UserDaoTest.testDb();
        roomDao = new RoomDao(db);
        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.execute("DELETE FROM messages");
            st.execute("DELETE FROM users");
            st.execute("DELETE FROM rooms WHERE name <> 'general'");
        }
    }







    @Test
    void generalExistsFindOrCreateAndFindAllSorted() throws Exception {
        assertNotNull(roomDao.findByName("general"));





        Room r1 = roomDao.findOrCreate("homework");
        Room r2 = roomDao.findOrCreate("homework");
        assertEquals(r1.getId(), r2.getId());





        roomDao.findOrCreate("games");
        List<Room> all = roomDao.findAll();
        assertEquals(List.of("games", "general", "homework"), all.stream().map(Room::getName).toList());
    }
}