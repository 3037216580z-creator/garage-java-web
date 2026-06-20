package com.coursework.garage.web;

import com.coursework.garage.model.Owner;
import com.coursework.garage.model.ParkingRecord;
import com.coursework.garage.model.ParkingSpace;
import com.coursework.garage.service.GarageService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public class GarageHttpServer {
    private static final DateTimeFormatter INPUT_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final GarageService service = new GarageService();

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        new GarageHttpServer().start(port);
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", this::handleApi);
        server.createContext("/", this::handleStatic);
        server.setExecutor(null);
        server.start();
        System.out.println("小区车库管理系统已启动：http://localhost:" + port);
    }

    private void handleApi(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            if ("GET".equals(method) && "/api/owners".equals(path)) {
                sendJson(exchange, 200, service.listOwners());
            } else if ("POST".equals(method) && "/api/owners".equals(path)) {
                Map<String, String> data = JsonUtil.parseObject(readBody(exchange));
                Owner owner = new Owner();
                owner.setName(data.get("name"));
                owner.setPhone(data.get("phone"));
                owner.setPlateNumber(data.get("plateNumber"));
                owner.setCarColor(data.get("carColor"));
                owner.setDedicatedSpaceCode(data.get("dedicatedSpaceCode"));
                owner.setCardNumber(data.get("cardNumber"));
                sendJson(exchange, 200, service.saveOwner(owner));
            } else if ("GET".equals(method) && "/api/spaces".equals(path)) {
                sendJson(exchange, 200, service.listSpaces());
            } else if ("POST".equals(method) && "/api/spaces".equals(path)) {
                Map<String, String> data = JsonUtil.parseObject(readBody(exchange));
                ParkingSpace space = new ParkingSpace();
                space.setCode(data.get("code"));
                space.setType(data.get("type"));
                space.setArea(data.get("area"));
                space.setRentedByPlate(data.get("rentedByPlate"));
                sendJson(exchange, 200, service.saveSpace(space));
            } else if ("POST".equals(method) && "/api/parking/enter".equals(path)) {
                Map<String, String> data = JsonUtil.parseObject(readBody(exchange));
                ParkingRecord record = service.enter(data.get("plateNumber"), data.get("gate"), parseInputTime(data.get("entryTime")));
                sendJson(exchange, 200, record);
            } else if ("POST".equals(method) && "/api/parking/exit".equals(path)) {
                Map<String, String> data = JsonUtil.parseObject(readBody(exchange));
                ParkingRecord record = service.exit(data.get("plateNumber"), data.get("gate"), parseInputTime(data.get("exitTime")));
                sendJson(exchange, 200, record);
            } else if ("GET".equals(method) && "/api/records".equals(path)) {
                sendJson(exchange, 200, service.listRecords());
            } else if ("GET".equals(method) && "/api/statistics".equals(path)) {
                sendJson(exchange, 200, service.statistics());
            } else {
                sendJson(exchange, 404, Map.of("message", "接口不存在"));
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            sendJson(exchange, 400, Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            sendJson(exchange, 500, Map.of("message", "服务器处理失败：" + ex.getMessage()));
        }
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        URI uri = exchange.getRequestURI();
        String path = uri.getPath();
        if (path == null || "/".equals(path)) {
            path = "/index.html";
        }
        String resource = "/static" + path;
        try (InputStream stream = GarageHttpServer.class.getResourceAsStream(resource)) {
            if (stream == null) {
                sendText(exchange, 404, "text/plain; charset=utf-8", "页面不存在");
                return;
            }
            byte[] bytes = stream.readAllBytes();
            sendBytes(exchange, 200, contentType(path), bytes);
        }
    }

    private LocalDateTime parseInputTime(String value) {
        if (value == null || value.isBlank()) {
            return LocalDateTime.now();
        }
        return LocalDateTime.parse(value, INPUT_TIME);
    }

    private String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put("success", status >= 200 && status < 300);
        if (body instanceof Map<?, ?> map && map.containsKey("message")) {
            wrapper.put("message", map.get("message"));
        } else {
            wrapper.put("data", body);
        }
        sendText(exchange, status, "application/json; charset=utf-8", JsonUtil.toJson(wrapper));
    }

    private void sendText(HttpExchange exchange, int status, String contentType, String text) throws IOException {
        sendBytes(exchange, status, contentType, text.getBytes(StandardCharsets.UTF_8));
    }

    private void sendBytes(HttpExchange exchange, int status, String contentType, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private String contentType(String path) {
        if (path.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (path.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        return "text/html; charset=utf-8";
    }
}
