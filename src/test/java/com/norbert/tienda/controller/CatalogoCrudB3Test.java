package com.norbert.tienda.controller;

import com.fasterxml.jackson.databind.JsonNode;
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
class CatalogoCrudB3Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private BoletaRepository boletaRepository;

    @Autowired
    private DetalleBoletaRepository detalleBoletaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String adminToken;
    private String vendedorToken;
    private String clienteToken;
    private Usuario cliente;

    @BeforeEach
    void prepararDatosBase() {
        detalleBoletaRepository.deleteAll();
        boletaRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();

        Usuario admin = crearUsuario("admin.b3@norbert.cl", Rol.ADMINISTRADOR);
        Usuario vendedor = crearUsuario("vendedor.b3@norbert.cl", Rol.VENDEDOR);
        cliente = crearUsuario("cliente.b3@norbert.cl", Rol.CLIENTE);

        adminToken = jwtService.generarToken(admin);
        vendedorToken = jwtService.generarToken(vendedor);
        clienteToken = jwtService.generarToken(cliente);
    }

    @Test
    @DisplayName("1. Acceso publico a GET categorias y productos con filtros combinables y 404 si no existe")
    void deberiaPermitirLecturaPublicaConFiltrosYRetornar404SiNoExiste() throws Exception {
        Categoria rostro = crearCategoria("Rostro", true);
        Categoria labios = crearCategoria("Labios", true);
        Categoria inactiva = crearCategoria("Descontinuada", false);

        Producto base = crearProducto("Base Liquida HD", "Norbert Beauty", new BigDecimal("6999.00"), 15, true, rostro);
        crearProducto("Labial Mate Velvet", "Glam Studio", new BigDecimal("4999.00"), 10, true, labios);
        crearProducto("Base Inactiva", "Norbert Beauty", new BigDecimal("5999.00"), 5, false, rostro);
        crearProducto("Producto Viejo", "Classic", new BigDecimal("1999.00"), 0, true, inactiva);

        mockMvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(get("/api/v1/categorias").param("soloActivas", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/categorias/{id}", rostro.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Rostro"));

        mockMvc.perform(get("/api/v1/categorias/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        mockMvc.perform(get("/api/v1/productos")
                        .param("categoriaId", rostro.getId().toString())
                        .param("buscar", "norbert")
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(base.getId()))
                .andExpect(jsonPath("$[0].disponible").value(true))
                .andExpect(jsonPath("$[0].categoriaNombre").value("Rostro"));

        mockMvc.perform(get("/api/v1/productos").param("buscar", "velvet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].marca").value("Glam Studio"));

        mockMvc.perform(get("/api/v1/productos/{id}", base.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Base Liquida HD"));

        mockMvc.perform(get("/api/v1/productos/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("2. ADMINISTRADOR ejecuta CRUD completo de Categoria y recibe 409 por duplicado o productos asociados")
    void deberiaEjecutarCrudCompletoDeCategoriaYValidarConflictos() throws Exception {
        String crearPayload = """
                {
                  "nombre": "Skincare",
                  "descripcion": "Cuidado facial diario"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/categorias")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Skincare"))
                .andExpect(jsonPath("$.activa").value(true))
                .andReturn();

        Long categoriaId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Duplicado ignore-case -> 409
        String duplicadoPayload = """
                {
                  "nombre": "SKINCARE",
                  "descripcion": "Duplicada"
                }
                """;
        mockMvc.perform(post("/api/v1/categorias")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicadoPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Actualizar -> 200
        String actualizarPayload = """
                {
                  "nombre": "Skincare Pro",
                  "descripcion": "Cuidado facial avanzado",
                  "activa": false
                }
                """;
        mockMvc.perform(put("/api/v1/categorias/{id}", categoriaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizarPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Skincare Pro"))
                .andExpect(jsonPath("$.activa").value(false));

        // Categoria con producto asociado -> DELETE retorna 409
        Categoria categoriaConProducto = crearCategoria("Ojos", true);
        crearProducto("Mascara Volume+", "Norbert", new BigDecimal("5999.00"), 10, true, categoriaConProducto);

        mockMvc.perform(delete("/api/v1/categorias/{id}", categoriaConProducto.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Eliminar categoria sin productos -> 204 y eliminacion fisica
        mockMvc.perform(delete("/api/v1/categorias/{id}", categoriaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(categoriaRepository.existsById(categoriaId)).isFalse();
    }

    @Test
    @DisplayName("3. ADMINISTRADOR ejecuta CRUD completo de Producto verificando campo calculado disponible")
    void deberiaEjecutarCrudCompletoDeProductoYCalcularDisponible() throws Exception {
        Categoria categoria = crearCategoria("Accesorios", true);

        String crearPayload = """
                {
                  "nombre": "Set Brochas Deluxe",
                  "marca": "Norbert Pro",
                  "descripcion": "Set de 12 brochas sinteticas",
                  "precio": 14999.50,
                  "stock": 8,
                  "imagenUrl": "https://cdn.norbert.cl/brochas.jpg",
                  "categoriaId": %d
                }
                """.formatted(categoria.getId());

        MvcResult createResult = mockMvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Set Brochas Deluxe"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.disponible").value(true))
                .andExpect(jsonPath("$.categoriaId").value(categoria.getId()))
                .andExpect(jsonPath("$.categoriaNombre").value("Accesorios"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        Long productoId = created.get("id").asLong();
        assertThat(new BigDecimal(created.get("precio").asText())).isEqualByComparingTo("14999.50");

        // Actualizar con stock 0 -> disponible=false
        String sinStockPayload = """
                {
                  "nombre": "Set Brochas Deluxe Edicion Limitada",
                  "marca": "Norbert Pro",
                  "descripcion": "Agotado temporalmente",
                  "precio": 15999.00,
                  "stock": 0,
                  "activo": true,
                  "categoriaId": %d
                }
                """.formatted(categoria.getId());

        mockMvc.perform(put("/api/v1/productos/{id}", productoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinStockPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(0))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.disponible").value(false));

        // Actualizar con stock > 0 pero activo=false -> disponible=false
        String inactivoPayload = """
                {
                  "nombre": "Set Brochas Deluxe Edicion Limitada",
                  "marca": "Norbert Pro",
                  "descripcion": "Inactivo",
                  "precio": 15999.00,
                  "stock": 12,
                  "activo": false,
                  "categoriaId": %d
                }
                """.formatted(categoria.getId());

        mockMvc.perform(put("/api/v1/productos/{id}", productoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactivoPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(12))
                .andExpect(jsonPath("$.activo").value(false))
                .andExpect(jsonPath("$.disponible").value(false));

        // Eliminar sin ventas -> 204 y eliminacion fisica
        mockMvc.perform(delete("/api/v1/productos/{id}", productoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(productoRepository.existsById(productoId)).isFalse();
    }

    @Test
    @DisplayName("4. VENDEDOR y CLIENTE pueden leer catalogo (200) pero reciben 403 al mutar categorias o productos")
    void deberiaRestringirEscrituraDeCatalogoParaVendedorYCliente() throws Exception {
        Categoria categoria = crearCategoria("Labios", true);
        Producto producto = crearProducto("Gloss Cristal", "Norbert", new BigDecimal("3999.00"), 10, true, categoria);

        String catBody = """
                { "nombre": "NuevaCat", "descripcion": "Desc" }
                """;
        String prodBody = """
                {
                  "nombre": "NuevoProd",
                  "marca": "Norbert",
                  "precio": 2500.00,
                  "stock": 5,
                  "categoriaId": %d
                }
                """.formatted(categoria.getId());

        for (String token : new String[]{vendedorToken, clienteToken}) {
            mockMvc.perform(get("/api/v1/categorias")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/productos")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/productos/{id}", producto.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/v1/categorias")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(catBody))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/v1/categorias/{id}", categoria.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(catBody))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/v1/categorias/{id}", categoria.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/v1/productos")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(prodBody))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/v1/productos/{id}", producto.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(prodBody))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/v1/productos/{id}", producto.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("5. Anonimo recibe 401 Unauthorized al intentar mutar categorias o productos")
    void deberiaRetornar401ParaAnonimoAlMutarCatalogo() throws Exception {
        Categoria categoria = crearCategoria("Cejas", true);
        Producto producto = crearProducto("Pomada Cejas", "Norbert", new BigDecimal("4999.00"), 4, true, categoria);

        String catBody = """
                { "nombre": "AnonCat" }
                """;
        String prodBody = """
                {
                  "nombre": "AnonProd",
                  "marca": "Norbert",
                  "precio": 1000.00,
                  "stock": 1,
                  "categoriaId": %d
                }
                """.formatted(categoria.getId());

        mockMvc.perform(post("/api/v1/categorias").contentType(MediaType.APPLICATION_JSON).content(catBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/categorias/{id}", categoria.getId()).contentType(MediaType.APPLICATION_JSON).content(catBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/categorias/{id}", categoria.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(prodBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/productos/{id}", producto.getId()).contentType(MediaType.APPLICATION_JSON).content(prodBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/productos/{id}", producto.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("6. DELETE producto desactiva logicamente si tiene ventas asociadas y elimina fisicamente si no tiene ventas")
    void deberiaDesactivarProductoConVentasYEliminarFisicamenteSinVentas() throws Exception {
        Categoria categoria = crearCategoria("Rostro", true);
        Producto conVenta = crearProducto("Corrector Pro", "Norbert", new BigDecimal("4499.00"), 10, true, categoria);
        Producto sinVenta = crearProducto("Polvo Suelto", "Norbert", new BigDecimal("5499.00"), 10, true, categoria);

        Boleta boleta = Boleta.builder()
                .numeroBoleta("BOL-20261126-TEST0001")
                .usuario(cliente)
                .total(new BigDecimal("4499.00"))
                .estado(EstadoBoleta.PAGADA)
                .nombreCliente("Valentina")
                .apellidosCliente("Cliente")
                .correoCliente("cliente.b3@norbert.cl")
                .calle("Av. Providencia 100")
                .region("Metropolitana")
                .comuna("Providencia")
                .build();
        boleta.agregarDetalle(DetalleBoleta.builder()
                .producto(conVenta)
                .cantidad(1)
                .precioUnitario(new BigDecimal("4499.00"))
                .subtotal(new BigDecimal("4499.00"))
                .build());
        boletaRepository.saveAndFlush(boleta);

        // Con venta -> 204 y desactivacion logica
        mockMvc.perform(delete("/api/v1/productos/{id}", conVenta.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        Producto recargado = productoRepository.findById(conVenta.getId()).orElseThrow();
        assertThat(recargado.getActivo()).isFalse();

        // Sin venta -> 204 y eliminacion fisica
        mockMvc.perform(delete("/api/v1/productos/{id}", sinVenta.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(productoRepository.existsById(sinVenta.getId())).isFalse();
    }

    private Usuario crearUsuario(String correo, Rol rol) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .nombre("Usuario")
                .apellido(rol.name())
                .correo(correo)
                .contrasena(passwordEncoder.encode("Password123!"))
                .direccion("Santiago")
                .rol(rol)
                .activo(true)
                .build());
    }

    private Categoria crearCategoria(String nombre, boolean activa) {
        return categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre(nombre)
                .descripcion("Descripcion " + nombre)
                .activa(activa)
                .build());
    }

    private Producto crearProducto(
            String nombre,
            String marca,
            BigDecimal precio,
            int stock,
            boolean activo,
            Categoria categoria
    ) {
        return productoRepository.saveAndFlush(Producto.builder()
                .nombre(nombre)
                .marca(marca)
                .descripcion("Descripcion " + nombre)
                .precio(precio)
                .stock(stock)
                .activo(activo)
                .categoria(categoria)
                .build());
    }
}
