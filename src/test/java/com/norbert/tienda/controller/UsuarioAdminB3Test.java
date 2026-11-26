package com.norbert.tienda.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.model.DetalleBoleta;
import com.norbert.tienda.model.EstadoBoleta;
import com.norbert.tienda.model.Producto;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.BoletaRepository;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.DetalleBoletaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import com.norbert.tienda.security.JwtService;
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

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsuarioAdminB3Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private BoletaRepository boletaRepository;

    @Autowired
    private DetalleBoletaRepository detalleBoletaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private Usuario admin;
    private Usuario vendedor;
    private Usuario cliente;
    private String adminToken;
    private String vendedorToken;
    private String clienteToken;

    @BeforeEach
    void prepararDatosBase() {
        detalleBoletaRepository.deleteAll();
        boletaRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = crearUsuario("11.111.111-1", "admin.u@norbert.cl", Rol.ADMINISTRADOR);
        vendedor = crearUsuario("12.222.222-2", "vendedor.u@norbert.cl", Rol.VENDEDOR);
        cliente = crearUsuario("13.333.333-3", "cliente.u@norbert.cl", Rol.CLIENTE);

        adminToken = jwtService.generarToken(admin);
        vendedorToken = jwtService.generarToken(vendedor);
        clienteToken = jwtService.generarToken(cliente);
    }

    @Test
    @DisplayName("7. ADMINISTRADOR ejecuta CRUD completo sobre /api/v1/usuarios sin exponer contrasena en ninguna respuesta")
    void deberiaEjecutarCrudCompletoDeUsuariosSinExponerContrasena() throws Exception {
        String crearPayload = """
                {
                  "run": "19.876.543-2",
                  "nombre": "Javiera",
                  "apellido": "Fuentes",
                  "correo": "Javiera.Fuentes@Norbert.cl",
                  "contrasena": "VendedorSuperSecreto1",
                  "direccion": "Av. Las Condes 500",
                  "rol": "VENDEDOR"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.correo").value("javiera.fuentes@norbert.cl"))
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.fechaCreacion").isNotEmpty())
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andReturn();

        String createBody = createResult.getResponse().getContentAsString();
        assertThat(createBody).doesNotContain("contrasena");
        assertThat(createBody).doesNotContain("VendedorSuperSecreto1");

        Long nuevoId = objectMapper.readTree(createBody).get("id").asLong();

        // Listar -> 200 y sin contrasena
        MvcResult listResult = mockMvc.perform(get("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andReturn();
        assertThat(listResult.getResponse().getContentAsString()).doesNotContain("contrasena");

        // Detalle -> 200 y sin contrasena
        MvcResult detailResult = mockMvc.perform(get("/api/v1/usuarios/{id}", nuevoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("javiera.fuentes@norbert.cl"))
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andReturn();
        assertThat(detailResult.getResponse().getContentAsString()).doesNotContain("contrasena");

        // Actualizar sin enviar contrasena (conserva hash actual) y cambiando rol a CLIENTE -> 200
        String hashOriginal = usuarioRepository.findById(nuevoId).orElseThrow().getContrasena();
        String updateSinPassPayload = """
                {
                  "run": "19.876.543-2",
                  "nombre": "Javiera Paz",
                  "apellido": "Fuentes",
                  "correo": "javiera.actualizada@norbert.cl",
                  "direccion": "Av. Kennedy 1000",
                  "rol": "CLIENTE",
                  "activo": true
                }
                """;
        MvcResult updateResult = mockMvc.perform(put("/api/v1/usuarios/{id}", nuevoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateSinPassPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Javiera Paz"))
                .andExpect(jsonPath("$.correo").value("javiera.actualizada@norbert.cl"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andReturn();
        assertThat(updateResult.getResponse().getContentAsString()).doesNotContain("contrasena");
        assertThat(usuarioRepository.findById(nuevoId).orElseThrow().getContrasena()).isEqualTo(hashOriginal);

        // Actualizar enviando nueva contrasena -> re-hashea con BCrypt
        String updateConPassPayload = """
                {
                  "run": "19.876.543-2",
                  "nombre": "Javiera Paz",
                  "apellido": "Fuentes",
                  "correo": "javiera.actualizada@norbert.cl",
                  "contrasena": "NuevaClaveSegura99",
                  "direccion": "Av. Kennedy 1000",
                  "rol": "VENDEDOR",
                  "activo": true
                }
                """;
        mockMvc.perform(put("/api/v1/usuarios/{id}", nuevoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateConPassPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"));

        Usuario actualizado = usuarioRepository.findById(nuevoId).orElseThrow();
        assertThat(passwordEncoder.matches("NuevaClaveSegura99", actualizado.getContrasena())).isTrue();

        // Eliminar usuario sin boletas -> 204 y eliminacion fisica
        mockMvc.perform(delete("/api/v1/usuarios/{id}", nuevoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(usuarioRepository.existsById(nuevoId)).isFalse();
    }

    @Test
    @DisplayName("8. VENDEDOR y CLIENTE reciben 403 en /api/v1/usuarios; anonimo recibe 401")
    void deberiaRestringirAccesoAUsuariosSoloParaAdministrador() throws Exception {
        String payload = """
                {
                  "nombre": "Test",
                  "apellido": "User",
                  "correo": "nuevo.test@norbert.cl",
                  "contrasena": "Password123",
                  "rol": "CLIENTE",
                  "activo": true
                }
                """;

        for (String token : new String[]{vendedorToken, clienteToken}) {
            mockMvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/usuarios/{id}", cliente.getId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/usuarios")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/v1/usuarios/{id}", cliente.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/v1/usuarios/{id}", cliente.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        // Anonimo -> 401
        mockMvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/usuarios/{id}", cliente.getId())).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("9. Duplicados correo/RUN retornan 409 y auto-eliminacion / auto-degradacion del admin retornan 400")
    void deberiaValidarDuplicadosYProtegerAutogestionDelAdministrador() throws Exception {
        // Correo duplicado -> 409
        String correoDuplicado = """
                {
                  "run": "15.555.555-5",
                  "nombre": "Otro",
                  "apellido": "Usuario",
                  "correo": "CLIENTE.U@NORBERT.CL",
                  "contrasena": "Password123",
                  "rol": "CLIENTE"
                }
                """;
        mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(correoDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // RUN duplicado -> 409
        String runDuplicado = """
                {
                  "run": "12.222.222-2",
                  "nombre": "Otro",
                  "apellido": "Usuario",
                  "correo": "unico@norbert.cl",
                  "contrasena": "Password123",
                  "rol": "VENDEDOR"
                }
                """;
        mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(runDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Auto-eliminacion del admin -> 400
        mockMvc.perform(delete("/api/v1/usuarios/{id}", admin.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Auto-degradacion de rol -> 400
        String autoDegradacion = """
                {
                  "run": "11.111.111-1",
                  "nombre": "Admin",
                  "apellido": "Principal",
                  "correo": "admin.u@norbert.cl",
                  "rol": "VENDEDOR",
                  "activo": true
                }
                """;
        mockMvc.perform(put("/api/v1/usuarios/{id}", admin.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(autoDegradacion))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Auto-desactivacion -> 400
        String autoDesactivacion = """
                {
                  "run": "11.111.111-1",
                  "nombre": "Admin",
                  "apellido": "Principal",
                  "correo": "admin.u@norbert.cl",
                  "rol": "ADMINISTRADOR",
                  "activo": false
                }
                """;
        mockMvc.perform(put("/api/v1/usuarios/{id}", admin.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(autoDesactivacion))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("10. DELETE usuario sobre cliente con boletas asociadas lo desactiva logicamente preservando sus boletas")
    void deberiaDesactivarUsuarioConBoletasPreservandoHistorial() throws Exception {
        Categoria categoria = categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre("Labios")
                .activa(true)
                .build());
        Producto producto = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Labial Rojo")
                .marca("Norbert")
                .precio(new BigDecimal("4999.00"))
                .stock(20)
                .activo(true)
                .categoria(categoria)
                .build());

        Boleta boleta = Boleta.builder()
                .numeroBoleta("BOL-20261126-USR00001")
                .usuario(cliente)
                .total(new BigDecimal("4999.00"))
                .estado(EstadoBoleta.PENDIENTE)
                .nombreCliente("Cliente")
                .apellidosCliente("Con Boleta")
                .correoCliente("cliente.u@norbert.cl")
                .calle("Calle Falsa 123")
                .region("Metropolitana")
                .comuna("Nunoa")
                .build();
        boleta.agregarDetalle(DetalleBoleta.builder()
                .producto(producto)
                .cantidad(1)
                .precioUnitario(new BigDecimal("4999.00"))
                .subtotal(new BigDecimal("4999.00"))
                .build());
        Boleta boletaGuardada = boletaRepository.saveAndFlush(boleta);

        mockMvc.perform(delete("/api/v1/usuarios/{id}", cliente.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        Usuario clienteRecargado = usuarioRepository.findById(cliente.getId()).orElseThrow();
        assertThat(clienteRecargado.getActivo()).isFalse();
        assertThat(boletaRepository.existsById(boletaGuardada.getId())).isTrue();
    }

    private Usuario crearUsuario(String run, String correo, Rol rol) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .run(run)
                .nombre("Nombre")
                .apellido(rol.name())
                .correo(correo)
                .contrasena(passwordEncoder.encode("Password123!"))
                .direccion("Santiago Centro")
                .rol(rol)
                .activo(true)
                .build());
    }
}
