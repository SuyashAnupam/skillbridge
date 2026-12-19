package com.skillbridge;

import com.skillbridge.config.AppConfig;
import com.skillbridge.config.AppContext;
import com.skillbridge.config.DemoDataInitializer;
import com.skillbridge.config.WebServer;
import com.skillbridge.exceptions.StorageException;

import java.io.IOException;
import java.net.BindException;

/**
 * Entry point. Run with:  mvn clean package  then  mvn exec:java
 * (or: java -jar target/skillbridge.jar). Then open http://localhost:8080
 */
public class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.fromArgs(args);
        AppContext app;
        try {
            app = new AppContext(config);
            if (config.isSeedDemoData()) {
                new DemoDataInitializer(app).seedIfEmpty();
            }
        } catch (StorageException e) {
            System.err.println("SkillBridge could not load its data: " + e.getMessage());
            System.exit(1);
            return;
        }

        WebServer server;
        try {
            server = new WebServer(app, config.getPort());
        } catch (BindException e) {
            System.err.println("Port " + config.getPort() + " is already in use. Stop the other program or run with --port=9090");
            app.shutdown();
            System.exit(1);
            return;
        } catch (IOException e) {
            System.err.println("Could not start the web server: " + e.getMessage());
            app.shutdown();
            System.exit(1);
            return;
        }

        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down SkillBridge...");
            server.stop();
            app.shutdown();
        }, "shutdown-hook"));

        System.out.println();
        System.out.println("  SkillBridge is running at http://localhost:" + server.getPort());
        System.out.println("  Data folder: " + config.getDataDirectory().toAbsolutePath());
        System.out.println("  Demo login:  aarav@skillbridge.edu / " + DemoDataInitializer.DEMO_PASSWORD);
        System.out.println("  Press Ctrl+C to stop.");
        System.out.println();
    }
}
