package com.vibepilates.config;

import com.vibepilates.model.Usuario;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.security.Perfis;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Date;

/** Cria o primeiro administrador a partir de ADMIN_EMAIL e ADMIN_SENHA, se informados. */
@Component
public class AdminInicial implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String email;
    private final String senha;

    public AdminInicial(UsuarioRepository usuarios, PasswordEncoder encoder,
                        @Value("${app.admin.email:}") String email,
                        @Value("${app.admin.senha:}") String senha) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase();
        this.senha = senha;
    }

    @Override
    public void run(String... args) {
        if (email.isEmpty() || senha.length() < 8 || usuarios.findByEmail(email).isPresent()) {
            return;
        }
        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(email);
        admin.setSenha(encoder.encode(senha));
        admin.setPermissao(Perfis.ADMIN);
        admin.setDataCad(new Date());
        usuarios.save(admin);
    }
}
