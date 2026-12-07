package com.controlaccess.proxy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class EquipmentProxyHandler implements HttpHandler {
    private static final Logger logger = LoggerFactory.getLogger(EquipmentProxyHandler.class);
    private final Long equipmentId;
    private final int targetPort;
    private final HttpClient httpClient;

    public EquipmentProxyHandler(Long equipmentId, int targetPort) {
        this.equipmentId = equipmentId;
        this.targetPort = targetPort;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            // Build target URI
            String originalPath = exchange.getRequestURI().getPath();
            String originalQuery = exchange.getRequestURI().getQuery();
            
            String newPath = "/equipment/" + equipmentId + originalPath;
            String newUriString = "http://localhost:" + targetPort + newPath;
            if (originalQuery != null && !originalQuery.isEmpty()) {
                newUriString += "?" + originalQuery;
            }
            
            URI targetUri = URI.create(newUriString);
            
            // Build outbound request
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(targetUri)
                    .method(exchange.getRequestMethod(), 
                            HttpRequest.BodyPublishers.ofInputStream(() -> exchange.getRequestBody()));
            
            // Forward headers (excluding restricted ones like Host or Connection which HttpClient manages)
            exchange.getRequestHeaders().forEach((name, values) -> {
                if (!name.equalsIgnoreCase("Host") && 
                    !name.equalsIgnoreCase("Connection") &&
                    !name.equalsIgnoreCase("Content-Length")) {
                    for (String value : values) {
                        requestBuilder.header(name, value);
                    }
                }
            });

            HttpRequest outboundRequest = requestBuilder.build();
            
            // Send and receive
            HttpResponse<InputStream> outboundResponse = httpClient.send(outboundRequest, HttpResponse.BodyHandlers.ofInputStream());
            
            // Copy response headers
            outboundResponse.headers().map().forEach((name, values) -> {
                if (!name.equalsIgnoreCase("Transfer-Encoding") && !name.equalsIgnoreCase("Connection")) {
                    exchange.getResponseHeaders().put(name, values);
                }
            });
            
            // Send response headers
            exchange.sendResponseHeaders(outboundResponse.statusCode(), 0); // 0 means chunked/arbitrary length
            
            // Copy body
            try (InputStream is = outboundResponse.body(); OutputStream os = exchange.getResponseBody()) {
                is.transferTo(os);
            }
            
        } catch (InterruptedException e) {
            logger.error("Proxy request interrupted", e);
            exchange.sendResponseHeaders(502, -1);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            logger.error("Proxy request failed", e);
            exchange.sendResponseHeaders(502, -1);
        } finally {
            exchange.close();
        }
    }
}
