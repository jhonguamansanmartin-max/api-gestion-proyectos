package com.krakedev.proyectos;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SeguridadApiTest {

    private static final String PROYECTO =
            "{\"nombre\":\"Portal\",\"descripcion\":\"Demo\",\"fechaInicio\":\"2026-01-15\"}";

    @Autowired
    private MockMvc mvc;

    private String credenciales(String usuario, String clave) {
        return "{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\",\"rol\":\"ADMIN\"}";
    }

    private void registrar(String usuario) throws Exception {
        mvc.perform(post("/api/auth/registrar").contentType(MediaType.APPLICATION_JSON)
                .content(credenciales(usuario, "clave123"))).andExpect(status().isOk());
    }

    private String token(String usuario, String clave) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(usuario, clave)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/proyectos/")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoDevuelve401() throws Exception {
        mvc.perform(get("/api/proyectos/").header("Authorization", "Bearer no.es.valido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void claveIncorrectaDevuelve401() throws Exception {
        registrar("ana");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credenciales("ana", "otra"))).andExpect(status().isUnauthorized());
    }

    @Test
    void elRegistroPublicoNoPuedeCrearAdministradores() throws Exception {
        mvc.perform(post("/api/auth/registrar").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales("intruso", "clave123")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("USER"));
    }

    @Test
    void usuarioPuedeListarPeroNoCrearProyectos() throws Exception {
        registrar("luis");
        String token = token("luis", "clave123");
        mvc.perform(get("/api/proyectos/").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(post("/api/proyectos/").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(PROYECTO)).andExpect(status().isForbidden());
    }

    @Test
    void administradorPuedeCrearProyectos() throws Exception {
        mvc.perform(post("/api/proyectos/").header("Authorization", token("admin", "admin-de-prueba"))
                        .contentType(MediaType.APPLICATION_JSON).content(PROYECTO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Portal"));
    }

    @Test
    void elTokenDejaDeServirDespuesDelLogout() throws Exception {
        registrar("eva");
        String token = token("eva", "clave123");
        mvc.perform(post("/api/auth/logout").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/perfil").header("Authorization", token)).andExpect(status().isUnauthorized());
    }
}
