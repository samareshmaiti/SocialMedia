package com.sam.auth.security;

import com.sam.auth.service.RefreshTokenStoreService;
import com.sam.auth.utility.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private  final JwtUtils jwtUtils;
    private  final RefreshTokenStoreService refreshTokenStoreService;


    public JwtAuthenticationFilter(JwtUtils jwtUtils,RefreshTokenStoreService refreshTokenStoreService) {
        this.jwtUtils = jwtUtils;
        this.refreshTokenStoreService = refreshTokenStoreService;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/v3/api-docs") ||
                path.startsWith("/swagger-ui") ||
                path.startsWith("/swagger-resources") ||
                path.startsWith("/webjars") ||
                path.startsWith("/swagger-ui.html")) {

            filterChain.doFilter(request, response);
            return;
        }
        String header= request.getHeader("Authorization");
        if(header !=null && header.startsWith("Bearer ")){
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtUtils.parseAndValidateClaims(token, Constants.token_type_access);

                if (refreshTokenStoreService.isAccessTokenRevoked(claims.getId())) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Access token has been revoked\"}");
                    return;
                }

                String username = claims.getSubject();
                String role = claims.get("roles", String.class);
                List<SimpleGrantedAuthority> authorities = (role != null && !role.isBlank())
                        ? List.of(new SimpleGrantedAuthority(role))
                        : List.of();

                if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(username, null, authorities);
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            } catch (JwtException ex) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Invalid or expired access token\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
        }
    }

