package com.wms.server.user;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.NoSuchElementException;
import java.util.Scanner;


public class RegisterConsole {

    private final UserService userService;
    private final Scanner in;
    private final PrintStream out;

    public RegisterConsole(UserService userService, InputStream in, PrintStream out) {
        this.userService = userService;
        this.in = new Scanner(in);
        this.out = out;
    }

    public void run() {
        out.println("=== Register a new user ===");
        try {
            do {
                registerOne();
            } while (askYesNo("Register another user? (y/n): "));
            out.println("Done.");
        } catch (NoSuchElementException e) {
            out.println();
            out.println("Input closed, exiting.");
        }
    }

    private void registerOne() {
        String login = ask("Login: ");
        String password = ask("Password: ");
        String repeat = ask("Repeat password: ");

        if (!password.equals(repeat)) {
            out.println("Passwords do not match.");
            return;
        }
        try {
            User user = userService.register(login, password);
            out.println("User '" + user.login() + "' registered with role " + user.role() + ".");
        } catch (RegistrationException e) {
            out.println("Registration failed: " + e.getMessage());
        }
    }

    private String ask(String prompt) {
        out.print(prompt);
        out.flush();
        return in.nextLine(); // throws NoSuchElementException when input ends
    }

    private boolean askYesNo(String prompt) {
        String answer = ask(prompt).trim().toLowerCase();
        return answer.equals("y") || answer.equals("yes");
    }
}
