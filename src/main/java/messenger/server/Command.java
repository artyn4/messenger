package messenger.server;

import java.util.List;

public sealed interface Command {
    String getName();

    List<String> getArgs();

    default String getArg(int index) {
        List<String> args = getArgs();
        if (index < 0 || index >= args.size()) {
            return null;
        }
        return args.get(index);
    }

    record Register(String username, String password) implements Command {
        @Override
        public String getName() {
            return "REGISTER";
        }

        @Override
        public List<String> getArgs() {
            return List.of(username, password);
        }
    }

    record Login(String username, String password) implements Command {
        @Override
        public String getName() {
            return "LOGIN";
        }

        @Override
        public List<String> getArgs() {
            return List.of(username, password);
        }
    }

    record Join(String room) implements Command {
        @Override
        public String getName() {
            return "JOIN";
        }

        @Override
        public List<String> getArgs() {
            return List.of(room);
        }
    }

    record Leave(String room) implements Command {
        @Override
        public String getName() {
            return "LEAVE";
        }

        @Override
        public List<String> getArgs() {
            return room == null ? List.of() : List.of(room);
        }
    }

    record Rooms() implements Command {
        @Override
        public String getName() {
            return "ROOMS";
        }

        @Override
        public List<String> getArgs() {
            return List.of();
        }
    }

    record Who() implements Command {
        @Override
        public String getName() {
            return "USERS";
        }

        @Override
        public List<String> getArgs() {
            return List.of();
        }
    }

    record Msg(String text) implements Command {
        @Override
        public String getName() {
            return "MSG";
        }

        @Override
        public List<String> getArgs() {
            return List.of(text);
        }
    }

    record Pm(String targetUser, String text) implements Command {
        @Override
        public String getName() {
            return "W";
        }

        @Override
        public List<String> getArgs() {
            return List.of(targetUser, text);
        }
    }

    record History(String target, int limit) implements Command {
        @Override
        public String getName() {
            return "HISTORY";
        }

        @Override
        public List<String> getArgs() {
            return target == null
                    ? List.of(String.valueOf(limit))
                    : List.of(target, String.valueOf(limit));
        }
    }

    record Quit() implements Command {
        @Override
        public String getName() {
            return "QUIT";
        }

        @Override
        public List<String> getArgs() {
            return List.of();
        }
    }
}