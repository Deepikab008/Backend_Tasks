package com.backend;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Question 1: Employee Leave Management System
 * Route: /LeaveApp/leave
 */
public class LeaveHandler extends BaseServletHandler {

    public record LeaveRequest(
            String requestId,
            String employeeId,
            String employeeName,
            String leaveType,
            String fromDate,
            String toDate,
            String reason,
            long leaveDays
    ) {
        public String toJson() {
            return "  {\n"
                    + "    \"requestId\": " + JsonUtil.quote(requestId) + ",\n"
                    + "    \"employeeId\": " + JsonUtil.quote(employeeId) + ",\n"
                    + "    \"employeeName\": " + JsonUtil.quote(employeeName) + ",\n"
                    + "    \"leaveType\": " + JsonUtil.quote(leaveType) + ",\n"
                    + "    \"fromDate\": " + JsonUtil.quote(fromDate) + ",\n"
                    + "    \"toDate\": " + JsonUtil.quote(toDate) + ",\n"
                    + "    \"reason\": " + JsonUtil.quote(reason) + ",\n"
                    + "    \"leaveDays\": " + leaveDays + "\n"
                    + "  }";
        }
    }

    private final List<LeaveRequest> leaveRequests = new ArrayList<>();

    public LeaveHandler() {
        // Seed sample record from Servlet Tasks.docx
        leaveRequests.add(new LeaveRequest(
                "L101", "E501", "Arun", "Casual Leave",
                "2026-12-20", "2026-12-22", "Personal Work", 3
        ));
    }

    @Override
    protected void doPost(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseObject(readBody(exchange));

        String requestId = requireField(body, "requestId");
        String employeeId = requireField(body, "employeeId");
        String employeeName = requireField(body, "employeeName");
        String leaveType = requireField(body, "leaveType");
        String fromDateStr = requireField(body, "fromDate");
        String toDateStr = requireField(body, "toDate");
        String reason = requireField(body, "reason");

        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = LocalDate.parse(fromDateStr);
            toDate = LocalDate.parse(toDateStr);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Dates must follow yyyy-MM-dd format.");
        }

        if (toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("toDate cannot be earlier than fromDate.");
        }

        long leaveDays = ChronoUnit.DAYS.between(fromDate, toDate) + 1;

        LeaveRequest newRequest = new LeaveRequest(
                requestId, employeeId, employeeName, leaveType,
                fromDateStr, toDateStr, reason, leaveDays
        );

        synchronized (leaveRequests) {
            for (LeaveRequest existing : leaveRequests) {
                if (existing.requestId().equalsIgnoreCase(requestId)) {
                    sendJson(exchange, 409,
                            "{\n"
                                    + "  \"error\": " + JsonUtil.quote("Duplicate requestId: " + requestId + " already exists.") + "\n"
                                    + "}");
                    return;
                }
            }
            leaveRequests.add(newRequest);
        }

        String response = "{\n"
                + "  \"message\": \"Leave request submitted successfully\",\n"
                + "  \"requestId\": " + JsonUtil.quote(requestId) + ",\n"
                + "  \"leaveDays\": " + leaveDays + ",\n"
                + "  \"leaveRequest\": " + newRequest.toJson().trim().replace("\n  ", "\n    ") + "\n"
                + "}";
        sendJson(exchange, 201, response);
    }

    @Override
    protected void doGet(HttpExchange exchange) throws IOException {
        List<LeaveRequest> snapshot;
        synchronized (leaveRequests) {
            snapshot = new ArrayList<>(leaveRequests);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"totalRequests\": ").append(snapshot.size()).append(",\n");
        sb.append("  \"leaveRequests\": [\n");
        for (int i = 0; i < snapshot.size(); i++) {
            sb.append(snapshot.get(i).toJson());
            if (i < snapshot.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}");
        sendJson(exchange, 200, sb.toString());
    }
}
