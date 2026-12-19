package com.skillbridge.config;

import com.skillbridge.controller.ApiFallbackController;
import com.skillbridge.controller.AuthController;
import com.skillbridge.controller.BaseController;
import com.skillbridge.controller.DashboardController;
import com.skillbridge.controller.ExchangeController;
import com.skillbridge.controller.FeedbackController;
import com.skillbridge.controller.MatchController;
import com.skillbridge.controller.NotificationController;
import com.skillbridge.controller.RequestController;
import com.skillbridge.controller.SkillController;
import com.skillbridge.controller.StaticFileHandler;
import com.skillbridge.controller.StatsController;
import com.skillbridge.controller.StudentController;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Wraps Java's built-in {@link HttpServer} and registers every controller. */
public class WebServer {

    private final HttpServer server;
    private final ExecutorService requestThreads = Executors.newFixedThreadPool(8);

    public WebServer(AppContext app, int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        // Parent-class references holding child-class objects (runtime polymorphism)
        List<BaseController> controllers = List.of(
                new AuthController(app),
                new StudentController(app),
                new SkillController(app),
                new MatchController(app),
                new RequestController(app),
                new ExchangeController(app),
                new FeedbackController(app),
                new NotificationController(app),
                new DashboardController(app),
                new StatsController(app),
                new ApiFallbackController(app));
        for (BaseController controller : controllers) {
            server.createContext(controller.getBasePath(), controller);
        }
        server.createContext("/", new StaticFileHandler());
        server.setExecutor(requestThreads); // each HTTP request is handled on a pool thread
    }

    public void start() {
        server.start();
    }

    /** Actual port (useful when started with port 0 in tests). */
    public int getPort() {
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(1);
        requestThreads.shutdown();
    }
}
