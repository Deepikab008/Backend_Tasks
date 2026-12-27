package com.backend;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Question 2: Online Shopping Cart Management System
 * Route: /ShoppingApp/cart
 */
public class ShoppingCartHandler extends BaseServletHandler {

    public static class CartItem {
        final String cartId;
        String customerName;
        final String productId;
        String productName;
        double price;
        int quantity;

        CartItem(String cartId, String customerName, String productId,
                 String productName, double price, int quantity) {
            this.cartId = cartId;
            this.customerName = customerName;
            this.productId = productId;
            this.productName = productName;
            this.price = price;
            this.quantity = quantity;
        }

        double subtotal() {
            return price * quantity;
        }

        String toJson() {
            return "    {\n"
                    + "      \"productId\": " + JsonUtil.quote(productId) + ",\n"
                    + "      \"productName\": " + JsonUtil.quote(productName) + ",\n"
                    + "      \"price\": " + JsonUtil.formatNumber(price) + ",\n"
                    + "      \"quantity\": " + quantity + ",\n"
                    + "      \"subtotal\": " + JsonUtil.formatNumber(subtotal()) + "\n"
                    + "    }";
        }
    }

    private final List<CartItem> items = new ArrayList<>();

    public ShoppingCartHandler() {
        // Seed sample cart C101 matching Servlet Tasks.docx expected output
        items.add(new CartItem("C101", "Kumar", "P501", "Wireless Mouse", 750, 2));
        items.add(new CartItem("C101", "Kumar", "P502", "Keyboard", 1000, 1));
    }

    @Override
    protected void doPost(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseObject(readBody(exchange));

        String cartId = requireField(body, "cartId");
        String customerName = requireField(body, "customerName");
        String productId = requireField(body, "productId");
        String productName = requireField(body, "productName");
        double price = parsePositiveDouble(requireField(body, "price"), "price");
        int quantity = parsePositiveInt(requireField(body, "quantity"), "quantity");

        String message;
        String cartJson;

        synchronized (items) {
            CartItem existing = null;
            for (CartItem item : items) {
                if (item.cartId.equalsIgnoreCase(cartId) && item.productId.equalsIgnoreCase(productId)) {
                    existing = item;
                    break;
                }
            }

            if (existing != null) {
                existing.quantity += quantity;
                existing.price = price;
                existing.productName = productName;
                existing.customerName = customerName;
                message = "Product quantity updated in cart";
            } else {
                items.add(new CartItem(cartId, customerName, productId, productName, price, quantity));
                message = "Product added to cart successfully";
            }
            cartJson = buildCartResponse(cartId, message);
        }

        sendJson(exchange, 200, cartJson);
    }

    @Override
    protected void doGet(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQueryParams(exchange);
        String cartId = params.get("cartId");
        if (cartId == null || cartId.isBlank()) {
            throw new IllegalArgumentException("Missing required query parameter: cartId (e.g. ?cartId=C101)");
        }
        cartId = cartId.trim();

        String json;
        synchronized (items) {
            json = buildCartResponse(cartId, null);
        }

        if (json == null) {
            sendJson(exchange, 404,
                    "{\n"
                            + "  \"error\": " + JsonUtil.quote("Cart ID '" + cartId + "' does not exist.") + "\n"
                            + "}");
            return;
        }
        sendJson(exchange, 200, json);
    }

    private String buildCartResponse(String cartId, String message) {
        List<CartItem> cartItems = new ArrayList<>();
        String customerName = null;
        double grandTotal = 0;

        for (CartItem item : items) {
            if (item.cartId.equalsIgnoreCase(cartId)) {
                if (customerName == null) {
                    customerName = item.customerName;
                }
                cartItems.add(item);
                grandTotal += item.subtotal();
            }
        }

        if (cartItems.isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        if (message != null) {
            sb.append("  \"message\": ").append(JsonUtil.quote(message)).append(",\n");
        }
        sb.append("  \"cartId\": ").append(JsonUtil.quote(cartItems.get(0).cartId)).append(",\n");
        sb.append("  \"customerName\": ").append(JsonUtil.quote(customerName)).append(",\n");
        sb.append("  \"products\": [\n");
        for (int i = 0; i < cartItems.size(); i++) {
            sb.append(cartItems.get(i).toJson());
            if (i < cartItems.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ],\n");
        sb.append("  \"totalProducts\": ").append(cartItems.size()).append(",\n");
        sb.append("  \"grandTotal\": ").append(JsonUtil.formatNumber(grandTotal)).append("\n");
        sb.append("}");
        return sb.toString();
    }

    private double parsePositiveDouble(String raw, String field) {
        try {
            double v = Double.parseDouble(raw);
            if (v <= 0) {
                throw new IllegalArgumentException(field + " must be greater than 0.");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a valid number.");
        }
    }

    private int parsePositiveInt(String raw, String field) {
        try {
            int v = Integer.parseInt(raw);
            if (v <= 0) {
                throw new IllegalArgumentException(field + " must be greater than 0.");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a valid integer.");
        }
    }
}
