package app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Client {
    private static final Logger logger = LoggerFactory.getLogger(Client.class);
    private static final String HOST = "localhost";
    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        Scanner sc = new Scanner(System.in);
        System.out.print("Введите никнейм: ");
        String nick = sc.nextLine().trim();
        if (nick.isEmpty()) {
            System.out.println("Никнейм не может быть пустым");
            return;
        }

        Socket socket = new Socket(HOST, PORT);
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        out.println("NICK " + nick);
        String welcome = in.readLine();
        if (welcome == null || !welcome.startsWith("WELCOME")) {
            System.out.println("Ошибка подключения: " + welcome);
            socket.close();
            return;
        }
        System.out.println("Подключено. Введите 'help' для справки.");

        Thread reader = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    if (line.startsWith("MSG ")) {
                        String rest = line.substring(4);
                        int sp1 = rest.indexOf(' ');
                        String from = rest.substring(0, sp1);
                        String rest2 = rest.substring(sp1 + 1);
                        int sp2 = rest2.indexOf(' ');
                        String to = rest2.substring(0, sp2);
                        String text = rest2.substring(sp2 + 1);
                        System.out.println("[" + from + " -> " + to + "]: " + text);
                    } else if (line.startsWith("USERS ")) {
                        System.out.println("Пользователи: " + line.substring(6));
                    } else if (line.startsWith("ERROR ")) {
                        System.out.println("Ошибка: " + line.substring(6));
                    } else if (line.startsWith("WELCOME ")) {
                        System.out.println("Добро пожаловать, " + line.substring(8));
                    }
                }
            } catch (IOException e) {
                logger.error("Ошибка чтения от сервера", e);
            }
        });
        reader.setDaemon(true);
        reader.start();

        while (true) {
            System.out.print("> ");
            String cmd = sc.nextLine().trim();
            if (cmd.isEmpty()) continue;

            if (cmd.equalsIgnoreCase("exit") || cmd.equalsIgnoreCase("quit")) {
                out.println("BYE");
                break;
            }
            if (cmd.equalsIgnoreCase("list")) {
                out.println("LIST");
                continue;
            }
            if (cmd.equalsIgnoreCase("help")) {
                System.out.println("Команды:");
                System.out.println("  list              — список пользователей");
                System.out.println("  msg <ник|ALL> <текст> — отправить сообщение");
                System.out.println("  exit              — выйти");
                continue;
            }
            if (cmd.toLowerCase().startsWith("msg ")) {
                out.println("MSG " + cmd.substring(4));
                continue;
            }
            System.out.println("Неизвестная команда. Введите 'help'.");
        }
        socket.close();
        System.out.println("Отключено.");
    }
}