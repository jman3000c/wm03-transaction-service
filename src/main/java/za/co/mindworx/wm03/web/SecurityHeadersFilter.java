package za.co.mindworx.wm03.web;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Adds {@code X-Content-Type-Options: nosniff} to every response, including error responses and
 * the Actuator health endpoint, so a browser never guesses a content type other than the one the
 * API declares (WM04 defect DEF-01, ZAP rule 10021, CWE-693).
 *
 * <p>The header is set before the rest of the chain runs, so it is present whatever status the
 * controller or the exception handler returns.</p>
 *
 * @author MANDLA_JIANE
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityHeadersFilter extends OncePerRequestFilter {

    /** Header name checked by ZAP rule 10021. */
    static final String CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";

    /** Created by Spring. */
    public SecurityHeadersFilter() {
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader(CONTENT_TYPE_OPTIONS, "nosniff");
        chain.doFilter(request, response);
    }
}
