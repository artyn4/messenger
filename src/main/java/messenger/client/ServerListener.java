package messenger.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.function.BooleanSupplier;

public class ServerListener implements Runnable {
    private final BufferedReader in;
    private final BooleanSupplier activeCheck;

    public ServerListener(BufferedReader in, BooleanSupplier activeCheck) {
        this.in = in;
        this.activeCheck = activeCheck;
    }

    @Override
    public void run() {
        try {
            String line;
            while (activeCheck.getAsBoolean() && (line = in.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException ignored) {
            // Connection closed
        }
    }
}