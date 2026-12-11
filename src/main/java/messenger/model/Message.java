package messenger.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Message {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private int id;
    private int senderId;
    private String senderName;
    private Integer roomId;
    private Integer receiverId;
    private String text;
    private LocalDateTime sentAt;

    public Message() {
    }

    public Message(int id, int senderId, Integer roomId, Integer receiverId, String text, LocalDateTime sentAt) {
        this(id, senderId, null, roomId, receiverId, text, sentAt);
    }

    public Message(int id,
                   int senderId,
                   String senderName,
                   Integer roomId,
                   Integer receiverId,
                   String text,
                   LocalDateTime sentAt) {
        this.id = id;
        this.senderId = senderId;
        this.senderName = senderName;
        this.roomId = roomId;
        this.receiverId = receiverId;
        this.text = text;
        this.sentAt = sentAt;
    }




    public int getId() {
        return id;
    }




    public void setId(int id) {
        this.id = id;
    }

    public int getSenderId() {
        return senderId;
    }




    public void setSenderId(int senderId) {
        this.senderId = senderId;
    }




    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public Integer getRoomId() {
        return roomId;
    }

    public void setRoomId(Integer roomId) {
        this.roomId = roomId;
    }

    public Integer getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Integer receiverId) {
        this.receiverId = receiverId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public boolean isPrivate() {
        return receiverId != null;
    }



    public String format() {
        String timeStr = sentAt != null ? sentAt.format(TIME_FMT) : "00:00";
        String author = (senderName != null && !senderName.isBlank()) ? senderName : ("user#" + senderId);
        return "[" + timeStr + "] " + author + ": " + text;
    }
}