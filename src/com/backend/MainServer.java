package com.backend;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * Main entry point starting the backend server on http://localhost:8080
 * with all three task routes.
 */
public class MainServer {

    public static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/LeaveApp/leave", new LeaveHandler());
        server.createContext("/ShoppingApp/cart", new ShoppingCartHandler());
        server.createContext("/HospitalApp/appointments", new HospitalAppointmentHandler());

        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (!"/".equals(path)) {
                byte[] notFound = "{\"error\":\"Route not found\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(404, notFound.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(notFound);
                }
                return;
            }
            String html = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8">
                      <title>Java Backend Tasks Server</title>
                      <style>
                        body { font-family: system-ui, sans-serif; max-width: 720px; margin: 40px auto; padding: 0 20px; line-height: 1.6; }
                        li { margin: 10px 0; }
                        code { background: #f4f4f4; padding: 2px 6px; border-radius: 4px; }
                      </style>
                    </head>
                    <body>
                      <h1>Java Backend Tasks Server</h1>
                      <p>All three task routes are running on port <code>8080</code>:</p>
                      <ul>
                        <li><strong>Question 1 – Employee Leave Management:</strong><br>
                            <a href="/LeaveApp/leave">http://localhost:8080/LeaveApp/leave</a> (GET / POST)</li>
                        <li><strong>Question 2 – Online Shopping Cart:</strong><br>
                            <a href="/ShoppingApp/cart?cartId=C101">http://localhost:8080/ShoppingApp/cart?cartId=C101</a> (GET / POST)</li>
                        <li><strong>Question 3 – Hospital Appointment Management:</strong><br>
                            <a href="/HospitalApp/appointments?doctorId=D501&amp;date=2026-12-20">http://localhost:8080/HospitalApp/appointments?doctorId=D501&amp;date=2026-12-20</a> (GET / POST)</li>
                      </ul>
                    </body>
                    </html>
                    """;
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("Server started on http://localhost:" + PORT);
        System.out.println("Available routes:");
        System.out.println("  GET/POST http://localhost:" + PORT + "/LeaveApp/leave");
        System.out.println("  GET/POST http://localhost:" + PORT + "/ShoppingApp/cart?cartId=C101");
        System.out.println("  GET/POST http://localhost:" + PORT + "/HospitalApp/appointments?doctorId=D501&date=2026-12-20");
    }
}
