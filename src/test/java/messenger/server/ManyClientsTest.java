package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;




class ManyClientsTest {
    private Database db;
    private MessageDao messageDao;

    @BeforeEach
    void setUp() throws Exception {
        String url = System.getProperty("db.url",
                "jdbc:mysql://localhost:3306/messenger_test?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
        String user = System.getProperty("db.user", "root");
        String pass = System.getProperty("db.password", "admin4444");
        db = new Database(url, user, pass);
        messageDao = new MessageDao(db);
        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.execute("DELETE FROM messages");
            st.execute("DELETE FROM users");
            st.execute("DELETE FROM rooms WHERE name <> 'general'");
        }
    }




    @Test
    void tenClientsSendThousandMessagesConcurrently() throws Exception {
        int port = 5555;
        ChatServer server = new ChatServer(port, db);
        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException ignored) {
            }
        });




        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(300);

        List<Socket> sockets = new ArrayList<>();
        List<PrintWriter> writers = new ArrayList<>();
        List<BufferedReader> readers = new ArrayList<>();

        try {
            for (int i = 0; i < 10; i++) {
                Socket s = new Socket("localhost", port);
                s.setSoTimeout(10000);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(
                        new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8)), true);






                out.println("REGISTER user" + i + " pass1234");
                String registered = in.readLine();
                assertNotNull(registered, "Expected register response for user" + i);
                assertTrue(registered.startsWith("OK "), "Unexpected register response: " + registered);

                out.println("LOGIN user" + i + " pass1234");
                String welcome = in.readLine();
                assertNotNull(welcome, "Expected welcome line for user" + i);
                assertTrue(welcome.startsWith("OK Welcome"), "Unexpected login response: " + welcome);

                sockets.add(s);
                writers.add(out);
                readers.add(in);
            }





            CountDownLatch allReceived = new CountDownLatch(10);
            List<AtomicInteger> msgCounters = new ArrayList<>();

            for (int i = 0; i < 10; i++) {
                AtomicInteger count = new AtomicInteger(0);
                msgCounters.add(count);



                final BufferedReader in = readers.get(i);
                Thread readerThread = new Thread(() -> {
                    try {





                        String line;
                        while ((line = in.readLine()) != null) {
                            if (line.startsWith("MSG ")) {
                                if (count.incrementAndGet() == 1000) {
                                    allReceived.countDown();
                                }
                            }



                        }
                    } catch (IOException ignored) {
                    }
                });



                readerThread.setDaemon(true);
                readerThread.start();
            }





            CountDownLatch startSignal = new CountDownLatch(1);
            List<Thread> senders = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                final int clientIdx = i;



                Thread sender = new Thread(() -> {



                    try {
                        startSignal.await();
                        PrintWriter out = writers.get(clientIdx);


                        for (int m = 0; m < 100; m++) {


                            out.println("MSG msg_" + clientIdx + "_" + m);
                        }
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }




                });
                senders.add(sender);
                sender.start();
            }

            startSignal.countDown();
            for (Thread t : senders) {
                t.join(10000);
            }





            assertTrue(allReceived.await(15, TimeUnit.SECONDS), "Timed out waiting for 1000 MSG lines per client");
            assertEquals(1000, messageDao.count());
            for (int i = 0; i < 10; i++) {
                assertEquals(1000, msgCounters.get(i).get());
            }




        } finally {


            for (Socket s : sockets) {


                try {


                    s.close();


                } catch (IOException ignored) {
                }


            }
            server.stop();
        }
    }
}