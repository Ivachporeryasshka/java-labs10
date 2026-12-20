package app;

public record Message(String from, String to, String text) {
    public String format() {
        return "[" + from + " -> " + to + "]: " + text;
    }
}