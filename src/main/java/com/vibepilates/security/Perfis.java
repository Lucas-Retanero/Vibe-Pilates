package com.vibepilates.security;

import org.springframework.security.core.Authentication;

import java.util.Arrays;
import java.util.List;

public final class Perfis {

    public static final String ALUNO = "Aluno";
    public static final String RECEPCIONISTA = "Recepcionista";
    public static final String INSTRUTOR = "Instrutor";
    public static final String ADMIN = "Administrador";

    public static final List<String> TODOS = List.of(ALUNO, RECEPCIONISTA, INSTRUTOR, ADMIN);

    private Perfis() {
    }

    public static boolean tem(Authentication auth, String... perfis) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> Arrays.stream(perfis).anyMatch(p -> a.getAuthority().equals("ROLE_" + p)));
    }
}
