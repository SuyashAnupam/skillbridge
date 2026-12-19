package com.skillbridge.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Start-up settings. Defaults: port 8080, data folder "./data", demo data on.
 * Override with command-line arguments (--port=9090 --data=mydata --no-demo)
 * or environment variables SKILLBRIDGE_PORT / SKILLBRIDGE_DATA.
 * PORT (set automatically by cloud hosts such as Render) is also honoured.
 */
public class AppConfig {

    public static final int DEFAULT_PORT = 8080;
    public static final String DEFAULT_DATA_DIR = "data";

    private final int port;
    private final Path dataDirectory;
    private final boolean seedDemoData;

    public AppConfig() {
        this(DEFAULT_PORT, Paths.get(DEFAULT_DATA_DIR), true);
    }

    public AppConfig(int port, Path dataDirectory, boolean seedDemoData) {
        this.port = port;
        this.dataDirectory = dataDirectory;
        this.seedDemoData = seedDemoData;
    }

    public static AppConfig fromArgs(String[] args) {
        int port = DEFAULT_PORT;
        String data = DEFAULT_DATA_DIR;
        boolean demo = true;
        String cloudPort = System.getenv("PORT"); // cloud hosts tell the app which port to listen on
        if (cloudPort != null && !cloudPort.isBlank()) {
            port = parsePort(cloudPort);
        }
        String envPort = System.getenv("SKILLBRIDGE_PORT");
        String envData = System.getenv("SKILLBRIDGE_DATA");
        if (envPort != null && !envPort.isBlank()) {
            port = parsePort(envPort);
        }
        if (envData != null && !envData.isBlank()) {
            data = envData;
        }
        for (String arg : args) {
            if (arg.startsWith("--port=")) {
                port = parsePort(arg.substring("--port=".length()));
            } else if (arg.startsWith("--data=")) {
                data = arg.substring("--data=".length());
            } else if (arg.equals("--no-demo")) {
                demo = false;
            }
        }
        return new AppConfig(port, Paths.get(data), demo);
    }

    private static int parsePort(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            if (value < 0 || value > 65535) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            System.err.println("Invalid port '" + text + "', using " + DEFAULT_PORT);
            return DEFAULT_PORT;
        }
    }

    public int getPort() {
        return port;
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public boolean isSeedDemoData() {
        return seedDemoData;
    }
}
