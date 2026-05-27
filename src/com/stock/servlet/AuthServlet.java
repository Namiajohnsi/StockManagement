package com.stock.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stock.model.User;
import com.stock.util.DBConnection;
import com.stock.util.JwtUtil;
import org.mindrot.jbcrypt.BCrypt;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.*;

@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        resp.setContentType("application/json");

        if ("/login".equals(path)) {
            handleLogin(req, resp);
        } else if ("/signup".equals(path)) {
            handleSignup(req, resp);
        } else {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User loginUser = mapper.readValue(req.getReader(), User.class);
        String sql = "SELECT * FROM users WHERE username = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, loginUser.getUsername());
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String hashed = rs.getString("password");
                if (BCrypt.checkpw(loginUser.getPassword(), hashed)) {
                    int userId = rs.getInt("id");
                    String role = rs.getString("role");
                    String token = JwtUtil.generateToken(userId, role);

                    resp.getWriter().write(mapper.writeValueAsString(
                        new AuthResponse(userId, rs.getString("username"), role, token)
                    ));
                } else {
                    resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    resp.getWriter().write("{\"message\":\"Invalid credentials\"}");
                }
            } else {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.getWriter().write("{\"message\":\"User not found\"}");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void handleSignup(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User newUser = mapper.readValue(req.getReader(), User.class);
        String hashed = BCrypt.hashpw(newUser.getPassword(), BCrypt.gensalt());
        String sql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, newUser.getUsername());
            ps.setString(2, hashed);
            ps.setString(3, newUser.getRole());
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                int id = keys.getInt(1);
                String token = JwtUtil.generateToken(id, newUser.getRole());
                resp.setStatus(HttpServletResponse.SC_CREATED);
                resp.getWriter().write(mapper.writeValueAsString(
                    new AuthResponse(id, newUser.getUsername(), newUser.getRole(), token)
                ));
            }
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate entry")) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"message\":\"Username already exists\"}");
            } else {
                e.printStackTrace();
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
        }
    }

    static class AuthResponse {
        public int id; public String username; public String role; public String token;
        AuthResponse(int id, String username, String role, String token) {
            this.id = id; this.username = username; this.role = role; this.token = token;
        }
    }
}