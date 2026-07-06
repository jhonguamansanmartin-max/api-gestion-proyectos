package com.krakedev.proyectos.services;

import org.springframework.stereotype.Service;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Service
public class TokenBlacklistService {

    private final Set<String> tokensRevocados = Collections.synchronizedSet(new HashSet<>());

    public void revocar(String token) {
        tokensRevocados.add(token);
    }

    public boolean estaRevocado(String token) {
        return tokensRevocados.contains(token);
    }
}
