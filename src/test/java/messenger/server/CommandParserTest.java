package messenger.server;

import messenger.exception.InvalidCommandException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {
    private final CommandParser parser = new CommandParser();


    @Test
    void parsesPlainMessage() {

        Command cmd = parser.parse("hello everyone");
        assertInstanceOf(Command.Msg.class, cmd);

        assertEquals("hello everyone", ((Command.Msg) cmd).text());
    }


    @Test
    void parsesRegisterAndLogin() {

        Command reg = parser.parse("/register nini tbilisi123");
        assertInstanceOf(Command.Register.class, reg);
        assertEquals("nini", ((Command.Register) reg).username());
        assertEquals("tbilisi123", ((Command.Register) reg).password());


        Command log = parser.parse("/login nini tbilisi123");
        assertInstanceOf(Command.Login.class, log);
        assertEquals("nini", ((Command.Login) log).username());
    }


    @Test

    void parsesJoinLeaveRoomsWhoPmHistoryQuit() {


        assertEquals("java", ((Command.Join) parser.parse("/join java")).room());
        assertNull(((Command.Leave) parser.parse("/leave")).room());

        assertEquals("java", ((Command.Leave) parser.parse("/leave java")).room());
        assertInstanceOf(Command.Rooms.class, parser.parse("/rooms"));


        assertInstanceOf(Command.Who.class, parser.parse("/who"));


        Command.Pm pm = (Command.Pm) parser.parse("/pm person1 hey there");
        assertEquals("person1", pm.targetUser());

        assertEquals("hey there", pm.text());

        Command.History hist = (Command.History) parser.parse("/history general 10");

        assertEquals("general", hist.target());

        assertEquals(10, hist.limit());

        assertInstanceOf(Command.Quit.class, parser.parse("/quit"));
    }



    @Test
    void rejectsInvalidCommands() {
        assertThrows(InvalidCommandException.class, () -> parser.parse("   "));
        assertThrows(InvalidCommandException.class, () -> parser.parse("/unknown"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("/pm person1"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("/history general 0"));
    }
}