package com.controlaccess.proxy;

import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;

public class EquipmentProxyServer {
    private static final Logger logger = LoggerFactory.getLogger(EquipmentProxyServer.class);
    
    private final Long equipmentId;
    private final int port;
    private final int targetPort;
    private HttpServer server;

    public EquipmentProxyServer(Long equipmentId, int port, int targetPort) {
        this.equipmentId = equipmentId;
        this.port = port;
        this.targetPort = targetPort;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new EquipmentProxyHandler(equipmentId, targetPort));
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool()); // Allow concurrent requests
        server.start();
        logger.info("EquipmentProxyServer started for equipment {} on port {}, targeting port {}", equipmentId, port, targetPort);
    }

    public void stop() {
        if (server != null) {
            server.stop(0); // wait max 0 seconds
            logger.info("EquipmentProxyServer stopped for equipment {} on port {}", equipmentId, port);
        }
    }
}
