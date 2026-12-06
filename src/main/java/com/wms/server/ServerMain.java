package com.wms.server;

import com.wms.server.user.CsvUserRepository;
import com.wms.server.user.PasswordHasher;
import com.wms.server.user.UserService;
import com.wms.server.user.RegisterConsole;
import java.io.IOException;
import java.nio.file.Path;

public class ServerMain {

    public static void main(String[] args) throws IOException {

        UserService userService = createUserService();

        if (args.length > 0 && args[0].equals("register")) {
            new RegisterConsole(userService, System.in, System.out).run();
            return;
        }

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        WmsServer server = new WmsServer(port, userService);
        server.start();
        System.out.println("WMS server started on port " + server.getPort());
    }

    private static UserService createUserService() {
        Path usersFile = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"), "users.csv");
        return new UserService(new CsvUserRepository(usersFile), new PasswordHasher());
    }
}