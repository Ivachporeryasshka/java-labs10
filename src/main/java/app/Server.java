package app;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Server {
    private static final Logger logger = LoggerFactory.getLogger(Server.class);
    private static final int PORT = 8080;

    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        new Server().start();
    }

    public void start() throws IOException {
        try (ServerSocket server = new ServerSocket(PORT)) {
            logger.info("Сервер запущен на порту {}", PORT);
            while (true) {
                Socket socket = server.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                new Thread(handler).start();
            }
        }
    }

    public void addClient(String nick, ClientHandler handler) {
        clients.put(nick, handler);
        logger.info("Клиент подключился: {}", nick);
    }

    public void removeClient(String nick) {
        clients.remove(nick);
        logger.info("Клиент отключился: {}", nick);
    }

    public List<String> getUserList() {
        return new ArrayList<>(clients.keySet());
    }

    public void broadcast(Message msg, String exclude) {
        logger.info("Широковещательное: {}", msg.format());
        for (Map.Entry<String, ClientHandler> e : clients.entrySet()) {
            if (!e.getKey().equals(exclude)) {
                e.getValue().send("MSG " + msg.from() + " " + msg.to() + " " + msg.text());
            }
        }
    }

    public void sendTo(String to, Message msg) {
        logger.info("Личное: {}", msg.format());
        ClientHandler h = clients.get(to);
        if (h != null) {
            h.send("MSG " + msg.from() + " " + msg.to() + " " + msg.text());
        } else {
            logger.warn("Адресат '{}' не найден", to);
        }
    }
}