package org.delcom.ifs25046springbootbimbingan.framework.auth;

import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.DomainException;
import org.delcom.ifs25046springbootbimbingan.usecase.AuthUseCase;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Halaman login HTML murni di "/login" (form sudah jadi dari server, tidak butuh JavaScript).
 * Berupa filter servlet agar berjalan sebelum Vaadin, sehingga selector #login-username,
 * #login-password, dan #login-submit selalu ada di HTML yang dikirim server.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LoginController extends OncePerRequestFilter {
    private static final String LOGIN_PATH = "/login";

    private final AuthUseCase authUseCase;

    public LoginController(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if ("/robots.txt".equals(path)) {
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("User-agent: *\nAllow: /\n");
            return;
        }
        if ("/favicon.ico".equals(path)) {
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        if (!LOGIN_PATH.equals(path)) {
            chain.doFilter(request, response);
            return;
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            handleLogin(request, response);
        } else {
            renderForm(request, response);
        }
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            User user = authUseCase.login(request.getParameter("username"), request.getParameter("password"));
            HttpSession session = request.getSession(true);
            session.setAttribute(AuthSession.USER_ID_KEY, user.getId());
            response.sendRedirect(request.getContextPath() + "/");
        } catch (DomainException ex) {
            String message = URLEncoder.encode(ex.getMessage(), StandardCharsets.UTF_8);
            response.sendRedirect(request.getContextPath() + LOGIN_PATH + "?error=" + message);
        }
    }

    private void renderForm(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String error = request.getParameter("error");
        String errorBlock = error == null || error.isBlank()
                ? ""
                : "<p class=\"error\" id=\"login-error\">" + escape(error) + "</p>";
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write(page(errorBlock));
    }

    private static String page(String errorBlock) {
        return """
                <!DOCTYPE html>
                <html lang="id">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>Masuk | Bimbinganta</title>
                  <meta name="description" content="Masuk ke Bimbinganta untuk mengelola bimbingan dan tugas akhir.">
                  <link rel="icon" href="data:,">
                  <style>
                    body { margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center;
                           background: linear-gradient(160deg, #eef2ff, #fdf4ff); font-family: "Segoe UI", system-ui, sans-serif; }
                    .card { display: flex; width: min(960px, 92vw); min-height: 560px; border-radius: 28px; overflow: hidden;
                            background: #fff; box-shadow: 0 25px 60px rgba(17,24,39,.15); }
                    .hero { flex: 1; background: linear-gradient(160deg, #4338ca, #6366f1); color: #fff; padding: 48px;
                            display: flex; flex-direction: column; justify-content: center; gap: 16px; }
                    .hero h1 { font-size: 2.75rem; line-height: 1.1; margin: 0; }
                    .pill { display: inline-block; padding: 8px 18px; border-radius: 999px; background: rgba(255,255,255,.2); font-weight: 700; width: max-content; }
                    form { flex: 1; padding: 48px; display: flex; flex-direction: column; gap: 14px; justify-content: center; }
                    h2 { margin: 0; color: #111827; }
                    label { font-weight: 600; color: #374151; font-size: .9rem; }
                    input { padding: 12px 14px; border: 1px solid #d1d5db; border-radius: 12px; font-size: 1rem; }
                    button { padding: 12px; border: 0; border-radius: 12px; color: #fff; font-weight: 700; font-size: 1rem;
                             background: linear-gradient(135deg, #4f46e5, #7c3aed); cursor: pointer; }
                    .error { color: #b91c1c; background: #fee2e2; padding: 10px 14px; border-radius: 12px; margin: 0; }
                    .muted { color: #6b7280; margin: 0; }
                    a { color: #4f46e5; font-weight: 600; text-align: center; }
                    @media (max-width: 760px) { .card { flex-direction: column; min-height: auto; } .hero, form { padding: 28px; } }
                  </style>
                </head>
                <body>
                  <main class="card">
                    <section class="hero">
                      <span class="pill">Bimbinganta</span>
                      <h1>Selamat datang kembali</h1>
                      <p>Kelola progres bimbingan, revisi, dan tugas akhir dalam satu tempat.</p>
                    </section>
                    <form method="post" action="/login" id="login-form">
                      <h2>Masuk ke akun</h2>
                      <p class="muted">Gunakan akun mahasiswa atau dosen pembimbing</p>
                      %s
                      <label for="login-username">Username</label>
                      <input id="login-username" name="username" type="text" autocomplete="username" required>
                      <label for="login-password">Password</label>
                      <input id="login-password" name="password" type="password" autocomplete="current-password" required>
                      <button id="login-submit" type="submit">Masuk</button>
                      <a href="/register">Belum punya akun? Daftar</a>
                    </form>
                  </main>
                </body>
                </html>
                """.formatted(errorBlock);
    }

    private static boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(AuthSession.USER_ID_KEY) != null;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
