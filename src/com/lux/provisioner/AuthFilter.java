package com.lux.provisioner;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Everything except /login requires the provisioner password (env PROVISIONER_PASSWORD). */
@WebFilter("/*")
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest rq, ServletResponse rs, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) rq;
        HttpServletResponse res = (HttpServletResponse) rs;
        String path = req.getServletPath();
        HttpSession s = req.getSession(false);
        boolean ok = s != null && Boolean.TRUE.equals(s.getAttribute("auth"));
        if (path.equals("/login") || ok) { chain.doFilter(rq, rs); return; }
        res.sendRedirect(req.getContextPath() + "/login");
    }

    static boolean passwordMatches(String given) {
        String expected = System.getenv("PROVISIONER_PASSWORD");
        if (expected == null || expected.isEmpty() || given == null) return false; // fail closed
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
