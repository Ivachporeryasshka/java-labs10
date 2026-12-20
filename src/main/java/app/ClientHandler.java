package app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClientHandler implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(ClientHandler.class);

    private final Socket socket;
    private final Server server;
    private PrintWriter out;
    private BufferedReader in;
    private String nickname;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String line = in.readLine();
            if (line == null || !line.startsWith("NICK ")) {
                send("ERROR Требуется никнейм");
                socket.close();
                return;
            }
            nickname = line.substring(5).trim();
            if (nickname.isEmpty() || server.getUserList().contains(nickname)) {
                send("ERROR Ник занят или пустой");
                socket.close();
                return;
            }
            server.addClient(nickname, this);
            send("WELCOME " + nickname);

            while ((line = in.readLine()) != null) {
                if (line.startsWith("LIST")) {
                    String users = String.join(",", server.getUserList());
                    send("USERS " + users);
                } else if (line.startsWith("MSG ")) {
                    String rest = line.substring(4);
                    int space = rest.indexOf(' ');
                    if (space < 0) {
                        send("ERROR Формат: MSG <адресат> <текст>");
                        continue;
                    }
                    String to = rest.substring(0, space);
                    String text = rest.substring(space + 1);
                    Message msg = new Message(nickname, to, text);
                    if ("ALL".equalsIgnoreCase(to)) {
                        server.broadcast(msg, nickname);
                    } else {
                        server.sendTo(to, msg);
                    }
                } else if (line.equals("BYE")) {
                    break;
                } else {
                    send("ERROR Неизвестная команда");
                }
            }
        } catch (IOException e) {
            logger.warn("Ошибка клиента {}: {}", nickname, e.getMessage());
        } finally {
            if (nickname != null) server.removeClient(nickname);
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    public void send(String msg) {
        if (out != null) out.println(msg);
    }
}