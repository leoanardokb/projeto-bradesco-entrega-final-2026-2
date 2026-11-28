package com.example.demo.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.example.demo.exception.ErrorResponse;
import tools.jackson.databind.ObjectMapper;

/** Impede acesso anonimo a TODAS as rotas /api, inclusive por requisicoes fora do front-end. */
@Component
public class ApiAuthenticationFilter extends OncePerRequestFilter {
    private final ObjectProvider<AuthService> serviceProvider;
    private final ObjectMapper mapper;

    public ApiAuthenticationFilter(ObjectProvider<AuthService> serviceProvider, ObjectMapper mapper) {
        this.serviceProvider = serviceProvider;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean api = path.startsWith("/api/");
        boolean publico = "POST".equals(request.getMethod()) &&
                (path.equals("/api/auth/login") || path.equals("/api/auth/register"));
        if (!api || publico || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        try {
            UsuarioResponse usuario = serviceProvider.getObject().identificar(AuthService.obterToken(request.getHeader("Authorization")));
            request.setAttribute("usuarioAutenticado", usuario);
        } catch (AutenticacaoException e) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType("application/json;charset=UTF-8");
            response.setHeader("Cache-Control", "no-store");
            mapper.writeValue(response.getWriter(), ErrorResponse.of(401, "Nao autenticado", e.getMessage()));
            return;
        }
        // Evita cache de conteudo financeiro ou de perfil do usuario.
        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }
}
