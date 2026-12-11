package messenger.server;

import messenger.exception.InvalidCommandException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {
    private final CommandParser parser = new CommandParser();






    @Test
    void parsesCommandsWithUppercaseNameAndArgs() throws Exception {
        Command reg = parser.parse("REGISTER luka 1234");
        assertEquals("REGISTER", reg.getName());
        assertEquals("luka", reg.getArg(0));
        assertEquals("1234", reg.getArg(1));

        Command log = parser.parse("login luka 1234");
        assertEquals("LOGIN", log.getName());
        assertEquals("luka", log.getArg(0));

        Command msg = parser.parse("MSG hello everyone here");
        assertEquals("MSG", msg.getName());
        assertEquals("hello everyone here", msg.getArg(0));

        Command w = parser.parse("W nino see you in games");
        assertEquals("W", w.getName());
        assertEquals("nino", w.getArg(0));
        assertEquals("see you in games", w.getArg(1));

        Command join = parser.parse("JOIN games");
        assertEquals("JOIN", join.getName());
        assertEquals("games", join.getArg(0));

        assertEquals("HISTORY", parser.parse("HISTORY").getName());
        assertEquals("USERS", parser.parse("USERS").getName());
        assertEquals("ROOMS", parser.parse("ROOMS").getName());
        assertEquals("QUIT", parser.parse("QUIT").getName());
    }





    @Test
    void rejectsEmptyUnknownAndWrongArgCounts() {
        assertThrows(InvalidCommandException.class, () -> parser.parse("   "));
        assertThrows(InvalidCommandException.class, () -> parser.parse("HELLO"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("REGISTER luka"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("REGISTER luka 1234 extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN luka"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("W nino"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("JOIN"));
    }
}