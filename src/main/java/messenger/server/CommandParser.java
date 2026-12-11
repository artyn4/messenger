package messenger.server;

import messenger.exception.InvalidCommandException;

import java.util.Locale;

public class CommandParser {
    public static final int DEFAULT_HISTORY_LIMIT = 20;
    public static final int MAX_HISTORY_LIMIT = 100;




    public Command parse(String line) throws InvalidCommandException {
        if (line == null) {
            throw new InvalidCommandException("Empty command");
        }




        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidCommandException("Empty command");
        }




        String normalized = trimmed.startsWith("/") ? trimmed.substring(1).trim() : trimmed;
        if (normalized.isEmpty()) {
            throw new InvalidCommandException("Empty command");
        }




        String[] firstSplit = normalized.split("\s+", 2);
        String verb = firstSplit[0].toUpperCase(Locale.ROOT);
        String rest = firstSplit.length > 1 ? firstSplit[1].trim() : "";




        return switch (verb) {
            case "REGISTER" -> parseRegister(rest);
            case "LOGIN" -> parseLogin(rest);
            case "MSG" -> parseMsg(rest);
            case "HISTORY" -> parseHistory(rest);
            case "USERS", "WHO" -> parseZeroArgs(rest, "USERS", new Command.Who());
            case "QUIT" -> parseZeroArgs(rest, "QUIT", new Command.Quit());
            case "JOIN" -> parseJoin(rest);
            case "ROOMS" -> parseZeroArgs(rest, "ROOMS", new Command.Rooms());
            case "W", "PM" -> parseWhisper(rest);
            default -> throw new InvalidCommandException("Unknown command: " + firstSplit[0]);
        };
    }




    private Command parseZeroArgs(String rest, String cmdName, Command cmd) throws InvalidCommandException {
        if (!rest.isEmpty()) {
            throw new InvalidCommandException("Usage: " + cmdName);
        }
        return cmd;
    }




    private Command parseRegister(String rest) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException("Usage: REGISTER <username> <password>");
        }
        String[] parts = rest.split("\s+");
        if (parts.length != 2) {
            throw new InvalidCommandException("Usage: REGISTER <username> <password>");
        }
        return new Command.Register(parts[0], parts[1]);
    }




    private Command parseLogin(String rest) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException("Usage: LOGIN <username> <password>");
        }
        String[] parts = rest.split("\s+");
        if (parts.length != 2) {
            throw new InvalidCommandException("Usage: LOGIN <username> <password>");
        }
        return new Command.Login(parts[0], parts[1]);
    }




    private Command parseMsg(String rest) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException("Usage: MSG <text>");
        }
        return new Command.Msg(rest);
    }





    private Command parseJoin(String rest) throws InvalidCommandException {
        if (rest.isEmpty() || rest.contains(" ")) {
            throw new InvalidCommandException("Usage: JOIN <room>");
        }
        return new Command.Join(rest);
    }






    private Command parseWhisper(String rest) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException("Usage: W <username> <text>");
        }


        String[] parts = rest.split("\s+", 2);
        if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw new InvalidCommandException("Usage: W <username> <text>");


        }
        return new Command.Pm(parts[0], parts[1]);
    }





    private Command parseHistory(String rest) throws InvalidCommandException {
        if (rest.isEmpty()) {
            return new Command.History(null, DEFAULT_HISTORY_LIMIT);
        }



        String[] parts = rest.split("\s+");
        if (parts.length == 1) {
            try {



                int lim = Integer.parseInt(parts[0]);
                validateLimit(lim);
                return new Command.History(null, lim);
            } catch (NumberFormatException e) {



                return new Command.History(parts[0], DEFAULT_HISTORY_LIMIT);
            }
        }





        if (parts.length == 2) {
            try {
                int lim = Integer.parseInt(parts[1]);
                validateLimit(lim);




                return new Command.History(parts[0], lim);
            } catch (NumberFormatException e) {



                throw new InvalidCommandException("Usage: HISTORY [room] [limit]");



            }
        }



        throw new InvalidCommandException("Usage: HISTORY [room] [limit]");
    }



    private void validateLimit(int limit) throws InvalidCommandException {



        if (limit <= 0 || limit > MAX_HISTORY_LIMIT) {


            throw new InvalidCommandException("Limit must be between 1 and " + MAX_HISTORY_LIMIT);
        }
    }
}