package messenger.server;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChatServiceTest {

    static class FakeRecipient implements Recipient {
        private final String username;
        private final String room;
        private final List<String> received = new ArrayList<>();

        FakeRecipient(String username, String room) {
            this.username = username;
            this.room = room;
        }

        @Override
        public String getUsername() {
            return username;
        }

        @Override
        public String getCurrentRoom() {
            return room;
        }

        @Override
        public void send(String line) {
            received.add(line);
        }
    }






    @Test
    void addOnlineDuplicateReturnsFalseAndOnlineUsersReturnsCopySorted() {
        ChatService service = new ChatService(null, null, null);
        Recipient r2 = new FakeRecipient("nino", "games");
        Recipient r1 = new FakeRecipient("gio", "general");
        Recipient dup = new FakeRecipient("GIO", "general");

        assertTrue(service.addOnline(r2));
        assertTrue(service.addOnline(r1));
        assertFalse(service.addOnline(dup));
        assertTrue(service.isOnline("gio"));

        List<String> list = service.onlineUsers();
        assertEquals(List.of("gio (general)", "nino (games)"), list);

        list.clear();
        assertEquals(2, service.onlineUsers().size());
    }







    @Test
    void broadcastSkipsExceptUsernameAndOnlyTargetsRoom() {
        ChatService service = new ChatService(null, null, null);
        FakeRecipient luka = new FakeRecipient("luka", "general");
        FakeRecipient gio = new FakeRecipient("gio", "general");
        FakeRecipient nino = new FakeRecipient("nino", "games");

        service.addOnline(luka);
        service.addOnline(gio);
        service.addOnline(nino);






        service.broadcastToRoom("general", "INFO luka joined general", "luka");

        assertTrue(luka.received.isEmpty());
        assertEquals(List.of("INFO luka joined general"), gio.received);
        assertTrue(nino.received.isEmpty());
        assertEquals(2, service.countInRoom("general"));
    }





    @Test
    void sendPrivateReturnsFalseWhenOffline() {
        ChatService service = new ChatService(null, null, null);
        assertFalse(service.sendPrivate("nino", "PRIVATE [14:07] luka: hi"));

        FakeRecipient nino = new FakeRecipient("nino", "general");
        service.addOnline(nino);
        assertTrue(service.sendPrivate("nino", "PRIVATE [14:07] luka: hi"));
        assertEquals(List.of("PRIVATE [14:07] luka: hi"), nino.received);
    }
}