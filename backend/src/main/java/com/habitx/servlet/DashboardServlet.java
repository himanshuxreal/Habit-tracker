package com.habitx.servlet;

import com.habitx.dao.HabitDAO;
import com.habitx.dao.UserDAO;
import com.habitx.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Provides dashboard statistics.
 * GET /api/dashboard
 */
@WebServlet("/api/dashboard")
public class DashboardServlet extends HttpServlet {

    private final HabitDAO habitDAO = new HabitDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int userId = ServletUtils.getUserId(req);
        if (userId == -1) {
            ServletUtils.sendError(resp, 401, "Authentication required");
            return;
        }

        try {
            User user = userDAO.getUserById(userId);
            if (user == null) {
                ServletUtils.sendError(resp, 404, "User not found");
                return;
            }

            HabitDAO.DashboardStats stats = habitDAO.getDashboardStats(userId);

            ServletUtils.sendSuccess(resp, Map.of(
                "userName", user.getName(),
                "date", LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")),
                "totalHabits", stats.totalHabits,
                "completedToday", stats.completedToday,
                "totalCompleted", stats.totalCompleted,
                "bestStreak", stats.bestStreak,
                "completionPercentage", stats.completionPercentage,
                "weeklyData", stats.weeklyData,
                "weeklyLabels", stats.weeklyLabels
            ));

        } catch (SQLException e) {
            ServletUtils.sendError(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
