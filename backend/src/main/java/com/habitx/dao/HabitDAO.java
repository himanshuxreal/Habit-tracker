package com.habitx.dao;

import com.habitx.db.DatabaseManager;
import com.habitx.model.Habit;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Habit operations.
 */
public class HabitDAO {

    private final DatabaseManager db = DatabaseManager.getInstance();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Get all habits for a user, with today's completion status and streak.
     */
    public List<Habit> getHabitsForUser(int userId) throws SQLException {
        String today = LocalDate.now().format(DATE_FMT);

        String sql = """
            SELECT h.id, h.user_id, h.habit_name, h.created_at,
                   CASE WHEN hl.id IS NOT NULL THEN 1 ELSE 0 END AS completed_today
            FROM habits h
            LEFT JOIN habit_logs hl ON h.id = hl.habit_id AND hl.date = ?
            WHERE h.user_id = ?
            ORDER BY h.created_at DESC
        """;

        List<Habit> habits = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, today);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Habit habit = new Habit();
                    habit.setId(rs.getInt("id"));
                    habit.setUserId(rs.getInt("user_id"));
                    habit.setHabitName(rs.getString("habit_name"));
                    habit.setCreatedAt(rs.getString("created_at"));
                    habit.setCompletedToday(rs.getInt("completed_today") == 1);
                    habit.setStreak(calculateStreak(conn, habit.getId()));
                    habits.add(habit);
                }
            }
        }
        return habits;
    }

    /**
     * Add a new habit for a user.
     */
    public Habit addHabit(int userId, String habitName) throws SQLException {
        String sql = "INSERT INTO habits (user_id, habit_name) VALUES (?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, userId);
            ps.setString(2, habitName);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    Habit habit = new Habit();
                    habit.setId(rs.getInt(1));
                    habit.setUserId(userId);
                    habit.setHabitName(habitName);
                    habit.setCompletedToday(false);
                    habit.setStreak(0);
                    return habit;
                }
            }
        }
        return null;
    }

    /**
     * Delete a habit (and its logs via CASCADE).
     */
    public boolean deleteHabit(int habitId, int userId) throws SQLException {
        String sql = "DELETE FROM habits WHERE id = ? AND user_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, habitId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Log a habit completion for today. Toggles: if already logged, removes it.
     * Returns true if now completed, false if toggled off.
     */
    public boolean toggleHabitLog(int userId, int habitId) throws SQLException {
        String today = LocalDate.now().format(DATE_FMT);

        try (Connection conn = db.getConnection()) {
            // Check if log exists
            String checkSql = "SELECT id FROM habit_logs WHERE habit_id = ? AND date = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setInt(1, habitId);
                ps.setString(2, today);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        // Already logged — remove it (toggle off)
                        String deleteSql = "DELETE FROM habit_logs WHERE id = ?";
                        try (PreparedStatement delPs = conn.prepareStatement(deleteSql)) {
                            delPs.setInt(1, rs.getInt("id"));
                            delPs.executeUpdate();
                        }
                        return false;
                    }
                }
            }

            // Not logged yet — add it
            String insertSql = "INSERT INTO habit_logs (user_id, habit_id, date, status) VALUES (?, ?, ?, 'done')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, userId);
                ps.setInt(2, habitId);
                ps.setString(3, today);
                ps.executeUpdate();
            }
            return true;
        }
    }

    /**
     * Calculate the current streak for a habit.
     * Counts consecutive days backwards from today (or yesterday if today isn't logged yet).
     */
    private int calculateStreak(Connection conn, int habitId) throws SQLException {
        String sql = "SELECT date FROM habit_logs WHERE habit_id = ? ORDER BY date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, habitId);
            try (ResultSet rs = ps.executeQuery()) {
                int streak = 0;
                LocalDate expected = LocalDate.now();

                while (rs.next()) {
                    LocalDate logDate = LocalDate.parse(rs.getString("date"), DATE_FMT);

                    if (logDate.equals(expected)) {
                        streak++;
                        expected = expected.minusDays(1);
                    } else if (streak == 0 && logDate.equals(expected.minusDays(1))) {
                        // Today not logged yet, but yesterday was — start counting from yesterday
                        expected = expected.minusDays(1);
                        streak++;
                        expected = expected.minusDays(1);
                    } else {
                        break;
                    }
                }
                return streak;
            }
        }
    }

    /**
     * Get dashboard statistics for a user.
     */
    public DashboardStats getDashboardStats(int userId) throws SQLException {
        String today = LocalDate.now().format(DATE_FMT);
        DashboardStats stats = new DashboardStats();

        try (Connection conn = db.getConnection()) {
            // Total habits
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM habits WHERE user_id = ?")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    stats.totalHabits = rs.next() ? rs.getInt(1) : 0;
                }
            }

            // Completed today
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM habit_logs WHERE user_id = ? AND date = ?")) {
                ps.setInt(1, userId);
                ps.setString(2, today);
                try (ResultSet rs = ps.executeQuery()) {
                    stats.completedToday = rs.next() ? rs.getInt(1) : 0;
                }
            }

            // Total completed all time
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM habit_logs WHERE user_id = ?")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    stats.totalCompleted = rs.next() ? rs.getInt(1) : 0;
                }
            }

            // Best streak across all habits
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id FROM habits WHERE user_id = ?")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    int bestStreak = 0;
                    while (rs.next()) {
                        int streak = calculateStreak(conn, rs.getInt("id"));
                        if (streak > bestStreak) bestStreak = streak;
                    }
                    stats.bestStreak = bestStreak;
                }
            }

            // Weekly overview (last 7 days)
            stats.weeklyData = new int[7];
            for (int i = 6; i >= 0; i--) {
                String date = LocalDate.now().minusDays(i).format(DATE_FMT);
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM habit_logs WHERE user_id = ? AND date = ?")) {
                    ps.setInt(1, userId);
                    ps.setString(2, date);
                    try (ResultSet rs = ps.executeQuery()) {
                        stats.weeklyData[6 - i] = rs.next() ? rs.getInt(1) : 0;
                    }
                }
            }

            // Weekly labels
            stats.weeklyLabels = new String[7];
            for (int i = 6; i >= 0; i--) {
                stats.weeklyLabels[6 - i] = LocalDate.now().minusDays(i)
                        .getDayOfWeek().toString().substring(0, 3);
            }

            // Completion percentage
            stats.completionPercentage = stats.totalHabits > 0
                    ? Math.round((float) stats.completedToday / stats.totalHabits * 100)
                    : 0;
        }

        return stats;
    }

    /**
     * Dashboard statistics container.
     */
    public static class DashboardStats {
        public int totalHabits;
        public int completedToday;
        public int totalCompleted;
        public int bestStreak;
        public int completionPercentage;
        public int[] weeklyData;
        public String[] weeklyLabels;
    }
}
