package com.vibepilates.config;

import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.security.JwtCookieFilter;
import com.vibepilates.security.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

import static com.vibepilates.security.Perfis.ADMIN;
import static com.vibepilates.security.Perfis.INSTRUTOR;
import static com.vibepilates.security.Perfis.RECEPCIONISTA;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** O login é feito no UsuarioController; isto impede o usuário padrão com senha no log. */
    @Bean
    public UserDetailsService userDetailsService() {
        return nome -> {
            throw new UsernameNotFoundException(nome);
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt, UsuarioRepository usuarios)
            throws Exception {
        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                // o WebSocket é protegido pela checagem de origem e pelo cookie
                .ignoringRequestMatchers("/ws/**"))
            .addFilterBefore(new JwtCookieFilter(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(entregarTokenCsrf(), CsrfFilter.class)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/assets/**", "/favicon.svg", "/favicon.ico", "/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/usuario", "/usuario/login", "/usuario/logout").permitAll()
                .requestMatchers(HttpMethod.GET, "/usuario").hasRole(ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/usuario/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.POST, "/polo/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.PUT, "/polo/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/polo/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.GET, "/matricula").hasAnyRole(ADMIN, RECEPCIONISTA)
                .requestMatchers(HttpMethod.PUT, "/matricula/**").hasAnyRole(ADMIN, RECEPCIONISTA)
                .requestMatchers(HttpMethod.DELETE, "/matricula/**").hasAnyRole(ADMIN, RECEPCIONISTA)
                .requestMatchers(HttpMethod.GET, "/aulas/*/reservas").hasAnyRole(ADMIN, RECEPCIONISTA, INSTRUTOR)
                .requestMatchers(HttpMethod.PUT, "/aulas/*/presencas").hasAnyRole(ADMIN, RECEPCIONISTA, INSTRUTOR)
                .requestMatchers(HttpMethod.GET, "/pagamentos").hasAnyRole(ADMIN, RECEPCIONISTA)
                .requestMatchers(HttpMethod.PUT, "/pagamentos/*/pagar").hasAnyRole(ADMIN, RECEPCIONISTA)
                .requestMatchers("/painel/**").hasAnyRole(ADMIN, RECEPCIONISTA)
                .requestMatchers("/mensagemchat/**").hasRole(ADMIN)
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> erro(res, 401, "Faça login para continuar."))
                .accessDeniedHandler((req, res, ex) -> erro(res, 403, "Você não tem acesso a isto.")))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))
            .requestCache(c -> c.disable())
            .logout(l -> l.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable());

        return http.build();
    }

    private static void erro(HttpServletResponse res, int status, String mensagem) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":\"" + mensagem + "\"}");
    }

    /** O Spring só grava o cookie XSRF-TOKEN quando o token é lido. */
    private static OncePerRequestFilter entregarTokenCsrf() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                CsrfToken token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
                if (token != null) {
                    token.getToken();
                }
                chain.doFilter(req, res);
            }
        };
    }
}
