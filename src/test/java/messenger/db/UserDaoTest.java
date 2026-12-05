package messenger.db;

import messenger.exception.UsernameTakenException;
import messenger.model.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserDaoTest {
    private static Database db;
    private static UserDao userDao;

    @BeforeAll
    static void setup() {


        db = new Database(
                "jdbc:mysql://localhost:3306/messenger_test?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
                System.getProperty("db.user", "root"),
                System.getProperty("db.password", "admin")
        );


        userDao = new UserDao(db);
    }



    @Test
    void createAndFindUser() {
        String name = "test_" + UUID.randomUUID().toString().substring(0, 8);
        User created = userDao.create(name, "hashed_password");
        assertTrue(created.getId() > 0);
        assertEquals(name, created.getUsername());



        Optional<User> found = userDao.findByUsername(name);
        assertTrue(found.isPresent());
        assertEquals(created.getId(), found.get().getId());
    }

    @Test
    void duplicateUsernameThrows() {
        
        String name = "dup_" + UUID.randomUUID().toString().substring(0, 8);
        userDao.create(name, "hashed_password");

        assertThrows(UsernameTakenException.class, () -> userDao.create(name, "hashed_pw2"));
    }
}