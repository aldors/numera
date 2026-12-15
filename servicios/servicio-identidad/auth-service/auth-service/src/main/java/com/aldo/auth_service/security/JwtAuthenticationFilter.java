package com.aldo.auth_service.security;

import java.io.IOException;
import java.util.UUID;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

	@Override
	protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
			throws ServletException, IOException {

        Authentication autenticacionActual = SecurityContextHolder.getContext().getAuthentication();

        if (autenticacionActual != null) {
            filterChain.doFilter(request, response);
            return;
        }
		
        final String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);

        try {

            Claims claims = jwtService.extractClaims(token);

            String tokenType = claims.get("type", String.class);
            
            if (!"access".equals(tokenType)) {
                filterChain.doFilter(request, response);
                return;
            }

            UUID IdUsuario = jwtService.extraerIdUsuario(token);
        
            UsuarioPrincipal usuario = userDetailsService.loadById(IdUsuario);

            if (usuario.isEnabled() && jwtService.isValid(claims, usuario, "access")) {

                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
    
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
    
                SecurityContextHolder.getContext().setAuthentication(auth);    
            }



        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
	}
    
}
