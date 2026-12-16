package com.wms.server;

import com.wms.server.bin.BinRepository;
import com.wms.server.bin.CsvBinRepository;
import com.wms.server.user.CsvUserRepository;
import com.wms.server.user.PasswordHasher;
import com.wms.server.user.UserService;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class ServerMain {

    // file in src/main/resources, goes inside the jar, so docker gets it too
    private static final String BINS_SEED = "/bins-seed.csv";

    public static void main(String[] args) throws IOException {
        Path dataDir = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));

        UserService userService = new UserService(
                new CsvUserRepository(dataDir.resolve("users.csv")), new PasswordHasher());
        BinRepository bins = createBinRepository(dataDir.resolve("bins.csv"));

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        WmsServer server = new WmsServer(port, userService, bins);
        server.start();
        System.out.println("WMS server started on port " + server.getPort());
    }

    /** first start: data/ is empty (it is in .gitignore), so copy starting bins from the seed */
    private static BinRepository createBinRepository(Path binsFile) throws IOException {
        if (Files.notExists(binsFile)) {
            try (InputStream seed = ServerMain.class.getResourceAsStream(BINS_SEED)) {
                if (seed != null) {
                    Files.createDirectories(binsFile.toAbsolutePath().getParent());
                    Files.copy(seed, binsFile);
                    System.out.println("Bins copied from seed to " + binsFile);
                } else {
                    System.out.println("No " + BINS_SEED + " found, starting with no bins");
                }
            }
        }
        return new CsvBinRepository(binsFile);
    }
}
