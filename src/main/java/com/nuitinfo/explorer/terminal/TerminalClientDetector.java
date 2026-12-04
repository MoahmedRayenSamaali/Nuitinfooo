package com.nuitinfo.explorer.terminal;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Detects whether an incoming HTTP request originates from a terminal/CLI client
 * (e.g., curl, wget, HTTPie) or explicitly requests terminal/html format.
 */
@Component
public class TerminalClientDetector {

    private static final List<String> TERMINAL_USER_AGENTS = List.of(
            "curl",
            "wget",
            "httpie",
            "xh/",
            "python-requests",
            "python-urllib",
            "go-http-client",
            "libwww-perl",
            "fetch/",
            "powershell",
            "windows-powershell"
    );

    private static final List<String> EXCLUDED_PREFIXES = List.of(
            "/api/",
            "/ws/",
            "/swagger-ui",
            "/v3/api-docs",
            "/actuator",
            "/h2-console"
    );

    public boolean isExcludedPath(String path) {
        if (path == null) {
            return false;
        }
        for (String prefix : EXCLUDED_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    public boolean isTerminalRequest(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String path = request.getRequestURI();
        if (isExcludedPath(path)) {
            return false;
        }

        String format = request.getParameter("format");
        if ("terminal".equalsIgnoreCase(format)) {
            return true;
        }
        if ("html".equalsIgnoreCase(format)) {
            return false;
        }

        String accept = request.getHeader("Accept");
        if (accept != null && accept.toLowerCase(Locale.ROOT).contains("text/html")) {
            return false;
        }

        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null) {
            String uaLower = userAgent.toLowerCase(Locale.ROOT);
            for (String token : TERMINAL_USER_AGENTS) {
                if (uaLower.contains(token)) {
                    return true;
                }
            }
        }

        return accept != null && accept.toLowerCase(Locale.ROOT).contains("text/plain");
    }
}
