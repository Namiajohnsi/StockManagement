package com.stock.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stock.model.Sale;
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

@WebServlet("/api/sales/*")
public class SaleServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        List<Sale> sales = new ArrayList<>();
        String sql = "SELECT s.*, p.name as product_name FROM sales s JOIN products p ON s.product_id = p.id ORDER BY s.sale_date DESC";

        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Sale sale = new Sale();
                sale.setId(rs.getInt("id"));
                sale.setProductId(rs.getInt("product_id"));
                sale.setQuantity(rs.getInt("quantity"));
                sale.setUnitPrice(rs.getBigDecimal("unit_price"));
                sale.setCustomer(rs.getString("customer"));
                sale.setSaleDate(rs.getTimestamp("sale_date"));
                sale.setRecordedBy(rs.getInt("recorded_by"));
                sales.add(sale);
            }
            resp.getWriter().write(mapper.writeValueAsString(sales));
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String role = (String) req.getAttribute("role");
        if (!"admin".equals(role) && !"customer".equals(role)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"message\":\"Admins and Customers only\"}");
            return;
        }

        Sale sale = mapper.readValue(req.getReader(), Sale.class);
        int recordedBy = (int) req.getAttribute("userId");

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Check stock
            String checkStock = "SELECT stock FROM products WHERE id = ?";
            PreparedStatement psCheck = conn.prepareStatement(checkStock);
            psCheck.setInt(1, sale.getProductId());
            ResultSet rs = psCheck.executeQuery();
            if (rs.next()) {
                int stock = rs.getInt("stock");
                if (stock < sale.getQuantity()) {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    resp.getWriter().write("{\"message\":\"Insufficient stock\"}");
                    return;
                }
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            // Insert sale
            String sql = "INSERT INTO sales (product_id, quantity, unit_price, customer, recorded_by) VALUES (?,?,?,?,?)";
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, sale.getProductId());
            ps.setInt(2, sale.getQuantity());
            ps.setBigDecimal(3, sale.getUnitPrice());
            ps.setString(4, sale.getCustomer());
            ps.setInt(5, recordedBy);
            ps.executeUpdate();

            // Decrease stock
            String updateStock = "UPDATE products SET stock = stock - ? WHERE id = ?";
            PreparedStatement ps2 = conn.prepareStatement(updateStock);
            ps2.setInt(1, sale.getQuantity());
            ps2.setInt(2, sale.getProductId());
            ps2.executeUpdate();

            // Insert stock log
            String logSql = "INSERT INTO stock_logs (product_id, change_type, quantity, reference_id, logged_by) VALUES (?, 'OUT', ?, ?, ?)";
            PreparedStatement psLog = conn.prepareStatement(logSql);
            psLog.setInt(1, sale.getProductId());
            psLog.setInt(2, sale.getQuantity());

            // Get the generated sale ID
            int saleId = 0;
            ResultSet rsKeys = ps.getGeneratedKeys();
            if (rsKeys.next()) {
                saleId = rsKeys.getInt(1);
            }
            psLog.setString(3, "SALE-" + saleId);
            psLog.setInt(4, recordedBy);
            psLog.executeUpdate();

            conn.commit();
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write("{\"message\":\"Sale recorded\"}");
        } catch (SQLException e) {
            try {
                if (conn != null)
                    conn.rollback();
            } catch (SQLException ex) {
            }
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } finally {
            try {
                if (conn != null)
                    conn.close();
            } catch (SQLException e) {
            }
        }
    }
}