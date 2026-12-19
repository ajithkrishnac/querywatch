package io.querywatch.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class MonitoringService {
    private final boolean demoMode;
    private final JdbcTemplate jdbc;

    public MonitoringService(@Value("${querywatch.demo-mode:true}") boolean demoMode,
                             Optional<JdbcTemplate> jdbcTemplate) {
        this.demoMode = demoMode;
        this.jdbc = jdbcTemplate.orElse(null);
    }

    public Map<String, Object> overview() {
        if (demoMode) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("server", "QUERYWATCH-DEMO");
            result.put("database", "TradingDB");
            result.put("status", "Healthy");
            result.put("activeSessions", 18);
            result.put("slowQueries", 7);
            result.put("avgDurationMs", 142.6);
            result.put("cpuPercent", 34);
            result.put("memoryPercent", 61);
            result.put("uptime", "12 days, 4 hours");
            result.put("sampledAt", Instant.now().toString());
            result.put("mode", "DEMO");
            result.put("trend", List.of(
                    Map.of("time", "09:00", "duration", 118),
                    Map.of("time", "10:00", "duration", 132),
                    Map.of("time", "11:00", "duration", 126),
                    Map.of("time", "12:00", "duration", 158),
                    Map.of("time", "13:00", "duration", 144),
                    Map.of("time", "14:00", "duration", 139),
                    Map.of("time", "15:00", "duration", 143)
            ));
            return result;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        Integer sessions = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys.dm_exec_sessions WHERE is_user_process = 1", Integer.class);
        Integer requests = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys.dm_exec_requests WHERE session_id <> @@SPID", Integer.class);
        String database = jdbc.queryForObject("SELECT DB_NAME()", String.class);
        String server = jdbc.queryForObject("SELECT CAST(SERVERPROPERTY('ServerName') AS nvarchar(128))", String.class);
        result.put("server", server);
        result.put("database", database);
        result.put("status", "Connected");
        result.put("activeSessions", sessions == null ? 0 : sessions);
        result.put("slowQueries", requests == null ? 0 : requests);
        result.put("avgDurationMs", 0);
        result.put("cpuPercent", null);
        result.put("memoryPercent", null);
        result.put("uptime", "Not available");
        result.put("sampledAt", Instant.now().toString());
        result.put("mode", "LIVE");
        result.put("trend", List.of());
        return result;
    }

    public List<Map<String, Object>> slowQueries() {
        if (demoMode) {
            return List.of(
                query(1, "EXEC dbo.usp_GetPortfolioSummary @ClientId = 1024", "dbo.usp_GetPortfolioSummary", 1842.4, 521.8, 238, 9421, "High"),
                query(2, "SELECT * FROM dbo.OrderHistory WHERE CAST(OrderDate AS DATE) = @date", "Ad hoc query", 1260.7, 420.2, 184, 6180, "High"),
                query(3, "EXEC dbo.usp_ReconcileTrades @TradeDate = @p1", "dbo.usp_ReconcileTrades", 988.1, 310.6, 92, 3512, "Medium"),
                query(4, "SELECT ClientId, SUM(Amount) FROM dbo.Ledger GROUP BY ClientId", "Ad hoc query", 742.3, 206.4, 67, 2800, "Medium"),
                query(5, "EXEC dbo.usp_GetMarginDetails @UserCode = @p1", "dbo.usp_GetMarginDetails", 618.9, 188.2, 54, 1904, "Medium"),
                query(6, "SELECT * FROM dbo.SecurityMaster WHERE Symbol LIKE @p1", "Ad hoc query", 402.6, 140.1, 31, 1250, "Low"),
                query(7, "EXEC dbo.usp_GetClientAlerts @ClientId = @p1", "dbo.usp_GetClientAlerts", 331.2, 98.4, 28, 1044, "Low")
            );
        }

        String sql = """
            SELECT TOP (50)
                qs.execution_count,
                CAST(qs.total_elapsed_time / 1000.0 / NULLIF(qs.execution_count, 0) AS decimal(18,2)) AS avg_duration_ms,
                CAST(qs.max_elapsed_time / 1000.0 AS decimal(18,2)) AS max_duration_ms,
                CAST(qs.total_worker_time / 1000.0 / NULLIF(qs.execution_count, 0) AS decimal(18,2)) AS avg_cpu_ms,
                qs.total_logical_reads,
                SUBSTRING(st.text,
                    (qs.statement_start_offset / 2) + 1,
                    ((CASE qs.statement_end_offset WHEN -1 THEN DATALENGTH(st.text)
                       ELSE qs.statement_end_offset END - qs.statement_start_offset) / 2) + 1) AS query_text,
                OBJECT_NAME(st.objectid, st.dbid) AS procedure_name
            FROM sys.dm_exec_query_stats qs
            CROSS APPLY sys.dm_exec_sql_text(qs.sql_handle) st
            WHERE st.dbid = DB_ID()
            ORDER BY qs.max_elapsed_time DESC
            """;
        return jdbc.query(sql, (rs, row) -> {
            double avg = rs.getDouble("avg_duration_ms");
            return query(row + 1, rs.getString("query_text"),
                    Optional.ofNullable(rs.getString("procedure_name")).orElse("Ad hoc query"),
                    rs.getDouble("max_duration_ms"), avg, rs.getDouble("avg_cpu_ms"),
                    rs.getLong("total_logical_reads"), avg >= 1000 ? "High" : avg >= 300 ? "Medium" : "Low",
                    rs.getLong("execution_count"));
        });
    }

    public List<Map<String, Object>> sessions() {
        if (demoMode) {
            return List.of(
                session(51, "app_api", "QueryWatch API", "RUNNING", "SELECT", 12, "TradingDB"),
                session(54, "report_user", "SQL Server Management Studio", "SUSPENDED", "SELECT", 840, "TradingDB"),
                session(62, "batch_job", "Portfolio batch", "RUNNING", "EXECUTE", 95, "TradingDB"),
                session(71, "app_api", "QueryWatch API", "RUNNING", "SELECT", 8, "TradingDB"),
                session(83, "etl_user", "ETL Worker", "SLEEPING", "—", 0, "TradingDB")
            );
        }
        String sql = """
            SELECT TOP (100) s.session_id, s.login_name, s.host_name, s.status,
                   DB_NAME(r.database_id) AS database_name,
                   COALESCE(r.command, '—') AS command,
                   COALESCE(r.total_elapsed_time, 0) AS elapsed_ms
            FROM sys.dm_exec_sessions s
            LEFT JOIN sys.dm_exec_requests r ON r.session_id = s.session_id
            WHERE s.is_user_process = 1 AND s.session_id <> @@SPID
            ORDER BY COALESCE(r.total_elapsed_time, 0) DESC
            """;
        return jdbc.query(sql, (rs, row) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sessionId", rs.getInt("session_id"));
            m.put("login", rs.getString("login_name"));
            m.put("host", rs.getString("host_name"));
            m.put("status", rs.getString("status"));
            m.put("command", rs.getString("command"));
            m.put("elapsedMs", rs.getLong("elapsed_ms"));
            m.put("database", rs.getString("database_name"));
            return m;
        });
    }

    public Map<String, Object> health() {
        try {
            if (demoMode) return Map.of("connected", true, "mode", "DEMO", "message", "Demo data is enabled");
            jdbc.queryForObject("SELECT 1", Integer.class);
            return Map.of("connected", true, "mode", "LIVE", "message", "SQL Server connection successful");
        } catch (Exception ex) {
            return Map.of("connected", false, "mode", "LIVE", "message", safeMessage(ex));
        }
    }

    private Map<String, Object> query(int id, String text, String procedure, double maxMs,
                                      double avgMs, double cpuMs, long reads, String severity) {
        return query(id, text, procedure, maxMs, avgMs, cpuMs, reads, severity, 100);
    }

    private Map<String, Object> query(int id, String text, String procedure, double maxMs,
                                      double avgMs, double cpuMs, long reads, String severity, long executions) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id); m.put("query", text); m.put("procedure", procedure);
        m.put("maxDurationMs", maxMs); m.put("avgDurationMs", avgMs);
        m.put("avgCpuMs", cpuMs); m.put("logicalReads", reads);
        m.put("severity", severity); m.put("executions", executions);
        return m;
    }

    private Map<String, Object> session(int id, String login, String host, String status,
                                        String command, long elapsed, String database) {
        return Map.of("sessionId", id, "login", login, "host", host, "status", status,
                "command", command, "elapsedMs", elapsed, "database", database);
    }

    private String safeMessage(Exception ex) {
        String message = ex.getMessage();
        return message == null ? "Database connection failed" : message.split("\\R")[0];
    }
}
