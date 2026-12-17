package com.wms.sensor;

import com.google.gson.Gson;
import com.wms.common.SensorConfig;
import com.wms.common.SensorReading;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * pretends to be the fill sensors of all bins, there are no real ones in the prototype.
 * every few seconds a few bins get a bit more rubbish and the new level goes to the server over http,
 * the same way a real sensor would send it. run it next to the server, stop with ctrl+c
 */
public class SensorSimulator {

    private static final Duration INTERVAL = Duration.ofSeconds(5);
    private static final int BINS_PER_ROUND = 3;
    private static final int MIN_STEP = 3;
    private static final int MAX_STEP = 15;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Gson gson = new Gson();
    private final Random random = new Random();
    private final URI readingsUri;
    private final String key;

    SensorSimulator(String baseUrl, String key) {
        this.readingsUri = URI.create(baseUrl).resolve("/sensor/readings");
        this.key = key;
    }

    public static void main(String[] args) throws InterruptedException {
        String baseUrl = System.getenv().getOrDefault("SERVER_URL", "http://localhost:8080");
        SensorSimulator simulator = new SensorSimulator(baseUrl, SensorConfig.key());
        System.out.println("Sensor simulator sends to " + baseUrl + " every " + INTERVAL.toSeconds() + "s");
        while (true) {
            try {
                simulator.round();
            } catch (IOException e) {
                // server can be down for a moment, a real sensor would just try again later
                System.out.println("Round failed: " + e.getMessage());
            }
            Thread.sleep(INTERVAL.toMillis());
        }
    }

    /** one round: read current levels, add rubbish to a few bins that are not full yet */
    void round() throws IOException, InterruptedException {
        // start from what the server has: a collector may have emptied a bin since last round
        List<SensorReading> notFull = new ArrayList<>();
        for (SensorReading reading : readAll()) {
            if (reading.fillPercent() < 100) {
                notFull.add(reading);
            }
        }
        Collections.shuffle(notFull, random);

        for (SensorReading reading : notFull.subList(0, Math.min(BINS_PER_ROUND, notFull.size()))) {
            int step = MIN_STEP + random.nextInt(MAX_STEP - MIN_STEP + 1);
            int newFill = Math.min(100, reading.fillPercent() + step);
            int status = send(new SensorReading(reading.binId(), newFill));
            System.out.println(reading.binId() + ": " + reading.fillPercent() + "% -> " + newFill + "% (" + status + ")");
        }
    }

    private List<SensorReading> readAll() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(readingsUri)
                .timeout(Duration.ofSeconds(10))
                .header(SensorConfig.KEY_HEADER, key)
                .GET()
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("server answered " + response.statusCode() + ", check SENSOR_KEY");
        }
        SensorReading[] readings = gson.fromJson(response.body(), SensorReading[].class);
        return readings == null ? List.of() : List.of(readings);
    }

    private int send(SensorReading reading) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(readingsUri)
                .timeout(Duration.ofSeconds(10))
                .header(SensorConfig.KEY_HEADER, key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(reading)))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
