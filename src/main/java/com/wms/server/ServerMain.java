package com.wms.server;

import com.wms.common.SensorConfig;
import com.wms.server.bin.BinRepository;
import com.wms.server.bin.CsvBinRepository;
import com.wms.server.report.JsonReportRepository;
import com.wms.server.report.ReportRepository;
import com.wms.server.user.AuthException;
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
    // prototype only: known staff account so staff screens can be tried right away
    private static final String DEFAULT_STAFF_LOGIN = "staff";
    private static final String DEFAULT_STAFF_PASSWORD = "staff1234";

    public static void main(String[] args) throws IOException {
        Path dataDir = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));

        UserService userService = new UserService(
                new CsvUserRepository(dataDir.resolve("users.csv")), new PasswordHasher());
        createDefaultStaff(userService);
        BinRepository bins = createBinRepository(dataDir.resolve("bins.csv"));
        ReportRepository reports = new JsonReportRepository(dataDir.resolve("reports.json"));

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        WmsServer server = new WmsServer(port, userService, bins, reports);
        server.start();
        System.out.println("WMS server started on port " + server.getPort());
        if (SensorConfig.DEFAULT_KEY.equals(SensorConfig.key())) {
            System.out.println("Sensors use the default key, set SENSOR_KEY to change it");
        }
    }

    private static void createDefaultStaff(UserService userService) {
        try {
            if (userService.createStaffIfMissing(DEFAULT_STAFF_LOGIN, DEFAULT_STAFF_PASSWORD)) {
                System.out.println("Default staff account created, login: " + DEFAULT_STAFF_LOGIN);
            }
        } catch (AuthException e) {
            // only if someone breaks the constants above
            throw new IllegalStateException("Default staff account is invalid: " + e.getMessage(), e);
        }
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
