package messenger.db;

import messenger.model.Room;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RoomDaoTest {
    private static RoomDao roomDao;



    @BeforeAll
    static void setup() {
        Database db = new Database(
                "jdbc:mysql://localhost:3306/messenger_test?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
                System.getProperty("db.user", "root"),
                System.getProperty("db.password", "admin4444")
        );

        roomDao = new RoomDao(db);

    }

    @Test
    void generalRoomExistsAndCreateRoomWorks() {
        assertTrue(roomDao.findByName("general").isPresent());

        String name = "room_" + UUID.randomUUID().toString().substring(0, 6);
        Room r1 = roomDao.createIfAbsent(name);
        Room r2 = roomDao.createIfAbsent(name);
        assertEquals(r1.getId(), r2.getId());



        Optional<Room> found = roomDao.findByName(name);
        assertTrue(found.isPresent());
    }
}