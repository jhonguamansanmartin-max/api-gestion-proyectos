package com.krakedev.proyectos.config;

import com.krakedev.proyectos.repositories.UsuarioRepository;
import com.krakedev.proyectos.services.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Crea el primer usuario ADMIN a partir de variables de entorno. */
@Component
public class AdminInicial implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final String username;
    private final String password;

    public AdminInicial(UsuarioRepository usuarioRepository, UsuarioService usuarioService,
                        @Value("${app.admin.username:}") String username,
                        @Value("${app.admin.password:}") String password) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (username.isBlank() || password.isBlank()) {
            return;
        }
        if (usuarioRepository.findByUsername(username).isEmpty()) {
            usuarioService.registrar(username, password, "ADMIN");
        }
    }
}
