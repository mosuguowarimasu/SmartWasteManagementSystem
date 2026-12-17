package com.wms.server;

import com.sun.net.httpserver.HttpServer;
import com.wms.server.user.SessionStore;
import com.wms.server.bin.BinRepository;
import com.wms.server.bin.EuclideanDistance;
import com.wms.server.bin.NearestBinFinder;
import com.wms.server.bin.RoutePlanner;
import com.wms.server.http.AuthCheck;
import com.wms.server.http.BinsHandler;
import com.wms.server.http.LoginHandler;
import com.wms.server.http.LogoutHandler;
import com.wms.server.http.NearestBinHandler;
import com.wms.server.http.RegisterHandler;
import com.wms.server.http.RouteHandler;
import com.wms.server.http.UsersHandler;
import com.wms.server.user.UserService;

import java.io.IOException;
import java.net.InetSocketAddress;

public class WmsServer {

    private final HttpServer server;

    public WmsServer(int port, UserService userService, BinRepository bins) throws IOException {
        SessionStore sessions = new SessionStore();
        AuthCheck guard = new AuthCheck(sessions);
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/register", new RegisterHandler(userService));
        server.createContext("/login", new LoginHandler(userService, sessions));
        server.createContext("/logout", new LogoutHandler(sessions));
        server.createContext("/bins", new BinsHandler(bins, guard));
        // longer path wins, so /bins/nearest goes here and not to BinsHandler
        server.createContext("/bins/nearest",
                new NearestBinHandler(bins, guard, new NearestBinFinder(new EuclideanDistance())));
        server.createContext("/route", new RouteHandler(bins, guard, new RoutePlanner(new EuclideanDistance())));
        server.createContext("/users", new UsersHandler(userService, sessions, guard));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    public int getPort() {
        return server.getAddress().getPort();
    }
}
