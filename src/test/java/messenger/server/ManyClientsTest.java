package messenger.server;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;


import static org.junit.jupiter.api.Assertions.*;



class ManyClientsTest {
    @Test


    void multipleConcurrentClientsCanConnectAndRegister() throws Exception {
        int port = 15555;


        ChatService service = new ChatService(

                new ChatServiceTest.FakeUserDao() {},
                new ChatServiceTest.FakeRoomDao() {},
                new ChatServiceTest.FakeMessageDao() {}
        );
        ChatServer server = new ChatServer(port, service);

        ExecutorService serverExec = Executors.newSingleThreadExecutor();

        serverExec.submit(() -> {


            try {
                server.start();
            } catch (IOException ignored) {
            }
        });

        Thread.sleep(200);

        int clientsCount = 5;

        ExecutorService clientPool = Executors.newFixedThreadPool(clientsCount);


        Callable<String> task = () -> {


            try (Socket s = new Socket("localhost", port);
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(
                         new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8)),
                         true)) {



                String welcome = in.readLine();
                assertNotNull(welcome);

                String name = "u_" + Thread.currentThread().threadId();
                out.println("/register " + name + " pass123");
                String regResp = in.readLine();
                out.println("/quit");
                return regResp;

            }
        };



        for (int i = 0; i < clientsCount; i++) {
            Future<String> f = clientPool.submit(task);
            String resp = f.get(5, TimeUnit.SECONDS);

            assertTrue(resp.startsWith("ok"), "expected ok, got: " + resp);
        }



        clientPool.shutdown();
        server.stop();
        serverExec.shutdownNow();
    }
}