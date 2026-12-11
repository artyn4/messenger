package messenger.db;

import messenger.exception.UsernameTakenException;
import messenger.model.User;

import java.sql.*;
import java.util.Optional;






public class UserDao {
    private final Database db;

    public UserDao(Database db) {
        this.db = db;
    }





    public User register(String username, String password) throws SQLException, UsernameTakenException {
        if (db == null) {
            throw new IllegalStateException("Database not configured");
        }
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ps.executeUpdate();





            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    User created = findById(keys.getInt(1));
                    if (created != null) {
                        return created;
                    }
                }
            }



            throw new SQLException("Failed to retrieve generated user id");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new UsernameTakenException(username);
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) || e.getErrorCode() == 1062) {
                throw new UsernameTakenException(username);
            }
            throw e;
        }
    }






    public User create(String username, String password) {
        try {
            return register(username, password);
        } catch (UsernameTakenException e) {
            throw new RuntimeException(e.getMessage(), e);
        } catch (SQLException e) {
            throw new RuntimeException("Error creating user", e);
        }
    }






    public User findByUsername(String username) throws SQLException {
        if (db == null) {
            return null;
        }
        String sql = "SELECT id, username, password, created_at FROM users WHERE username = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }






    public Optional<User> findOptionalByUsername(String username) throws SQLException {
        return Optional.ofNullable(findByUsername(username));
    }

    public User findById(int id) throws SQLException {
        if (db == null) {
            return null;
        }
        String sql = "SELECT id, username, password, created_at FROM users WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }





    public User checkLogin(String username, String password) throws SQLException {
        User found = findByUsername(username);
        if (found == null) {
            return null;
        }
        if (password != null && password.equals(found.getPassword())) {
            return found;
        }
        return null;
    }






    private User mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}