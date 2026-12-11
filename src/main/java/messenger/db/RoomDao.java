package messenger.db;

import messenger.model.Room;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoomDao {
    private final Database db;

    public RoomDao(Database db) {
        this.db = db;
    }

    public Room findByName(String name) throws SQLException {
        if (db == null || name == null) {
            return null;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        String sql = "SELECT id, name, created_at FROM rooms WHERE name = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    public Room create(String name) throws SQLException {
        if (db == null) {
            throw new IllegalStateException("Database not configured");
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        String sql = "INSERT INTO rooms (name) VALUES (?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, normalized);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    Room created = findById(keys.getInt(1));
                    if (created != null) {
                        return created;
                    }
                }
            }




            Room fallback = findByName(normalized);
            if (fallback != null) {
                return fallback;
            }
            throw new SQLException("Failed to create room: " + normalized);
        }
    }





    public Room findOrCreate(String name) throws SQLException {
        String normalized = name.toLowerCase(Locale.ROOT);
        Room existing = findByName(normalized);
        if (existing != null) {
            return existing;
        }



        try {
            return create(normalized);
        } catch (SQLIntegrityConstraintViolationException e) {
            Room raceWinner = findByName(normalized);
            if (raceWinner != null) {
                return raceWinner;
            }
            throw e;
        }
    }





    public Room createIfAbsent(String name) {
        try {
            return findOrCreate(name);
        } catch (SQLException e) {
            throw new RuntimeException("Error creating room: " + name, e);
        }
    }




    public Room findById(int id) throws SQLException {
        if (db == null) {
            return null;
        }




        String sql = "SELECT id, name, created_at FROM rooms WHERE id = ?";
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

    public List<Room> findAll() throws SQLException {
        if (db == null) {
            return List.of();
        }




        String sql = "SELECT id, name, created_at FROM rooms ORDER BY name ASC";
        List<Room> rooms = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rooms.add(mapRow(rs));
            }
            return rooms;
        }
    }






    private Room mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new Room(
                rs.getInt("id"),
                rs.getString("name"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}