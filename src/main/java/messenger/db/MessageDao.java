package messenger.db;

import messenger.model.Message;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;



public class MessageDao {
    private static final String SELECT_WITH_SENDER =
            "SELECT m.id, m.sender_id, u.username AS sender_name, m.room_id, m.receiver_id, m.text, m.sent_at " +
                    "FROM messages m JOIN users u ON m.sender_id = u.id ";



    private final Database db;

    public MessageDao(Database db) {
        this.db = db;
    }



    public Message saveRoomMessage(int senderId, int roomId, String text) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, room_id, receiver_id, text) VALUES (?, ?, NULL, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, roomId);
            ps.setString(3, text);
            ps.executeUpdate();



            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    Message saved = findById(keys.getInt(1));
                    if (saved != null) {
                        return saved;
                    }
                }
            }
            throw new SQLException("Failed to retrieve saved room message");
        }
    }



    public Message savePrivateMessage(int senderId, int receiverId, String text) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, room_id, receiver_id, text) VALUES (?, NULL, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            ps.setString(3, text);
            ps.executeUpdate();



            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    Message saved = findById(keys.getInt(1));
                    if (saved != null) {
                        return saved;
                    }
                }
            }
            throw new SQLException("Failed to retrieve saved private message");
        }
    }

    public Message findById(int id) throws SQLException {
        if (db == null) {
            return null;
        }



        String sql = SELECT_WITH_SENDER + "WHERE m.id = ?";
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

    public List<Message> findLastInRoom(int roomId, int limit) throws SQLException {
        if (db == null) {
            return List.of();
        }



        String sql = SELECT_WITH_SENDER + "WHERE m.room_id = ? ORDER BY m.id DESC LIMIT ?";
        List<Message> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            Collections.reverse(list);
            return list;
        }
    }

    public List<Message> findRecentByRoom(int roomId, int limit) throws SQLException {
        return findLastInRoom(roomId, limit);
    }

    public List<Message> findDirectHistory(int userA, int userB, int limit) throws SQLException {
        if (db == null) {
            return List.of();
        }
        String sql = SELECT_WITH_SENDER +
                "WHERE m.room_id IS NULL AND ((m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?)) " +
                "ORDER BY m.id DESC LIMIT ?";
        List<Message> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userA);
            ps.setInt(2, userB);
            ps.setInt(3, userB);
            ps.setInt(4, userA);
            ps.setInt(5, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            Collections.reverse(list);
            return list;
        }
    }

    public int count() throws SQLException {
        if (db == null) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM messages";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Message mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("sent_at");
        int roomVal = rs.getInt("room_id");
        Integer roomId = rs.wasNull() ? null : roomVal;
        int recvVal = rs.getInt("receiver_id");
        Integer receiverId = rs.wasNull() ? null : recvVal;

        return new Message(
                rs.getInt("id"),
                rs.getInt("sender_id"),
                rs.getString("sender_name"),
                roomId,
                receiverId,
                rs.getString("text"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}