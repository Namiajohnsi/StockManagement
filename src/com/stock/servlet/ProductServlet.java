package com.stock.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stock.model.Product;
import com.stock.util.DBConnection;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/products/*")
public class ProductServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        resp.setContentType("application/json");

        if (pathInfo == null || pathInfo.equals("/")) {
            // Get all products, with optional search & filter
            List<Product> products = new ArrayList<>();
            String category = req.getParameter("category");
            String search = req.getParameter("search");

            StringBuilder sqlStr = new StringBuilder(
                    "SELECT p.*, s.name as supplier_name FROM products p " +
                            "LEFT JOIN suppliers s ON p.supplier_id = s.id WHERE 1=1");
            List<Object> params = new ArrayList<>();

            if (category != null && !category.isEmpty()) {
                sqlStr.append(" AND p.category = ?");
                params.add(category);
            }
            if (search != null && !search.isEmpty()) {
                sqlStr.append(" AND p.name LIKE ?");
                params.add("%" + search + "%");
            }

            try (Connection conn = DBConnection.getConnection();
                    PreparedStatement ps = conn.prepareStatement(sqlStr.toString())) {

                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next())
                        products.add(mapProduct(rs));
                    resp.getWriter().write(mapper.writeValueAsString(products));
                }
            } catch (SQLException e) {
                e.printStackTrace();
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
        } else {
            // Get single product
            int id = Integer.parseInt(pathInfo.substring(1));
            String sql = "SELECT p.*, s.name as supplier_name FROM products p " +
                    "LEFT JOIN suppliers s ON p.supplier_id = s.id WHERE p.id = ?";
            try (Connection conn = DBConnection.getConnection();
                    PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        resp.getWriter().write(mapper.writeValueAsString(mapProduct(rs)));
                    } else {
                        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Only admin can create
        if (!"admin".equals(req.getAttribute("role"))) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"message\":\"Admins only\"}");
            return;
        }

        Product product = mapper.readValue(req.getReader(), Product.class);
        int createdBy = (int) req.getAttribute("userId");
        String sql = "INSERT INTO products (name, category, unit, price, reorder_level, stock, created_by, supplier_id) VALUES (?,?,?,?,?,?,?,?)";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getCategory());
            ps.setString(3, product.getUnit());
            ps.setBigDecimal(4, product.getPrice());
            ps.setInt(5, product.getReorderLevel());
            ps.setInt(6, 0); // initial stock 0
            ps.setInt(7, createdBy);
            if (product.getSupplierId() != null && product.getSupplierId() > 0) {
                ps.setInt(8, product.getSupplierId());
            } else {
                ps.setNull(8, Types.INTEGER);
            }
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setId(keys.getInt(1));
                    product.setStock(0);
                    resp.setStatus(HttpServletResponse.SC_CREATED);
                    resp.getWriter().write(mapper.writeValueAsString(product));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"admin".equals(req.getAttribute("role"))) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"message\":\"Admins only\"}");
            return;
        }

        int id = Integer.parseInt(req.getPathInfo().substring(1));
        Product updates = mapper.readValue(req.getReader(), Product.class);
        String sql = "UPDATE products SET name=?, category=?, unit=?, price=?, reorder_level=?, supplier_id=? WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, updates.getName());
            ps.setString(2, updates.getCategory());
            ps.setString(3, updates.getUnit());
            ps.setBigDecimal(4, updates.getPrice());
            ps.setInt(5, updates.getReorderLevel());
            if (updates.getSupplierId() != null && updates.getSupplierId() > 0) {
                ps.setInt(6, updates.getSupplierId());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.setInt(7, id);
            int affected = ps.executeUpdate();
            if (affected > 0) {
                resp.getWriter().write("{\"message\":\"Product updated\"}");
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"admin".equals(req.getAttribute("role"))) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"message\":\"Admins only\"}");
            return;
        }

        int id = Integer.parseInt(req.getPathInfo().substring(1));
        String sql = "DELETE FROM products WHERE id=?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            int affected = ps.executeUpdate();
            if (affected > 0) {
                resp.getWriter().write("{\"message\":\"Product deleted\"}");
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setCategory(rs.getString("category"));
        p.setUnit(rs.getString("unit"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setReorderLevel(rs.getInt("reorder_level"));
        p.setStock(rs.getInt("stock"));
        p.setCreatedBy(rs.getInt("created_by"));

        // Handle supplier stuff
        int sId = rs.getInt("supplier_id");
        if (!rs.wasNull()) {
            p.setSupplierId(sId);
            try {
                p.setSupplierName(rs.getString("supplier_name"));
            } catch (SQLException ignored) {
                // column might not exist if it's a simple query without join
            }
        }
        return p;
    }
}