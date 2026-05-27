package com.stock.filter;

import com.stock.util.JwtUtil;
import com.auth0.jwt.interfaces.DecodedJWT;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebFilter("/api/*")
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void destroy() {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        // Allow preflight CORS
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // Allow login and signup without token
        String path = req.getRequestURI();
        if (path.contains("/api/auth/login") || path.contains("/api/auth/signup")) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = req.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write("{\"message\":\"Missing token\"}");
            return;
        }

        String token = authHeader.substring(7);
        try {
            DecodedJWT decoded = JwtUtil.verifyToken(token);
            req.setAttribute("userId", decoded.getClaim("userId").asInt());
            req.setAttribute("role", decoded.getClaim("role").asString());
            chain.doFilter(request, response);
        } catch (Exception e) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write("{\"message\":\"Invalid token\"}");
        }
    }
}