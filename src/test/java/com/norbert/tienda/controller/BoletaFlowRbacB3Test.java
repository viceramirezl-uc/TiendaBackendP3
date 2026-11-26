package com.norbert.tienda.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norbert.tienda.model.Categoria;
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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoletaFlowRbacB3Test {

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
    private Usuario clienteUno;
    private Usuario clienteDos;
    private String adminToken;
    private String vendedorToken;
    private String clienteUnoToken;
    private String clienteDosToken;
    private Producto productoA;
    private Producto productoB;
    private Producto productoInactivo;

    @BeforeEach
    void prepararDatosBase() {
        detalleBoletaRepository.deleteAll();
        boletaRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = crearUsuario("admin.bol@norbert.cl", Rol.ADMINISTRADOR);
        vendedor = crearUsuario("vendedor.bol@norbert.cl", Rol.VENDEDOR);
        clienteUno = crearUsuario("cliente1.bol@norbert.cl", Rol.CLIENTE);
        clienteDos = crearUsuario("cliente2.bol@norbert.cl", Rol.CLIENTE);

        adminToken = jwtService.generarToken(admin);
        vendedorToken = jwtService.generarToken(vendedor);
        clienteUnoToken = jwtService.generarToken(clienteUno);
        clienteDosToken = jwtService.generarToken(clienteDos);

        Categoria rostro = categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre("Rostro")
                .activa(true)
                .build());

        productoA = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Base Liquida")
                .marca("Norbert")
                .precio(new BigDecimal("6999.50"))
                .stock(10)
                .activo(true)
                .categoria(rostro)
                .build());

        productoB = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Corrector Pro")
                .marca("Norbert")
                .precio(new BigDecimal("4499.25"))
                .stock(5)
                .activo(true)
                .categoria(rostro)
                .build());

        productoInactivo = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Rubor Descontinuado")
                .marca("Norbert")
                .precio(new BigDecimal("3999.00"))
                .stock(8)
                .activo(false)
                .categoria(rostro)
                .build());
    }

    @Test
    @DisplayName("11. CLIENTE crea boleta con productoId repetido: consolida cantidades, calcula BigDecimal desde BD y descuenta stock")
    void deberiaCrearBoletaConsolidandoProductosYDescontandoStock() throws Exception {
        String payload = """
                {
                  "nombreCliente": "Valentina",
                  "apellidosCliente": "Soto Perez",
                  "correoCliente": "Valentina.Soto@Norbert.cl",
                  "calle": "Av. Providencia 1500",
                  "departamento": "Depto 402",
                  "region": "Metropolitana",
                  "comuna": "Providencia",
                  "indicaciones": "Dejar en conserjeria",
                  "items": [
                    { "productoId": %d, "cantidad": 2 },
                    { "productoId": %d, "cantidad": 1 },
                    { "productoId": %d, "cantidad": 3 }
                  ]
                }
                """.formatted(productoA.getId(), productoB.getId(), productoA.getId());

        MvcResult result = mockMvc.perform(post("/api/v1/boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.numeroBoleta", matchesPattern("^BOL-\\d{8}-[A-Z0-9]{8}$")))
                .andExpect(jsonPath("$.usuarioId").value(clienteUno.getId()))
                .andExpect(jsonPath("$.usuarioCorreo").value("cliente1.bol@norbert.cl"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.fechaEmision").isNotEmpty())
                .andExpect(jsonPath("$.detalles", hasSize(2)))
                .andExpect(jsonPath("$.detalles[0].productoId").value(productoA.getId()))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(5))
                .andExpect(jsonPath("$.detalles[1].productoId").value(productoB.getId()))
                .andExpect(jsonPath("$.detalles[1].cantidad").value(1))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        // productoA: 5 * 6999.50 = 34997.50; productoB: 1 * 4499.25 = 4499.25; total = 39496.75
        assertThat(new BigDecimal(json.get("detalles").get(0).get("subtotal").asText()))
                .isEqualByComparingTo("34997.50");
        assertThat(new BigDecimal(json.get("detalles").get(1).get("subtotal").asText()))
                .isEqualByComparingTo("4499.25");
        assertThat(new BigDecimal(json.get("total").asText()))
                .isEqualByComparingTo("39496.75");

        assertThat(productoRepository.findById(productoA.getId()).orElseThrow().getStock()).isEqualTo(5);
        assertThat(productoRepository.findById(productoB.getId()).orElseThrow().getStock()).isEqualTo(4);
    }

    @Test
    @DisplayName("12. Stock insuficiente o producto inactivo retorna 400 y realiza rollback completo del stock y 0 boletas")
    void deberiaHacerRollbackCompletoCuandoStockEsInsuficienteOProductoInactivo() throws Exception {
        // Caso 1: primer item valido (descontaria stock), segundo item supera stock disponible
        String stockInsuficientePayload = """
                {
                  "nombreCliente": "Valentina",
                  "apellidosCliente": "Soto",
                  "correoCliente": "cliente1.bol@norbert.cl",
                  "calle": "Av. Providencia 1500",
                  "region": "Metropolitana",
                  "comuna": "Providencia",
                  "items": [
                    { "productoId": %d, "cantidad": 3 },
                    { "productoId": %d, "cantidad": 6 }
                  ]
                }
                """.formatted(productoA.getId(), productoB.getId());

        mockMvc.perform(post("/api/v1/boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stockInsuficientePayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("Stock insuficiente")));

        assertThat(productoRepository.findById(productoA.getId()).orElseThrow().getStock()).isEqualTo(10);
        assertThat(productoRepository.findById(productoB.getId()).orElseThrow().getStock()).isEqualTo(5);
        assertThat(boletaRepository.count()).isZero();

        // Caso 2: primer item valido, segundo item inactivo
        String productoInactivoPayload = """
                {
                  "nombreCliente": "Valentina",
                  "apellidosCliente": "Soto",
                  "correoCliente": "cliente1.bol@norbert.cl",
                  "calle": "Av. Providencia 1500",
                  "region": "Metropolitana",
                  "comuna": "Providencia",
                  "items": [
                    { "productoId": %d, "cantidad": 2 },
                    { "productoId": %d, "cantidad": 1 }
                  ]
                }
                """.formatted(productoA.getId(), productoInactivo.getId());

        mockMvc.perform(post("/api/v1/boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoInactivoPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertThat(productoRepository.findById(productoA.getId()).orElseThrow().getStock()).isEqualTo(10);
        assertThat(productoRepository.findById(productoInactivo.getId()).orElseThrow().getStock()).isEqualTo(8);
        assertThat(boletaRepository.count()).isZero();
    }

    @Test
    @DisplayName("13. Aislamiento de CLIENTE: consulta sus propias boletas (200), recibe 403 en listado global y boleta ajena")
    void deberiaGarantizarAislamientoDeBoletasParaCliente() throws Exception {
        Long boletaClienteUnoId = crearBoletaViaApi(clienteUnoToken, productoA.getId(), 1);
        Long boletaClienteDosId = crearBoletaViaApi(clienteDosToken, productoB.getId(), 1);

        // Cliente 1 ve sus propias boletas
        mockMvc.perform(get("/api/v1/boletas/mis-boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(boletaClienteUnoId));

        // Cliente 1 ve detalle de su propia boleta
        mockMvc.perform(get("/api/v1/boletas/{id}", boletaClienteUnoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(boletaClienteUnoId));

        // Cliente 1 intenta ver boleta de Cliente 2 -> 403
        mockMvc.perform(get("/api/v1/boletas/{id}", boletaClienteDosId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Cliente 1 intenta ver listado global -> 403
        mockMvc.perform(get("/api/v1/boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken))
                .andExpect(status().isForbidden());

        // Cliente 1 intenta cambiar estado o eliminar -> 403
        mockMvc.perform(patch("/api/v1/boletas/{id}/estado", boletaClienteUnoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "estado": "PAGADA" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/boletas/{id}", boletaClienteUnoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteUnoToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("14. Matriz VENDEDOR: lectura global y detalle de cualquier boleta (200), 403 en PATCH estado y DELETE")
    void deberiaPermitirSoloLecturaDeBoletasParaVendedor() throws Exception {
        Long boleta1Id = crearBoletaViaApi(clienteUnoToken, productoA.getId(), 1);
        Long boleta2Id = crearBoletaViaApi(clienteDosToken, productoB.getId(), 1);

        // Admin marca boleta2 como PAGADA para probar filtro por estado
        mockMvc.perform(patch("/api/v1/boletas/{id}/estado", boleta2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "estado": "PAGADA" }
                                """))
                .andExpect(status().isOk());

        // Vendedor lista todas las boletas -> 200 (2 boletas)
        mockMvc.perform(get("/api/v1/boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + vendedorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Vendedor filtra por ?estado=PENDIENTE -> 200 (1 boleta)
        mockMvc.perform(get("/api/v1/boletas")
                        .param("estado", EstadoBoleta.PENDIENTE.name())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + vendedorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(boleta1Id));

        // Vendedor consulta detalle de cualquier boleta -> 200
        mockMvc.perform(get("/api/v1/boletas/{id}", boleta2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + vendedorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PAGADA"));

        // Vendedor intenta PATCH estado -> 403
        mockMvc.perform(patch("/api/v1/boletas/{id}/estado", boleta1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + vendedorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "estado": "ENVIADA" }
                                """))
                .andExpect(status().isForbidden());

        // Vendedor intenta DELETE boleta -> 403
        mockMvc.perform(delete("/api/v1/boletas/{id}", boleta1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + vendedorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("15. ADMINISTRADOR cancela boleta reponiendo stock, cambio posterior desde CANCELADA retorna 400 y DELETE repone stock")
    void deberiaReponerStockAlCancelarOEliminarYBloquearCambioDesdeCancelada() throws Exception {
        Long boletaCanceladaId = crearBoletaViaApi(clienteUnoToken, productoA.getId(), 4);
        assertThat(productoRepository.findById(productoA.getId()).orElseThrow().getStock()).isEqualTo(6);

        // Cancelar boleta -> 200 y stock vuelve a 10
        mockMvc.perform(patch("/api/v1/boletas/{id}/estado", boletaCanceladaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "estado": "CANCELADA" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        assertThat(productoRepository.findById(productoA.getId()).orElseThrow().getStock()).isEqualTo(10);

        // Intento de cambiar estado desde CANCELADA a PAGADA -> 400
        mockMvc.perform(patch("/api/v1/boletas/{id}/estado", boletaCanceladaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "estado": "PAGADA" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Eliminar boleta ya CANCELADA no duplica reposicion de stock
        mockMvc.perform(delete("/api/v1/boletas/{id}", boletaCanceladaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        assertThat(productoRepository.findById(productoA.getId()).orElseThrow().getStock()).isEqualTo(10);

        // Eliminar boleta activa (PENDIENTE) si repone stock
        Long boletaActivaId = crearBoletaViaApi(clienteDosToken, productoB.getId(), 3);
        assertThat(productoRepository.findById(productoB.getId()).orElseThrow().getStock()).isEqualTo(2);

        mockMvc.perform(delete("/api/v1/boletas/{id}", boletaActivaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(boletaRepository.existsById(boletaActivaId)).isFalse();
        assertThat(productoRepository.findById(productoB.getId()).orElseThrow().getStock()).isEqualTo(5);
    }

    @Test
    @DisplayName("16. Swagger (/v3/api-docs) documenta todos los endpoints versionados /api/v1/*")
    void deberiaDocumentarEndpointsVersionadosEnOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/auth/login")))
                .andExpect(content().string(containsString("/api/v1/categorias")))
                .andExpect(content().string(containsString("/api/v1/productos")))
                .andExpect(content().string(containsString("/api/v1/usuarios")))
                .andExpect(content().string(containsString("/api/v1/boletas")))
                .andExpect(content().string(containsString("/api/v1/boletas/mis-boletas")))
                .andExpect(content().string(containsString("/api/v1/boletas/{id}/estado")));
    }

    private Long crearBoletaViaApi(String token, Long productoId, int cantidad) throws Exception {
        String payload = """
                {
                  "nombreCliente": "Cliente",
                  "apellidosCliente": "Prueba",
                  "correoCliente": "compra@norbert.cl",
                  "calle": "Av. Irarrazaval 2000",
                  "region": "Metropolitana",
                  "comuna": "Nunoa",
                  "items": [
                    { "productoId": %d, "cantidad": %d }
                  ]
                }
                """.formatted(productoId, cantidad);

        MvcResult result = mockMvc.perform(post("/api/v1/boletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Usuario crearUsuario(String correo, Rol rol) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .nombre("Nombre")
                .apellido(rol.name())
                .correo(correo)
                .contrasena(passwordEncoder.encode("Password123!"))
                .direccion("Santiago")
                .rol(rol)
                .activo(true)
                .build());
    }
}
