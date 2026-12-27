package com.backend;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Question 3: Hospital Appointment Management System
 * Route: /HospitalApp/appointments
 */
public class HospitalAppointmentHandler extends BaseServletHandler {

    public record Appointment(
            String appointmentId,
            String patientName,
            String doctorId,
            String doctorName,
            String appointmentDate,
            String appointmentTime,
            double consultationFee
    ) {
        String toSummaryJson() {
            return "    {\n"
                    + "      \"appointmentId\": " + JsonUtil.quote(appointmentId) + ",\n"
                    + "      \"patientName\": " + JsonUtil.quote(patientName) + ",\n"
                    + "      \"appointmentTime\": " + JsonUtil.quote(appointmentTime) + ",\n"
                    + "      \"consultationFee\": " + JsonUtil.formatNumber(consultationFee) + "\n"
                    + "    }";
        }
    }

    private final List<Appointment> appointments = new ArrayList<>();

    public HospitalAppointmentHandler() {
        // Seed sample appointments matching Servlet Tasks.docx expected output
        appointments.add(new Appointment("A101", "Ramesh", "D501", "Dr. Kumar", "2026-12-20", "10:30", 500));
        appointments.add(new Appointment("A102", "Priya", "D501", "Dr. Kumar", "2026-12-20", "11:30", 500));
    }

    @Override
    protected void doPost(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseObject(readBody(exchange));

        String appointmentId = requireField(body, "appointmentId");
        String patientName = requireField(body, "patientName");
        String doctorId = requireField(body, "doctorId");
        String doctorName = requireField(body, "doctorName");
        String appointmentDate = requireField(body, "appointmentDate");
        String appointmentTime = requireField(body, "appointmentTime");
        double consultationFee = parseFee(requireField(body, "consultationFee"));

        try {
            LocalDate.parse(appointmentDate);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("appointmentDate must follow yyyy-MM-dd format.");
        }

        try {
            LocalTime.parse(appointmentTime);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("appointmentTime must follow HH:mm format.");
        }

        Appointment newAppointment = new Appointment(
                appointmentId, patientName, doctorId, doctorName,
                appointmentDate, appointmentTime, consultationFee
        );

        synchronized (appointments) {
            for (Appointment existing : appointments) {
                if (existing.appointmentId().equalsIgnoreCase(appointmentId)) {
                    sendJson(exchange, 409,
                            "{\n"
                                    + "  \"error\": " + JsonUtil.quote("Duplicate appointmentId: " + appointmentId + " already exists.") + "\n"
                                    + "}");
                    return;
                }
                if (existing.doctorId().equalsIgnoreCase(doctorId)
                        && existing.appointmentDate().equals(appointmentDate)
                        && existing.appointmentTime().equals(appointmentTime)) {
                    sendJson(exchange, 409,
                            "{\n"
                                    + "  \"error\": " + JsonUtil.quote(
                                    "Slot already booked for " + doctorName + " (" + doctorId + ") on "
                                            + appointmentDate + " at " + appointmentTime + ".") + "\n"
                                    + "}");
                    return;
                }
            }
            appointments.add(newAppointment);
        }

        String response = "{\n"
                + "  \"message\": \"Appointment booked successfully\",\n"
                + "  \"appointment\": {\n"
                + "    \"appointmentId\": " + JsonUtil.quote(appointmentId) + ",\n"
                + "    \"patientName\": " + JsonUtil.quote(patientName) + ",\n"
                + "    \"doctorId\": " + JsonUtil.quote(doctorId) + ",\n"
                + "    \"doctorName\": " + JsonUtil.quote(doctorName) + ",\n"
                + "    \"appointmentDate\": " + JsonUtil.quote(appointmentDate) + ",\n"
                + "    \"appointmentTime\": " + JsonUtil.quote(appointmentTime) + ",\n"
                + "    \"consultationFee\": " + JsonUtil.formatNumber(consultationFee) + "\n"
                + "  }\n"
                + "}";
        sendJson(exchange, 201, response);
    }

    @Override
    protected void doGet(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQueryParams(exchange);
        String doctorId = params.get("doctorId");
        String date = params.get("date");

        if (doctorId == null || doctorId.isBlank() || date == null || date.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing required query parameters: doctorId and date (e.g. ?doctorId=D501&date=2026-12-20)");
        }
        doctorId = doctorId.trim();
        date = date.trim();

        List<Appointment> matches = new ArrayList<>();
        double totalFee = 0;

        synchronized (appointments) {
            for (Appointment appt : appointments) {
                if (appt.doctorId().equalsIgnoreCase(doctorId) && appt.appointmentDate().equals(date)) {
                    matches.add(appt);
                    totalFee += appt.consultationFee();
                }
            }
        }

        if (matches.isEmpty()) {
            sendJson(exchange, 404,
                    "{\n"
                            + "  \"message\": " + JsonUtil.quote("No appointments found for doctorId " + doctorId + " on " + date + ".") + ",\n"
                            + "  \"doctorId\": " + JsonUtil.quote(doctorId) + ",\n"
                            + "  \"appointmentDate\": " + JsonUtil.quote(date) + ",\n"
                            + "  \"totalAppointments\": 0,\n"
                            + "  \"totalConsultationFee\": 0,\n"
                            + "  \"appointments\": []\n"
                            + "}");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"doctorId\": ").append(JsonUtil.quote(matches.get(0).doctorId())).append(",\n");
        sb.append("  \"doctorName\": ").append(JsonUtil.quote(matches.get(0).doctorName())).append(",\n");
        sb.append("  \"appointmentDate\": ").append(JsonUtil.quote(date)).append(",\n");
        sb.append("  \"totalAppointments\": ").append(matches.size()).append(",\n");
        sb.append("  \"totalConsultationFee\": ").append(JsonUtil.formatNumber(totalFee)).append(",\n");
        sb.append("  \"appointments\": [\n");
        for (int i = 0; i < matches.size(); i++) {
            sb.append(matches.get(i).toSummaryJson());
            if (i < matches.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}");
        sendJson(exchange, 200, sb.toString());
    }

    private double parseFee(String raw) {
        try {
            double v = Double.parseDouble(raw);
            if (v < 0) {
                throw new IllegalArgumentException("consultationFee cannot be negative.");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("consultationFee must be a valid number.");
        }
    }
}
