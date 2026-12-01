package com.norbert.tienda.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norbert.tienda.dto.dashboard.DashboardResumenDto;
import com.norbert.tienda.model.Boleta;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardRbacB4Test {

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
    private String adminToken;

    @BeforeEach
    void prepararDatosBase() {
        detalleBoletaRepository.deleteAll();
        boletaRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = crearUsuario("admin.dash@norbert.cl", Rol.ADMINISTRADOR, true);
        adminToken = jwtService.generarToken(admin);
    }

    @Test
    @DisplayName("1. Dashboard sin token retorna 401; CLIENTE y VENDEDOR reciben 403")
    void deberiaRestringirAccesoADashboardSegunRol() throws Exception {
        Usuario cliente = crearUsuario("cliente.dash@norbert.cl", Rol.CLIENTE, true);
        Usuario vendedor = crearUsuario("vendedor.dash@norbert.cl", Rol.VENDEDOR, true);

        String clienteToken = jwtService.generarToken(cliente);
        String vendedorToken = jwtService.generarToken(vendedor);

        mockMvc.perform(get("/api/v1/dashboard/resumen"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/v1/dashboard/resumen")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/dashboard/resumen")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + vendedorToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("2. ADMINISTRADOR con base vacia recibe 200 con conteos en 0 (salvo admin) y ventasNetas 0.00")
    void deberiaRetornarMetricasEnCeroYEscalaDecimalDosConBaseVacia() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/dashboard/resumen")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrdenes").value(0))
                .andExpect(jsonPath("$.totalProductos").value(0))
                .andExpect(jsonPath("$.productosStockBajo").value(0))
                .andExpect(jsonPath("$.productosAgotados").value(0))
                .andExpect(jsonPath("$.totalCategorias").value(0))
                .andExpect(jsonPath("$.categoriasActivas").value(0))
                .andExpect(jsonPath("$.totalUsuarios").value(1))
                .andExpect(jsonPath("$.usuariosActivos").value(1))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("\"ventasNetas\":0.00");

        DashboardResumenDto dto = objectMapper.readValue(body, DashboardResumenDto.class);
        assertThat(dto.getVentasNetas()).isEqualByComparingTo("0.00");
        assertThat(dto.getVentasNetas().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("3. ADMINISTRADOR con datos mixtos obtiene calculo exacto filtrando boletas canceladas y productos inactivos")
    void deberiaCalcularMetricasExactasConDatosMixtosYFiltrarActivos() throws Exception {
        Usuario vendedorActivo = crearUsuario("vendedor.mix@norbert.cl", Rol.VENDEDOR, true);
        Usuario clienteActivo = crearUsuario("cliente.activo@norbert.cl", Rol.CLIENTE, true);
        crearUsuario("cliente.inactivo@norbert.cl", Rol.CLIENTE, false);

        Categoria catActiva1 = crearCategoria("Rostro", true);
        Categoria catActiva2 = crearCategoria("Labios", true);
        crearCategoria("Descontinuados", false);

        // Activos con stock normal (> 5)
        crearProducto("Base Liquida", catActiva1, 10, true);
        crearProducto("Polvo Compacto", catActiva1, 6, true);
        // Activos con stock bajo (1..5 inclusive)
        crearProducto("Labial Mate", catActiva2, 1, true);
        crearProducto("Brillo Labial", catActiva2, 5, true);
        // Inactivo con stock bajo (NO debe contarse en productosStockBajo)
        crearProducto("Labial Inactivo", catActiva2, 3, false);
        // Activo agotado (stock == 0 -> SI debe contarse en productosAgotados)
        crearProducto("Mascara Agotada", catActiva1, 0, true);
        // Inactivo agotado (stock == 0 -> NO debe contarse en productosAgotados)
        crearProducto("Delineador Inactivo", catActiva1, 0, false);

        // Boletas: 3 validas (12500.50 + 7499.50 + 5000.00 = 25000.00) + 1 cancelada (99999.99)
        crearBoleta("BOL-20261201-DASH0001", clienteActivo, new BigDecimal("12500.50"), EstadoBoleta.PENDIENTE);
        crearBoleta("BOL-20261201-DASH0002", clienteActivo, new BigDecimal("7499.50"), EstadoBoleta.PAGADA);
        crearBoleta("BOL-20261201-DASH0003", vendedorActivo, new BigDecimal("5000.00"), EstadoBoleta.ENTREGADA);
        crearBoleta("BOL-20261201-DASH0004", clienteActivo, new BigDecimal("99999.99"), EstadoBoleta.CANCELADA);

        MvcResult result = mockMvc.perform(get("/api/v1/dashboard/resumen")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrdenes").value(4))
                .andExpect(jsonPath("$.totalProductos").value(7))
                .andExpect(jsonPath("$.productosStockBajo").value(2))
                .andExpect(jsonPath("$.productosAgotados").value(1))
                .andExpect(jsonPath("$.totalCategorias").value(3))
                .andExpect(jsonPath("$.categoriasActivas").value(2))
                .andExpect(jsonPath("$.totalUsuarios").value(4))
                .andExpect(jsonPath("$.usuariosActivos").value(3))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("\"ventasNetas\":25000.00");

        DashboardResumenDto dto = objectMapper.readValue(body, DashboardResumenDto.class);
        assertThat(dto.getVentasNetas()).isEqualByComparingTo("25000.00");
        assertThat(dto.getVentasNetas().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("4. OpenAPI (/v3/api-docs) documenta el path /api/v1/dashboard/resumen y su esquema")
    void deberiaIncluirEndpointDashboardEnOpenApi() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode dashboardPath = root.path("paths").path("/api/v1/dashboard/resumen");
        assertThat(dashboardPath.isMissingNode()).isFalse();

        JsonNode getOperation = dashboardPath.path("get");
        assertThat(getOperation.isMissingNode()).isFalse();
        assertThat(getOperation.path("responses").has("200")).isTrue();
        assertThat(getOperation.path("responses").has("401")).isTrue();
        assertThat(getOperation.path("responses").has("403")).isTrue();
        assertThat(root.path("components").path("schemas").has("DashboardResumenDto")).isTrue();
    }

    private Usuario crearUsuario(String correo, Rol rol, boolean activo) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .nombre("Usuario")
                .apellido(rol.name())
                .correo(correo)
                .contrasena(passwordEncoder.encode("Password123!"))
                .direccion("Santiago")
                .rol(rol)
                .activo(activo)
                .build());
    }

    private Categoria crearCategoria(String nombre, boolean activa) {
        return categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre(nombre)
                .activa(activa)
                .build());
    }

    private Producto crearProducto(String nombre, Categoria categoria, int stock, boolean activo) {
        return productoRepository.saveAndFlush(Producto.builder()
                .nombre(nombre)
                .marca("Norbert")
                .precio(new BigDecimal("5990.00"))
                .stock(stock)
                .activo(activo)
                .categoria(categoria)
                .build());
    }

    private Boleta crearBoleta(String numeroBoleta, Usuario usuario, BigDecimal total, EstadoBoleta estado) {
        return boletaRepository.saveAndFlush(Boleta.builder()
                .numeroBoleta(numeroBoleta)
                .usuario(usuario)
                .total(total)
                .estado(estado)
                .nombreCliente(usuario.getNombre())
                .apellidosCliente(usuario.getApellido())
                .correoCliente(usuario.getCorreo())
                .calle("Av. Providencia 100")
                .region("Metropolitana")
                .comuna("Providencia")
                .build());
    }
}
