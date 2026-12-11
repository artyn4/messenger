package messenger.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import messenger.client.ServerListener;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public class PinkChatApp extends Application {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 5000;
    private static final String BACKGROUND_RESOURCE = "/images/iaponia.jpeg";
    private static final String THREAD_BACKGROUND_RESOURCE = "/images/letters.jpeg";

    private Socket socket;
    private PrintWriter out;
    private final AtomicBoolean connected = new AtomicBoolean(false);

    private Label statusBadge;
    private Label roomBadge;
    private TextArea threadLog;

    private TextField hostField;
    private TextField portField;
    private TextField userField;
    private PasswordField passField;
    private TextField roomField;
    private TextField whisperTargetField;
    private TextField messageInput;

    @Override
    public void start(Stage stage) {
        StackPane root = new StackPane();
        root.setPrefSize(1040, 680);
        root.setMinSize(780, 520);
        root.setStyle("-fx-background-color: #ffd6ea;");

        ImageView bgView = createBlurredBackgroundView(BACKGROUND_RESOURCE, 16);
        bgView.fitWidthProperty().bind(root.widthProperty());
        bgView.fitHeightProperty().bind(root.heightProperty());

        Region sakuraTint = new Region();
        sakuraTint.setStyle("-fx-background-color: rgba(255, 192, 224, 0.25);");

        BorderPane shell = new BorderPane();
        shell.setPadding(new Insets(14));
        shell.setStyle("-fx-background-color: transparent;");
        shell.setTop(buildTopBar());

        VBox leftSidebar = buildSidebar();
        shell.setLeft(leftSidebar);
        BorderPane.setMargin(leftSidebar, new Insets(10, 12, 0, 0));

        VBox centerPanel = buildThreadPanel();
        shell.setCenter(centerPanel);
        BorderPane.setMargin(centerPanel, new Insets(10, 0, 0, 0));

        root.getChildren().addAll(bgView, sakuraTint, shell);

        Scene scene = new Scene(root, 1040, 680);
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        stage.setTitle("桜フォーラム • New Messenger");
        stage.setMinWidth(820);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> disconnectClient(false));
        stage.show();

        appendLine("INFO 桜チャットへようこそ. Connect to port 5000, then REGISTER or LOGIN.");
    }




    private ImageView createBlurredBackgroundView(String resourcePath, double blurRadius) {
        ImageView view = new ImageView();
        view.setManaged(false);
        try (InputStream imgStream = getClass().getResourceAsStream(resourcePath)) {
            if (imgStream != null) {
                Image img = new Image(imgStream);
                if (!img.isError()) {
                    view.setImage(img);
                }
            }

        } catch (IOException ignored) {
        }

        view.setPreserveRatio(false);
        view.setSmooth(true);
        view.setEffect(new GaussianBlur(blurRadius));
        return view;



    }








    private HBox buildTopBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 16, 10, 16));
        bar.setStyle(
                "-fx-background-color: rgba(255, 240, 248, 0.78);" +
                        "-fx-border-color: #f472b6;" +
                        "-fx-border-width: 1.5;" +
                        "-fx-border-radius: 10;" +
                        "-fx-background-radius: 10;"
        );

        Label jpTitle = new Label("桜チャット • 【旧式掲示板】");
        jpTitle.setFont(Font.font("Hiragino Sans", FontWeight.BOLD, 15));
        jpTitle.setStyle("-fx-text-fill: #831843;");

        Label subTag = new Label("New Messaging App");
        subTag.setFont(Font.font("Monospaced", FontWeight.BOLD, 11));
        subTag.setStyle("-fx-text-fill: #be185d;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);


        roomBadge = new Label("ROOM: general");
        roomBadge.setFont(Font.font("Monospaced", FontWeight.BOLD, 12));
        roomBadge.setStyle("-fx-text-fill: #9d174d;");

        statusBadge = new Label("OFFLINE");
        statusBadge.setFont(Font.font("Monospaced", FontWeight.BOLD, 12));
        statusBadge.setStyle("-fx-text-fill: #be185d;");

        bar.getChildren().addAll(jpTitle, subTag, spacer, roomBadge, statusBadge);
        return bar;
    }

    private VBox buildSidebar() {
        VBox box = new VBox(8);
        box.setPrefWidth(275);
        box.setMinWidth(275);
        box.setMaxWidth(275);
        box.setPadding(new Insets(12));
        box.setStyle(
                "-fx-background-color: rgba(255, 240, 248, 0.78);" +
                        "-fx-border-color: #f472b6;" +
                        "-fx-border-width: 1.5;" +
                        "-fx-border-radius: 10;" +
                        "-fx-background-radius: 10;"
        );

        hostField = new TextField(DEFAULT_HOST);
        portField = new TextField(String.valueOf(DEFAULT_PORT));
        portField.setPrefWidth(76);
        HBox hostPortRow = new HBox(6, hostField, portField);
        HBox.setHgrow(hostField, Priority.ALWAYS);

        Button connectBtn = actionButton("Connect", "#ec4899", "#ffffff");
        connectBtn.setOnAction(e -> connectToServer());
        Button disconnectBtn = actionButton("Disconnect", "#fbcfe8", "#831843");
        disconnectBtn.setOnAction(e -> sendCommand("QUIT"));
        HBox connBtns = new HBox(6, connectBtn, disconnectBtn);
        HBox.setHgrow(connectBtn, Priority.ALWAYS);
        HBox.setHgrow(disconnectBtn, Priority.ALWAYS);



        userField = new TextField();
        userField.setPromptText("Username");
        passField = new PasswordField();
        passField.setPromptText("Password");




        Button regBtn = actionButton("Register", "#f9a8d4", "#500724");
        regBtn.setOnAction(e -> sendCommand("REGISTER " + userField.getText().trim() + " " + passField.getText()));
        Button loginBtn = actionButton("Login", "#db2777", "#ffffff");
        loginBtn.setOnAction(e -> sendCommand("LOGIN " + userField.getText().trim() + " " + passField.getText()));
        HBox authBtns = new HBox(6, regBtn, loginBtn);
        HBox.setHgrow(regBtn, Priority.ALWAYS);
        HBox.setHgrow(loginBtn, Priority.ALWAYS);




        roomField = new TextField("general");
        Button joinBtn = actionButton("Join", "#f472b6", "#ffffff");
        joinBtn.setOnAction(e -> {
            String r = roomField.getText().trim();
            if (!r.isEmpty()) {
                sendCommand("JOIN " + r);
            }
        });
        HBox roomRow = new HBox(6, roomField, joinBtn);
        HBox.setHgrow(roomField, Priority.ALWAYS);

        Button roomsBtn = actionButton("Rooms", "#fbcfe8", "#831843");
        roomsBtn.setOnAction(e -> sendCommand("ROOMS"));
        Button usersBtn = actionButton("Users", "#fbcfe8", "#831843");
        usersBtn.setOnAction(e -> sendCommand("USERS"));
        Button histBtn = actionButton("History", "#fbcfe8", "#831843");
        histBtn.setOnAction(e -> sendCommand("HISTORY"));
        HBox infoRow = new HBox(6, roomsBtn, usersBtn, histBtn);
        HBox.setHgrow(roomsBtn, Priority.ALWAYS);
        HBox.setHgrow(usersBtn, Priority.ALWAYS);
        HBox.setHgrow(histBtn, Priority.ALWAYS);




        whisperTargetField = new TextField();

        whisperTargetField.setPromptText("Whisper to username...");

        box.getChildren().addAll(
                sectionLabel("[1] SOCKET CONNECTION"), hostPortRow, connBtns,
                new Separator(),
                sectionLabel("[2] ACCOUNT (REGISTER / LOGIN)"), userField, passField, authBtns,
                new Separator(),
                sectionLabel("[3] BOARD / ROOMS"), roomRow, infoRow,
                new Separator(),
                sectionLabel("[4] WHISPER (W <user> <msg>)"), whisperTargetField
        );
        return box;
    }




    private VBox buildThreadPanel() {
        VBox panel = new VBox(10);
        panel.setMinWidth(320);
        panel.setPadding(new Insets(12));
        panel.setStyle(
                "-fx-background-color: rgba(255, 242, 249, 0.72);" +
                        "-fx-border-color: #f472b6;" +
                        "-fx-border-width: 1.5;" +
                        "-fx-border-radius: 10;" +
                        "-fx-background-radius: 10;"
        );

        Label header = new Label("▼ THREAD LOG • レス一覧 )");
        header.setFont(Font.font("Hiragino Sans", FontWeight.BOLD, 12));
        header.setStyle("-fx-text-fill: #9d174d;");




        StackPane logContainer = new StackPane();
        logContainer.setMinHeight(140);
        logContainer.setPrefHeight(420);
        logContainer.setStyle(
                "-fx-border-color: #f472b6;" +
                        "-fx-border-width: 1.5;" +
                        "-fx-border-radius: 8;" +
                        "-fx-background-radius: 8;" +
                        "-fx-background-color: rgba(255, 248, 252, 0.55);"
        );



        VBox.setVgrow(logContainer, Priority.ALWAYS);




        ImageView threadBgView = createBlurredBackgroundView(THREAD_BACKGROUND_RESOURCE, 14);
        threadBgView.fitWidthProperty().bind(logContainer.widthProperty().subtract(3));
        threadBgView.fitHeightProperty().bind(logContainer.heightProperty().subtract(3));

        Region threadOverlay = new Region();
        threadOverlay.setStyle(
                "-fx-background-color: rgba(255, 245, 250, 0.42);" +
                        "-fx-background-radius: 7;"
        );






        threadLog = new TextArea();
        threadLog.setEditable(false);
        threadLog.setWrapText(true);
        threadLog.setContextMenu(null);
        threadLog.addEventFilter(ContextMenuEvent.ANY, ContextMenuEvent::consume);
        threadLog.setFont(Font.font("Hiragino Sans", FontWeight.BOLD, 13));
        threadLog.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-control-inner-background: transparent;" +
                        "-fx-background: transparent;" +
                        "-fx-text-fill: #2b0418;"
        );

        logContainer.getChildren().addAll(threadBgView, threadOverlay, threadLog);




        messageInput = new TextField();
        messageInput.setPromptText("レスを入力 (Enter で送信)...");
        messageInput.setFont(Font.font("Hiragino Sans", FontWeight.BOLD, 13));
        messageInput.setStyle(
                "-fx-background-color: rgba(255, 248, 252, 0.85);" +
                        "-fx-text-fill: #3b0722;" +
                        "-fx-border-color: #ec4899;" +
                        "-fx-border-radius: 8;" +
                        "-fx-background-radius: 8;" +
                        "-fx-padding: 8 10;"
        );




        messageInput.setOnAction(e -> submitComposer());
        HBox.setHgrow(messageInput, Priority.ALWAYS);

        Button sendMsgBtn = actionButton("Post MSG", "#db2777", "#ffffff");
        sendMsgBtn.setOnAction(e -> submitComposer());




        Button sendPmBtn = actionButton("Send W (PM)", "#9d174d", "#ffffff");
        sendPmBtn.setOnAction(e -> {
            String target = whisperTargetField.getText().trim();
            String txt = messageInput.getText().trim();
            if (target.isEmpty()) {
                appendLine("ERROR Target username required for W.");
                return;
            }
            if (!txt.isEmpty()) {
                sendCommand("W " + target + " " + txt);
                messageInput.clear();
            }
        });




        HBox composer = new HBox(8, messageInput, sendMsgBtn, sendPmBtn);
        composer.setAlignment(Pos.CENTER);

        panel.getChildren().addAll(header, logContainer, composer);
        return panel;
    }




    private void handleIncomingServerLine(String line) {
        if (line.startsWith("OK You are now in ")) {
            String rm = line.substring("OK You are now in ".length()).trim();
            roomBadge.setText("ROOM: " + rm);
            appendLine(line);
            return;
        }
        if (line.startsWith("OK Welcome ") && line.contains("You are in ")) {
            int idx = line.indexOf("You are in ") + "You are in ".length();
            int dot = line.indexOf('.', idx);
            if (dot > idx) {
                roomBadge.setText("ROOM: " + line.substring(idx, dot).trim());
            }
        }



        if (line.startsWith("MSG ")) {
            String rest = line.substring(4).trim();
            if (rest.startsWith("[") && rest.contains("] ")) {
                int close = rest.indexOf("] ");
                rest = rest.substring(close + 2);
            }
            appendLine(rest);
            return;
        }


        appendLine(line);
        if ("OK Bye!".equals(line.trim())) {
            disconnectClient(true);
        }
    }

    private void appendLine(String text) {
        threadLog.appendText(text + "\n");
        threadLog.setScrollTop(Double.MAX_VALUE);
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Monospaced", FontWeight.BOLD, 11));
        l.setStyle("-fx-text-fill: #9d174d;");
        return l;
    }




    private Button actionButton(String text, String bgHex, String fgHex) {
        Button b = new Button(text);
        b.setFont(Font.font("Monospaced", FontWeight.BOLD, 12));
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle(
                "-fx-background-color: " + bgHex + ";" +
                        "-fx-text-fill: " + fgHex + ";" +
                        "-fx-background-radius: 8;" +
                        "-fx-cursor: hand;" +
                        "-fx-padding: 6 10;"
        );
        return b;
    }

    private void connectToServer() {
        if (connected.get()) {
            appendLine("INFO Already connected.");
            return;
        }
        String host = hostField.getText().trim().isEmpty() ? DEFAULT_HOST : hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            appendLine("ERROR Invalid port.");
            return;
        }

        try {
            Socket s = new Socket(host, port);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter pw = new PrintWriter(
                    new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8)),
                    true);





            this.socket = s;
            this.out = pw;
            this.connected.set(true);




            updateStatus("ONLINE (" + host + ":" + port + ")", "#15803d");
            appendLine("OK Connected to " + host + ":" + port);

            Thread listener = new Thread(
                    new ServerListener(
                            in,

                            connected::get,
                            line -> Platform.runLater(() -> handleIncomingServerLine(line)),
                            () -> Platform.runLater(() -> {
                                if (connected.getAndSet(false)) {
                                    updateStatus("OFFLINE", "#be185d");
                                    appendLine("INFO Disconnected.");
                                }


                            })
                    ),
                    "sakura-forum-listener");
            listener.setDaemon(true);
            listener.start();



        } catch (IOException e) {
            appendLine("ERROR Not connected to server.");
        }
    }




    private void submitComposer() {
        String raw = messageInput.getText();
        if (raw == null || raw.trim().isEmpty()) {
            return;
        }
        String trimmed = raw.trim();



        if (trimmed.startsWith("/") || trimmed.startsWith("REGISTER ") || trimmed.startsWith("LOGIN ")
                || trimmed.startsWith("JOIN ") || trimmed.startsWith("LEAVE") || trimmed.startsWith("ROOMS")
                || trimmed.startsWith("USERS") || trimmed.startsWith("HISTORY") || trimmed.startsWith("W ")
                || trimmed.startsWith("QUIT") || trimmed.startsWith("MSG ")) {
            sendCommand(trimmed);


        } else {
            sendCommand("MSG " + trimmed);
        }


        messageInput.clear();
    }

    private void sendCommand(String cmdLine) {
        if (!connected.get() || out == null) {
            appendLine("ERROR Not connected to server.");
            return;
        }
        out.println(cmdLine);
    }



    private void disconnectClient(boolean showDisconnectedMsg) {
        boolean wasConnected = connected.getAndSet(false);
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        if (wasConnected || showDisconnectedMsg) {
            updateStatus("OFFLINE", "#be185d");
            appendLine("INFO Disconnected.");
        }
    }




    private void updateStatus(String labelText, String colorHex) {
        Platform.runLater(() -> {
            statusBadge.setText(labelText);
            statusBadge.setStyle("-fx-text-fill: " + colorHex + ";");
        });
    }





    public static void main(String[] args) {
        launch(args);
    }
}