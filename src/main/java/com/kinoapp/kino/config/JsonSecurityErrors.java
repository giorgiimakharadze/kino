package com.kinoapp.kino.config;

import com.kinoapp.kino.dto.ErrorResponse;
import com.kinoapp.kino.service.Messages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.LocalDateTime;

// 401 and 403 are decided inside Spring Security, before any controller or @RestControllerAdvice runs,
// so they are written here: same JSON shape and language rules as every other API error.
@Component
public class JsonSecurityErrors implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final Messages messages;
    private final LocaleResolver localeResolver;
    private final JsonMapper jsonMapper;

    public JsonSecurityErrors(Messages messages, LocaleResolver localeResolver, JsonMapper jsonMapper) {
        this.messages = messages;
        this.localeResolver = localeResolver;
        this.jsonMapper = jsonMapper;
    }

    // Not logged in, or wrong credentials
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        // Keeps the browser's login popup working for the website's protected pages
        response.setHeader("WWW-Authenticate", "Basic realm=\"Realm\"");
        write(request, response, HttpStatus.UNAUTHORIZED, "error.auth.required");
    }

    // Logged in, but not allowed
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        write(request, response, HttpStatus.FORBIDDEN, "error.auth.denied");
    }

    private void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String key)
            throws IOException {
        // Security runs before Spring MVC sets the language, so resolve it here the same way
        LocaleContext previous = LocaleContextHolder.getLocaleContext();
        LocaleContextHolder.setLocale(localeResolver.resolveLocale(request));
        try {
            ErrorResponse body = new ErrorResponse(LocalDateTime.now(), status.value(), messages.status(status),
                    messages.get(key), request.getRequestURI(), null);
            response.setStatus(status.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            jsonMapper.writeValue(response.getWriter(), body);
        } finally {
            LocaleContextHolder.setLocaleContext(previous);
        }
    }
}
