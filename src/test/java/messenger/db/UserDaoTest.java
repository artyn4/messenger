package messenger.db;

import messenger.exception.UsernameTakenException;
import messenger.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;





class UserDaoTest {
    private Database db;
    private UserDao userDao;






    @BeforeEach
    void setUp() throws Exception {
        db = testDb();
        userDao = new UserDao(db);
        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.execute("DELETE FROM messages");
            st.execute("DELETE FROM users");
            st.execute("DELETE FROM rooms WHERE name <> 'general'");
        }
    }





    static Database testDb() {
        String url = "jdbc:mysql://localhost:3306/messenger_test?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        String user = System.getProperty("db.user", "root");
        String pass = System.getProperty("db.password", "admin4444");
        return new Database(url, user, pass);
    }






    @Test
    void registerFindAndCheckLogin() throws Exception {
        User created = userDao.register("luka", "1234");
        assertTrue(created.getId() > 0);
        assertEquals("luka", created.getUsername());



        assertThrows(UsernameTakenException.class, () -> userDao.register("luka", "9999"));
        assertNull(userDao.findByUsername("unknown_user"));





        assertNotNull(userDao.checkLogin("luka", "1234"));
        assertNull(userDao.checkLogin("luka", "wrong"));
    }
}