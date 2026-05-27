package com.stock.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stock.model.Purchase;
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

@WebServlet("/api/purchases/*")
public class PurchaseServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        List<Purchase> purchases = new ArrayList<>();
        String sql = "SELECT p.*, pr.name as product_name FROM purchases p JOIN products pr ON p.product_id = pr.id ORDER BY p.purchase_date DESC";

        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Purchase pur = new Purchase();
                pur.setId(rs.getInt("id"));
                pur.setProductId(rs.getInt("product_id"));
                pur.setQuantity(rs.getInt("quantity"));
                pur.setUnitCost(rs.getBigDecimal("unit_cost"));
                pur.setSupplier(rs.getString("supplier"));
                pur.setPurchaseDate(rs.getTimestamp("purchase_date"));
                pur.setRecordedBy(rs.getInt("recorded_by"));
                // optionally add product name field to Purchase model for display
                purchases.add(pur);
            }
            resp.getWriter().write(mapper.writeValueAsString(purchases));
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"admin".equals(req.getAttribute("role"))) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"message\":\"Admins only\"}");
            return;
        }

        Purchase purchase = mapper.readValue(req.getReader(), Purchase.class);
        int recordedBy = (int) req.getAttribute("userId");

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Insert purchase
            String sql = "INSERT INTO purchases (product_id, quantity, unit_cost, supplier, recorded_by) VALUES (?,?,?,?,?)";
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, purchase.getProductId());
            ps.setInt(2, purchase.getQuantity());
            ps.setBigDecimal(3, purchase.getUnitCost());
            ps.setString(4, purchase.getSupplier());
            ps.setInt(5, recordedBy);
            ps.executeUpdate();

            // Update product stock
            String updateStock = "UPDATE products SET stock = stock + ? WHERE id = ?";
            PreparedStatement ps2 = conn.prepareStatement(updateStock);
            ps2.setInt(1, purchase.getQuantity());
            ps2.setInt(2, purchase.getProductId());
            ps2.executeUpdate();

            // Insert stock log
            String logSql = "INSERT INTO stock_logs (product_id, change_type, quantity, reference_id, logged_by) VALUES (?, 'IN', ?, ?, ?)";
            PreparedStatement psLog = conn.prepareStatement(logSql);
            psLog.setInt(1, purchase.getProductId());
            psLog.setInt(2, purchase.getQuantity());

            // Get the generated purchase ID
            int purId = 0;
            ResultSet rsKeys = ps.getGeneratedKeys();
            if (rsKeys.next()) {
                purId = rsKeys.getInt(1);
            }
            psLog.setString(3, "PUR-" + purId);
            psLog.setInt(4, recordedBy);
            psLog.executeUpdate();

            conn.commit();
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write("{\"message\":\"Purchase recorded\"}");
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