package com.lux.provisioner;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final AtomicInteger failures = new AtomicInteger();
    private volatile long lockedUntil = 0;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("text/html;charset=UTF-8");
        res.getWriter().write(page(req, ""));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("text/html;charset=UTF-8");
        if (System.currentTimeMillis() < lockedUntil) { res.getWriter().write(page(req, "Too many attempts. Wait a minute.")); return; }
        if (AuthFilter.passwordMatches(req.getParameter("password"))) {
            failures.set(0);
            req.getSession(true); req.changeSessionId();
            HttpSession s = req.getSession(true);
            s.setAttribute("auth", Boolean.TRUE);
            s.setMaxInactiveInterval(8 * 60 * 60);
            res.sendRedirect(req.getContextPath() + "/");
        } else {
            if (failures.incrementAndGet() >= 5) { lockedUntil = System.currentTimeMillis() + 60_000; failures.set(0); }
            res.getWriter().write(page(req, "Incorrect password."));
        }
    }

    private String page(HttpServletRequest req, String msg) {
        return "<!DOCTYPE html><html><head><meta charset=UTF-8><meta name=viewport content='width=device-width,initial-scale=1'>"
            + "<title>Provisioner login</title><style>body{font-family:system-ui;background:#0f1b2d;color:#fff;display:grid;place-items:center;height:100vh;margin:0}"
            + "form{background:#fff;color:#1a2332;padding:32px;border-radius:12px;width:300px}input,button{width:100%;padding:10px;margin-top:12px;box-sizing:border-box}"
            + "button{background:#c9a84c;border:0;font-weight:700;cursor:pointer}.e{color:#b00020;font-size:14px}</style></head><body>"
            + "<form method=post action='" + req.getContextPath() + "/login'><h2>Client Provisioner</h2>"
            + "<div class=e>" + msg + "</div><input type=password name=password placeholder=Password autofocus><button>Sign in</button></form></body></html>";
    }
}
