# Spring Security + JWT + Roles Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Añadir Spring Security + JWT + BCrypt + control de roles al Sistema de Gestión de Proyectos (Parte 1).

**Architecture:** Copiar base de Parte 1, agregar capa de seguridad stateless con JWT firmado HMAC256. Filtro `OncePerRequestFilter` intercepta cada request, valida token y setea `SecurityContextHolder`. Logout implementado con blacklist en memoria (`ConcurrentHashSet`).

**Tech Stack:** Spring Boot 3.3.5, Java 21, PostgreSQL, jbcrypt 0.4, auth0 java-jwt 4.4.0, spring-boot-starter-security

---

### Task 0: Copiar estructura Parte 1 al repo destino

**Files:**
- Create: toda la estructura src/ + pom.xml desde parte1-temp

- [ ] **Step 1: Copiar src y pom.xml**

```powershell
$src = "D:\documentos\trabajos backend\parte1-temp"
$dst = "D:\documentos\trabajos backend\Taller-Pr-ctico-Parte-2-Securizaci-n-Profesional-de-APIs-con-Spring-Security-JWT-y-Roles"
Copy-Item -Path "$src\src" -Destination $dst -Recurse -Force
Copy-Item -Path "$src\pom.xml" -Destination $dst -Force
```

---

### Task 1: Actualizar pom.xml con nuevas dependencias

**Files:**
- Modify: `pom.xml`

- [ ] **Step 1: Agregar dependencias jbcrypt, java-jwt, spring-security dentro de `<dependencies>`**

```xml
<dependency>
    <groupId>org.mindrot</groupId>
    <artifactId>jbcrypt</artifactId>
    <version>0.4</version>
</dependency>
<dependency>
    <groupId>com.auth0</groupId>
    <artifactId>java-jwt</artifactId>
    <version>4.4.0</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

---

### Task 2: Actualizar application.properties

**Files:**
- Modify: `src/main/resources/application.properties`

- [ ] **Step 1: Agregar secreto JWT**

```properties
jwt.secret=mi-secreto-super-seguro-para-firma-jwt-2024
```

---

### Task 3: Crear entidad Usuario.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/entidades/Usuario.java`

- [ ] **Step 1: Crear entidad JPA mapeada a tabla `usuarios`**

```java
package com.krakedev.proyectos.entidades;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(nullable = false, length = 20)
    private String rol;

    public Usuario() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
}
```

---

### Task 4: Crear UsuarioRepository.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/repositories/UsuarioRepository.java`

- [ ] **Step 1: Crear repositorio JPA con findByUsername**

```java
package com.krakedev.proyectos.repositories;

import com.krakedev.proyectos.entidades.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByUsername(String username);
}
```

---

### Task 5: Crear UsuarioService.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/services/UsuarioService.java`

- [ ] **Step 1: Crear servicio con registro (BCrypt hash) y autenticación (BCrypt check)**

```java
package com.krakedev.proyectos.services;

import com.krakedev.proyectos.entidades.Usuario;
import com.krakedev.proyectos.repositories.UsuarioRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    public Usuario registrar(String username, String password, String rol) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
        usuario.setRol(rol);
        return usuarioRepository.save(usuario);
    }

    public Optional<Usuario> autenticar(String username, String password) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
        if (usuarioOpt.isPresent() && BCrypt.checkpw(password, usuarioOpt.get().getPassword())) {
            return usuarioOpt;
        }
        return Optional.empty();
    }
}
```

---

### Task 6: Crear JwtUtil.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/security/JwtUtil.java`

- [ ] **Step 1: Crear motor de firma JWT con HMAC256, expiry 1h**

```java
package com.krakedev.proyectos.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    private static final long EXPIRATION_MS = 3600000; // 1 hora

    public String generarToken(String username, String rol) {
        return JWT.create()
                .withSubject(username)
                .withClaim("rol", rol)
                .withIssuedAt(new Date())
                .withExpiresAt(new Date(System.currentTimeMillis() + EXPIRATION_MS))
                .sign(Algorithm.HMAC256(secret));
    }

    public DecodedJWT verificarToken(String token) throws JWTVerificationException {
        return JWT.require(Algorithm.HMAC256(secret))
                .build()
                .verify(token);
    }
}
```

---

### Task 7: Crear TokenBlacklistService.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/services/TokenBlacklistService.java`

- [ ] **Step 1: Crear blacklist en memoria con ConcurrentHashSet**

```java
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
```

---

### Task 8: Crear AuthController.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/controllers/AuthController.java`

- [ ] **Step 1: Crear controller con /registrar, /login, /logout, /perfil**

```java
package com.krakedev.proyectos.controllers;

import com.krakedev.proyectos.entidades.Usuario;
import com.krakedev.proyectos.security.JwtUtil;
import com.krakedev.proyectos.services.TokenBlacklistService;
import com.krakedev.proyectos.services.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklistService blacklistService;

    @PostMapping("/registrar")
    public ResponseEntity<?> registrar(@RequestBody Map<String, String> body) {
        try {
            String username = body.get("username");
            String password = body.get("password");
            String rol = body.get("rol");
            Usuario nuevo = usuarioService.registrar(username, password, rol);
            return ResponseEntity.ok(Map.of(
                "id", nuevo.getId(),
                "username", nuevo.getUsername(),
                "rol", nuevo.getRol()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        Optional<Usuario> usuarioOpt = usuarioService.autenticar(username, password);
        if (usuarioOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Credenciales inválidas"));
        }
        Usuario usuario = usuarioOpt.get();
        String token = jwtUtil.generarToken(usuario.getUsername(), usuario.getRol());
        return ResponseEntity.ok(Map.of("token", token));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Token no proporcionado"));
        }
        String token = authHeader.substring(7);
        blacklistService.revocar(token);
        return ResponseEntity.ok(Map.of("mensaje", "Sesión cerrada correctamente"));
    }

    @GetMapping("/perfil")
    public ResponseEntity<?> perfil() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(Map.of("username", username));
    }
}
```

---

### Task 9: Crear JwtAuthenticationFilter.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/security/JwtAuthenticationFilter.java`

- [ ] **Step 1: Crear filtro OncePerRequestFilter que valida JWT y setea SecurityContext**

```java
package com.krakedev.proyectos.security;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.krakedev.proyectos.services.TokenBlacklistService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklistService blacklistService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            if (!blacklistService.estaRevocado(token)) {
                try {
                    DecodedJWT decoded = jwtUtil.verificarToken(token);
                    String username = decoded.getSubject();
                    String rol = decoded.getClaim("rol").asString();

                    SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + rol);
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(username, null, List.of(authority));

                    SecurityContextHolder.getContext().setAuthentication(auth);
                } catch (JWTVerificationException e) {
                    SecurityContextHolder.clearContext();
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
```

---

### Task 10: Crear SecurityConfig.java

**Files:**
- Create: `src/main/java/com/krakedev/proyectos/security/SecurityConfig.java`

- [ ] **Step 1: Crear configuración con rutas públicas, filtro JWT, y @EnableMethodSecurity**

```java
package com.krakedev.proyectos.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/registrar", "/api/auth/login").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

---

### Task 11: Agregar @PreAuthorize a ProyectoController.java

**Files:**
- Modify: `src/main/java/com/krakedev/proyectos/controllers/ProyectoController.java`

- [ ] **Step 1: Agregar import y anotaciones @PreAuthorize**

Agregar import:
```java
import org.springframework.security.access.prepost.PreAuthorize;
```

Agregar sobre método `save` (POST):
```java
@PreAuthorize("hasRole('ADMIN')")
```

Agregar sobre método `delete` (DELETE):
```java
@PreAuthorize("hasRole('ADMIN')")
```

Agregar sobre método `findAll` (GET "/"):
```java
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
```

---

### Task 12: Agregar @PreAuthorize a EmpleadoController.java

**Files:**
- Modify: `src/main/java/com/krakedev/proyectos/controllers/EmpleadoController.java`

- [ ] **Step 1: Agregar import y anotación en listarEmpleados (findAll)**

Agregar import:
```java
import org.springframework.security.access.prepost.PreAuthorize;
```

Agregar sobre método `findAll` (GET "/"):
```java
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
```

---

### Task 13: Agregar @PreAuthorize a TareaController.java

**Files:**
- Modify: `src/main/java/com/krakedev/proyectos/controllers/TareaController.java`

- [ ] **Step 1: Agregar import y anotaciones**

Agregar import:
```java
import org.springframework.security.access.prepost.PreAuthorize;
```

Agregar sobre método `save` (POST):
```java
@PreAuthorize("hasRole('ADMIN')")
```

Agregar sobre método `findAll` (GET "/"):
```java
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
```

---

### Task 14: Crear tabla usuarios en PostgreSQL

- [ ] **Step 1: Ejecutar SQL en proyectos_db**

```sql
CREATE TABLE usuarios (
    id SERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    rol VARCHAR(20) NOT NULL
);
```

---

### Task 15: Verificar compilación

- [ ] **Step 1: Compilar proyecto**

```powershell
cd "D:\documentos\trabajos backend\Taller-Pr-ctico-Parte-2-Securizaci-n-Profesional-de-APIs-con-Spring-Security-JWT-y-Roles"
mvn clean compile
```

Expected: `BUILD SUCCESS`
