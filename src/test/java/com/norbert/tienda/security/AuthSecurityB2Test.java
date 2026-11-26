package com.norbert.tienda.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.BoletaRepository;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.DetalleBoletaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityB2Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private BoletaRepository boletaRepository;

    @Autowired
    private DetalleBoletaRepository detalleBoletaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void limpiarBaseDeDatos() {
        detalleBoletaRepository.deleteAll();
        boletaRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("1. POST /api/v1/auth/register ignora rol malicioso, crea CLIENTE, retorna 201 + JWT valido y no expone contrasena")
    void deberiaRegistrarClienteIgnorandoRolEnviadoYSinExponerContrasena() throws Exception {
        String rawPayload = """
                {
                  "run": "18.123.456-7",
                  "nombre": "Catalina",
                  "apellido": "Rojas",
                  "correo": "Catalina.Rojas@Norbert.cl",
                  "contrasena": "MiPasswordSegura123",
                  "direccion": "Av. Providencia 999",
                  "rol": "ADMINISTRADOR"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnMs").value(3600000))
                .andExpect(jsonPath("$.usuario.correo").value("catalina.rojas@norbert.cl"))
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.usuario.activo").value(true))
                .andExpect(jsonPath("$.usuario.contrasena").doesNotExist())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).doesNotContain("contrasena");
        assertThat(responseBody).doesNotContain("MiPasswordSegura123");

        JsonNode json = objectMapper.readTree(responseBody);
        String token = json.get("token").asText();
        Long userId = json.get("usuario").get("id").asLong();

        assertThat(jwtService.extraerCorreo(token)).isEqualTo("catalina.rojas@norbert.cl");
        assertThat(jwtService.extraerRol(token)).isEqualTo("CLIENTE");
        assertThat(jwtService.extraerUserId(token)).isEqualTo(userId);

        Usuario guardado = usuarioRepository.findByCorreoIgnoreCase("catalina.rojas@norbert.cl").orElseThrow();
        assertThat(guardado.getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(guardado.getContrasena()).isNotEqualTo("MiPasswordSegura123");
        assertThat(passwordEncoder.matches("MiPasswordSegura123", guardado.getContrasena())).isTrue();
    }

    @Test
    @DisplayName("2. POST /api/v1/auth/register con correo duplicado responde 409 Conflict con ErrorResponse")
    void deberiaRetornar409CuandoCorreoYaEstaRegistrado() throws Exception {
        crearUsuario("duplicado@norbert.cl", "Clave123!", Rol.CLIENTE, true);

        String payload = """
                {
                  "nombre": "Otro",
                  "apellido": "Usuario",
                  "correo": "DUPLICADO@NORBERT.CL",
                  "contrasena": "OtraClave123!"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"))
                .andExpect(jsonPath("$.validationErrors").doesNotExist());
    }

    @Test
    @DisplayName("3. POST /api/v1/auth/register con correo invalido y contrasena corta responde 400 con validationErrors")
    void deberiaRetornar400ConValidationErrorsCuandoPayloadEsInvalido() throws Exception {
        String payloadInvalido = """
                {
                  "nombre": "Sofia",
                  "apellido": "Lagos",
                  "correo": "correo-sin-arroba",
                  "contrasena": "123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"))
                .andExpect(jsonPath("$.validationErrors.correo").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.contrasena").isNotEmpty());
    }

    @Test
    @DisplayName("4. POST /api/v1/auth/login con credenciales validas responde 200 OK y emite JWT con claims correctos")
    void deberiaAutenticarUsuarioValidoYEmitirJwtConClaimsEsperados() throws Exception {
        Usuario vendedor = crearUsuario("vendedor.test@norbert.cl", "Vendedor123!", Rol.VENDEDOR, true);

        String payload = """
                {
                  "correo": "vendedor.test@norbert.cl",
                  "contrasena": "Vendedor123!"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnMs").value(3600000))
                .andExpect(jsonPath("$.usuario.id").value(vendedor.getId()))
                .andExpect(jsonPath("$.usuario.correo").value("vendedor.test@norbert.cl"))
                .andExpect(jsonPath("$.usuario.rol").value("VENDEDOR"))
                .andExpect(jsonPath("$.usuario.contrasena").doesNotExist())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.get("token").asText();

        assertThat(jwtService.extraerCorreo(token)).isEqualTo("vendedor.test@norbert.cl");
        assertThat(jwtService.extraerRol(token)).isEqualTo("VENDEDOR");
        assertThat(jwtService.extraerUserId(token)).isEqualTo(vendedor.getId());
    }

    @Test
    @DisplayName("5. POST /api/v1/auth/login con contrasena incorrecta o usuario inactivo responde 401 con ErrorResponse")
    void deberiaRetornar401EnLoginConContrasenaIncorrectaOUsuarioInactivo() throws Exception {
        crearUsuario("activo@norbert.cl", "ClaveCorrecta123", Rol.CLIENTE, true);
        crearUsuario("inactivo@norbert.cl", "ClaveCorrecta123", Rol.CLIENTE, false);

        String wrongPasswordPayload = """
                {
                  "correo": "activo@norbert.cl",
                  "contrasena": "ClaveEquivocada"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPasswordPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/auth/login"));

        String inactiveUserPayload = """
                {
                  "correo": "inactivo@norbert.cl",
                  "contrasena": "ClaveCorrecta123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactiveUserPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/auth/login"));
    }

    @Test
    @DisplayName("6. GET /api/v1/auth/me responde 200 con token valido y 401 sin token, con token malformado o expirado")
    void deberiaProtegerEndpointMeCorrectamente() throws Exception {
        Usuario admin = crearUsuario("admin.me@norbert.cl", "Admin123!", Rol.ADMINISTRADOR, true);
        String tokenValido = jwtService.generarToken(admin);
        String tokenExpirado = jwtService.generarTokenConExpiracion(admin, -60_000L);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenValido))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(admin.getId()))
                .andExpect(jsonPath("$.correo").value("admin.me@norbert.cl"))
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.contrasena").doesNotExist());

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/me"));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token.invalido.manipulado"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/me"));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenExpirado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/me"));
    }

    @Test
    @DisplayName("7. POST /api/v1/auth/refresh con token valido retorna 200 y nuevo JWT; sin token retorna 401")
    void deberiaRenovarTokenConBearerValidoYRechazarSinToken() throws Exception {
        Usuario cliente = crearUsuario("refresh.cliente@norbert.cl", "Cliente123!", Rol.CLIENTE, true);
        String tokenOriginal = jwtService.generarToken(cliente);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOriginal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnMs").value(3600000))
                .andExpect(jsonPath("$.usuario.id").value(cliente.getId()))
                .andExpect(jsonPath("$.usuario.correo").value("refresh.cliente@norbert.cl"))
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"))
                .andReturn();

        String tokenRenovado = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();

        assertThat(jwtService.extraerCorreo(tokenRenovado)).isEqualTo("refresh.cliente@norbert.cl");
        assertThat(jwtService.extraerRol(tokenRenovado)).isEqualTo("CLIENTE");
        assertThat(jwtService.extraerUserId(tokenRenovado)).isEqualTo(cliente.getId());

        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/refresh"));
    }

    @Test
    @DisplayName("8. Endpoints de Swagger (/v3/api-docs y /swagger-ui/index.html) son accesibles sin token")
    void deberiaPermitirAccesoPublicoASwaggerYOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Norbert Makeup - API REST Fullstack II")))
                .andExpect(content().string(containsString("bearerAuth")));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    private Usuario crearUsuario(String correo, String contrasenaPlano, Rol rol, boolean activo) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .nombre("Nombre")
                .apellido("Prueba")
                .correo(correo)
                .contrasena(passwordEncoder.encode(contrasenaPlano))
                .direccion("Santiago Centro")
                .rol(rol)
                .activo(activo)
                .build());
    }
}
