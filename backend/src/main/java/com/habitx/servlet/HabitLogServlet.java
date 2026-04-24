package com.habitx.servlet;

import com.google.gson.JsonObject;
import com.habitx.dao.HabitDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * Handles habit log toggling.
 * POST /api/habits/log - Toggle a habit's completion status for today
 */
@WebServlet("/api/habits/log")
public class HabitLogServlet extends HttpServlet {

    private final HabitDAO habitDAO = new HabitDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = ServletUtils.getUserId(req);
        if (userId == -1) {
            ServletUtils.sendError(resp, 401, "Authentication required");
            return;
        }

        try {
            JsonObject body = ServletUtils.parseBody(req);

            if (!body.has("habitId")) {
                ServletUtils.sendError(resp, 400, "Habit ID is required");
                return;
            }

            int habitId = body.get("habitId").getAsInt();
            boolean completed = habitDAO.toggleHabitLog(userId, habitId);

            ServletUtils.sendSuccess(resp, Map.of(
                "habitId", habitId,
                "completed", completed,
                "message", completed ? "Habit marked as done!" : "Habit unmarked"
            ));

        } catch (SQLException e) {
            ServletUtils.sendError(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
