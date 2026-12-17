package com.knowledgehub.auth.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;
import com.knowledgehub.auth.service.JwtService;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            CustomUserDetailsService userDetailsService
    ){
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")){
            filterChain.doFilter(request,response);
            return;
        }

        String token=authHeader.substring(7);
        if (!jwtService.isTokenValid(token)) {
            filterChain.doFilter(request, response);
            return;
        }
        String userId;

        try{
            userId = jwtService.extractUserId(token);
        }catch(JwtException | IllegalArgumentException exception){
            SecurityContextHolder.clearContext();

            filterChain.doFilter(request,response);
            return;
        }
        UserDetails userDetails;

        try {
            userDetails = userDetailsService.loadUserById(
                    UUID.fromString(userId)
            );
        } catch (UsernameNotFoundException | IllegalArgumentException exception) {
            SecurityContextHolder.clearContext();

            filterChain.doFilter(request, response);
            return;
        }

        if(!userDetails.isEnabled()){
            SecurityContextHolder.clearContext();

            filterChain.doFilter(request,response);
            return;
        }

        if(!userDetails.isAccountNonLocked()){
            SecurityContextHolder.clearContext();

            filterChain.doFilter(request,response);
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null) {

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);
        }

        
        filterChain.doFilter(request, response);
    }
}