package com.vibepilates.security;

import com.vibepilates.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Autentica pelo cookie. O usuário é relido do banco a cada requisição, então
 * desativar a conta ou mudar o perfil vale na hora.
 */
public class JwtCookieFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final UsuarioRepository usuarios;

    public JwtCookieFilter(JwtService jwt, UsuarioRepository usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            Arrays.stream(cookies)
                    .filter(c -> JwtService.COOKIE.equals(c.getName()))
                    .findFirst()
                    .flatMap(c -> jwt.idDe(c.getValue()))
                    .flatMap(usuarios::findById)
                    .filter(u -> u.isEstado())
                    .ifPresent(u -> {
                        var papeis = List.of(new SimpleGrantedAuthority("ROLE_" + u.getPermissao()));
                        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                        contexto.setAuthentication(
                                new UsernamePasswordAuthenticationToken(u.getIdUsuario(), null, papeis));
                        SecurityContextHolder.setContext(contexto);
                    });
        }
        chain.doFilter(request, response);
    }
}
