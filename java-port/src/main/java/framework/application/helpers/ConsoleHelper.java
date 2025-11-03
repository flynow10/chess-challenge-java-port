package framework.application.helpers;

public class ConsoleHelper {
    public static void Log() {
        Log("", true);
    }
    public static void Log(String string) {
        Log(string, true);
    }
    public static void Log(String string, boolean newLine) {
        System.out.print(string + (newLine ? "\n" : ""));
    }
    public static void DeleteLine(int lines) {
        for (int i = 0; i < lines; i++) {
            System.out.print(String.format("\033[%dA",1)); // Move up
            System.out.print("\033[2K");
        }
        System.out.print(String.format("\033[%dA",1)); // Move up
    }
}
