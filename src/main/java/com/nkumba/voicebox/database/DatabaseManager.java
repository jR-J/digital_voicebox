package com.nkumba.voicebox.database;

import com.nkumba.voicebox.model.Complaint;
import com.nkumba.voicebox.model.School;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:voicebox.db";

    // Creates the complaint and audit tables and applies the current schema update.
    public static void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {
            
            // Complaints Table
            String complaintsSql = "CREATE TABLE IF NOT EXISTS complaints (" +
                    "tracking_code TEXT PRIMARY KEY, " +
                    "school TEXT NOT NULL, " +
                    "category TEXT NOT NULL, " +
                    "description TEXT NOT NULL, " +
                    "status TEXT NOT NULL, " +
                    "timestamp LONG NOT NULL)";
            stmt.execute(complaintsSql);

            // Attempt to add resolved_timestamp for existing databases.
            try {
                stmt.execute("ALTER TABLE complaints ADD COLUMN resolved_timestamp LONG;");
            } catch (SQLException ignored) {
                // SQLite errors from this column-add attempt are ignored.
            }

            // Backfill missing resolution times so older resolved rows can be purged later.
            String backfillSql = "UPDATE complaints SET resolved_timestamp = " + System.currentTimeMillis() + 
                                 " WHERE status = 'RESOLVED' AND resolved_timestamp IS NULL;";
            stmt.execute(backfillSql);

            // Audit Logs Table
            String auditSql = "CREATE TABLE IF NOT EXISTS audit_logs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "event_type TEXT NOT NULL, " +
                    "details TEXT NOT NULL, " +
                    "timestamp LONG NOT NULL)";
            stmt.execute(auditSql);

        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to initialize database: " + e.getMessage());
        }
    }

    // Saves a complaint's new status and records when it was resolved.
    public static void updateComplaintStatus(String trackingCode, String newStatus) {
        // Record the resolution time for resolved complaints and clear it for other statuses.
        String sql = "UPDATE complaints SET status = ?, resolved_timestamp = ? WHERE tracking_code = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, newStatus);
            if ("RESOLVED".equals(newStatus)) {
                pstmt.setLong(2, System.currentTimeMillis());
            } else {
                pstmt.setNull(2, java.sql.Types.BIGINT);
            }
            pstmt.setString(3, trackingCode);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to update status: " + e.getMessage());
        }
    }


    // Deletes resolved complaints older than the supplied retention period.
    public static List<String> purgeExpiredResolvedComplaints(long maxAgeMillis) throws SQLException {
        long thresholdTime = System.currentTimeMillis() - maxAgeMillis;
        List<String> expiredCodes = new ArrayList<>();
        String selectSql = "SELECT tracking_code FROM complaints " +
                "WHERE status = 'RESOLVED' AND resolved_timestamp IS NOT NULL AND resolved_timestamp < ?";
        String deleteSql = "DELETE FROM complaints WHERE tracking_code = ? " +
                "AND status = 'RESOLVED' AND resolved_timestamp IS NOT NULL AND resolved_timestamp < ?";

        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            conn.setAutoCommit(false);
            try {
                List<String> candidates = new ArrayList<>();
                try (PreparedStatement select = conn.prepareStatement(selectSql)) {
                    select.setLong(1, thresholdTime);
                    try (ResultSet rs = select.executeQuery()) {
                        while (rs.next()) {
                            candidates.add(rs.getString("tracking_code"));
                        }
                    }
                }

                try (PreparedStatement delete = conn.prepareStatement(deleteSql)) {
                    for (String trackingCode : candidates) {
                        delete.setString(1, trackingCode);
                        delete.setLong(2, thresholdTime);
                        if (delete.executeUpdate() > 0) {
                            expiredCodes.add(trackingCode);
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }

        if (!expiredCodes.isEmpty()) {
            System.out.println("[DB RETENTION] Automatically purged " + expiredCodes.size() + " expired resolved complaints.");
        }
        return expiredCodes;
    }

    // Inserts or replaces a complaint in the local database.
    public static void saveComplaint(Complaint c) {
        String sql = "INSERT OR REPLACE INTO complaints (tracking_code, school, category, description, status, timestamp) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, c.getTrackingCode());
            pstmt.setString(2, c.getTargetSchool().name());
            pstmt.setString(3, c.getCategory());
            pstmt.setString(4, c.getDescription());
            pstmt.setString(5, c.getStatus());
            pstmt.setLong(6, c.getTimestamp());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to save complaint: " + e.getMessage());
        }
    }

    // Permanently deletes a complaint by its tracking code.
    public static void deleteComplaint(String trackingCode) {
        String sql = "DELETE FROM complaints WHERE tracking_code = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trackingCode);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to delete complaint: " + e.getMessage());
        }
    }

    // Loads complaints from the database, newest first.
    public static List<Complaint> loadAllComplaints() {
        List<Complaint> list = new ArrayList<>();
        String sql = "SELECT * FROM complaints ORDER BY timestamp DESC";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Complaint c = new Complaint(
                    rs.getString("tracking_code"),
                    School.valueOf(rs.getString("school")),
                    rs.getString("category"),
                    rs.getString("description"),
                    rs.getLong("timestamp") // Preserve the original submission time.
                );
                c.setStatus(rs.getString("status"));
                list.add(c);
            }
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to load complaints: " + e.getMessage());
        }
        return list;
    }

    // --- AUDIT LOG PERSISTENCE METHODS ---

    // Saves an audit event and its timestamp in the local database.
    public static void saveAuditLog(String eventType, String details, long timestamp) {
        String sql = "INSERT INTO audit_logs (event_type, details, timestamp) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, eventType);
            pstmt.setString(2, details);
            pstmt.setLong(3, timestamp);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to save audit log: " + e.getMessage());
        }
    }

    // Loads saved audit events, newest first.
    public static List<String[]> loadAllAuditLogs() {
        List<String[]> list = new ArrayList<>();
        String sql = "SELECT event_type, details, timestamp FROM audit_logs ORDER BY timestamp DESC";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("event_type"),
                    rs.getString("details"),
                    String.valueOf(rs.getLong("timestamp"))
                });
            }
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to load audit logs: " + e.getMessage());
        }
        return list;
    }
}