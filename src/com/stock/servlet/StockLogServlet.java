package com.stock.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stock.model.StockLog;
import com.stock.util.DBConnection;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/stocklogs/*")
public class StockLogServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");

        List<StockLog> logs = new ArrayList<>();
        // Join with products and users to get names
        String sql = "SELECT sl.*, p.name as product_name, u.username as logged_by_username " +
                "FROM stock_logs sl " +
                "JOIN products p ON sl.product_id = p.id " +
                "LEFT JOIN users u ON sl.logged_by = u.id " +
                "ORDER BY sl.log_date DESC";

        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                StockLog log = new StockLog();
                log.setId(rs.getInt("id"));
                log.setProductId(rs.getInt("product_id"));
                log.setProductName(rs.getString("product_name"));
                log.setChangeType(rs.getString("change_type"));
                log.setQuantity(rs.getInt("quantity"));
                log.setReferenceId(rs.getString("reference_id"));
                log.setLogDate(rs.getTimestamp("log_date"));
                log.setLoggedBy(rs.getInt("logged_by"));
                log.setLoggedByUsername(rs.getString("logged_by_username"));
                logs.add(log);
            }
            resp.getWriter().write(mapper.writeValueAsString(logs));
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"message\":\"" + e.getMessage() + "\"}");
        }
    }
}
