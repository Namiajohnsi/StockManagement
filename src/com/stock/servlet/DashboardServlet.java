package com.stock.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stock.util.DBConnection;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

@WebServlet("/api/dashboard")
public class DashboardServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        Map<String, Object> data = new HashMap<>();

        try (Connection conn = DBConnection.getConnection()) {
            // Total products
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM products");
            if (rs.next()) data.put("totalProducts", rs.getInt("count"));

            // Total purchases value
            rs = stmt.executeQuery("SELECT SUM(quantity * unit_cost) as total FROM purchases");
            if (rs.next()) data.put("totalPurchaseValue", rs.getBigDecimal("total") != null ? rs.getBigDecimal("total") : BigDecimal.ZERO);

            // Total sales value
            rs = stmt.executeQuery("SELECT SUM(quantity * unit_price) as total FROM sales");
            if (rs.next()) data.put("totalSalesValue", rs.getBigDecimal("total") != null ? rs.getBigDecimal("total") : BigDecimal.ZERO);

            // Low stock count (stock <= reorder_level)
            rs = stmt.executeQuery("SELECT COUNT(*) as low FROM products WHERE stock <= reorder_level");
            if (rs.next()) data.put("lowStockCount", rs.getInt("low"));

            resp.getWriter().write(mapper.writeValueAsString(data));
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}