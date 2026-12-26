package com.kinoapp.kino.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.stereotype.Component;

// Writes security events to the log. Only the username and the kind of failure are logged:
// never the event or authentication object, because those can carry the password.
@Slf4j
@Component
public class SecurityEventLogger {

    // Basic auth logs in on every request, so this is DEBUG to keep INFO readable
    @EventListener
    void onLogin(AuthenticationSuccessEvent e) {
        log.debug("Login ok user={}", clean(e.getAuthentication().getName()));
    }

    @EventListener
    void onLoginFailed(AbstractAuthenticationFailureEvent e) {
        log.warn("Login failed user={} reason={}", clean(e.getAuthentication().getName()),
                e.getException().getClass().getSimpleName());
    }

    // Covers both 401 (not logged in) and 403 (logged in, not allowed)
    @EventListener
    void onDenied(AuthorizationDeniedEvent<?> e) {
        String where = e.getObject() instanceof HttpServletRequest req
                ? req.getMethod() + " " + req.getRequestURI() : String.valueOf(e.getObject().getClass());
        log.warn("Access denied user={} {}", clean(e.getAuthentication().get().getName()), where);
    }

    // Only the website has sessions, so only a website logout shows up here
    @EventListener
    void onLogout(LogoutSuccessEvent e) {
        log.info("Logout user={}", clean(e.getAuthentication().getName()));
    }

    // The username comes from the client: strip line breaks (log forging) and cap the length
    private static String clean(String s) {
        String t = s == null ? "" : s.replaceAll("[\\r\\n\\t]", "_");
        return t.length() > 50 ? t.substring(0, 50) + "..." : t;
    }
}
