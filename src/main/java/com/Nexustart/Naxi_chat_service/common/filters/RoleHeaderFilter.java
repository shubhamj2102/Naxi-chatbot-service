
package com.Nexustart.Naxi_chat_service.common.filters;

import com.Nexustart.Naxi_chat_service.common.dto.UserInfo;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

public class RoleHeaderFilter extends OncePerRequestFilter {

    // Header names injected by API Gateway after JWT validation
    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_EMAIL   = "X-User-Email";
    private static final String HEADER_ROLE    = "X-User-Role";
    private static final String HEADER_STATUS  = "X-User-Status";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // Read headers set by the Gateway
        String userId = request.getHeader(HEADER_USER_ID);
        String email  = request.getHeader(HEADER_EMAIL);
        String role   = request.getHeader(HEADER_ROLE);
        String status = request.getHeader(HEADER_STATUS);

        // Only set authentication when we actually have a principal + role
        if (email != null && role != null) {
            // Spring Security expects authorities to start with "ROLE_"
            SimpleGrantedAuthority authority =
                    new SimpleGrantedAuthority(role.startsWith("ROLE_") ? role : "ROLE_" + role);

            // Local DTO carried as principal (mirrors the claims)
            UserInfo userInfo = new UserInfo(userId, email, role, status);

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(
                            userInfo,
                            null,
                            Collections.singletonList(authority)
                    );

            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        // Continue chain regardless (public endpoints, swagger, etc.)
        filterChain.doFilter(request, response);
    }
}
