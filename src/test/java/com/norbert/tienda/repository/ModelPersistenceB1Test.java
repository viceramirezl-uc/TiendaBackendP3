package com.norbert.tienda.repository;

import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.model.DetalleBoleta;
import com.norbert.tienda.model.EstadoBoleta;
import com.norbert.tienda.model.Producto;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ModelPersistenceB1Test {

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
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @DisplayName("1. Persistir Categoria y Producto asociado, verificar FK y consultas de repositorio")
    void deberiaPersistirCategoriaYProductoYConsultarPorCategoriaYActivo() {
        Categoria labios = categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre("Labiales")
                .descripcion("Labiales mate y gloss")
                .build());

        Categoria ojos = categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre("Ojos")
                .descripcion("Sombras y delineadores")
                .build());

        Producto labialActivo = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Labial Velvet Ruby")
                .marca("Norbert Studio")
                .descripcion("Acabado aterciopelado de larga duracion")
                .precio(new BigDecimal("14990.00"))
                .stock(25)
                .imagenUrl("https://cdn.norbert.cl/labial-ruby.jpg")
                .activo(true)
                .categoria(labios)
                .build());

        Producto labialInactivo = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Labial Edicion Limitada")
                .marca("Norbert Studio")
                .descripcion("Descontinuado")
                .precio(new BigDecimal("18990.50"))
                .stock(0)
                .activo(false)
                .categoria(labios)
                .build());

        productoRepository.saveAndFlush(Producto.builder()
                .nombre("Paleta Nude Pro")
                .marca("Norbert Pro")
                .descripcion("12 tonos neutros")
                .precio(new BigDecimal("29990.00"))
                .stock(10)
                .activo(true)
                .categoria(ojos)
                .build());

        entityManager.clear();

        List<Producto> productosLabios = productoRepository.findByCategoriaId(labios.getId());
        assertThat(productosLabios)
                .hasSize(2)
                .extracting(Producto::getNombre)
                .containsExactlyInAnyOrder(labialActivo.getNombre(), labialInactivo.getNombre());

        Producto recuperado = productoRepository.findById(labialActivo.getId()).orElseThrow();
        assertThat(recuperado.getCategoria().getId()).isEqualTo(labios.getId());
        assertThat(recuperado.getPrecio()).isEqualByComparingTo(new BigDecimal("14990.00"));

        List<Producto> activos = productoRepository.findByActivoTrue();
        assertThat(activos)
                .hasSize(2)
                .allMatch(Producto::getActivo);

        List<Producto> activosLabios = productoRepository.findByCategoriaIdAndActivoTrue(labios.getId());
        assertThat(activosLabios)
                .hasSize(1)
                .first()
                .extracting(Producto::getId)
                .isEqualTo(labialActivo.getId());

        assertThat(categoriaRepository.findByNombreIgnoreCase("labiales")).isPresent();
        assertThat(categoriaRepository.existsByNombreIgnoreCase("LABIALES")).isTrue();
        assertThat(categoriaRepository.findByActivaTrue()).hasSize(2);
        assertThat(productoRepository.findByNombreContainingIgnoreCase("velvet")).hasSize(1);
    }

    @Test
    @DisplayName("2. Validar restriccion de unicidad en Categoria.nombre")
    void deberiaRechazarCategoriaConNombreDuplicado() {
        categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre("Rostro")
                .descripcion("Bases y correctores")
                .build());

        Categoria duplicada = Categoria.builder()
                .nombre("Rostro")
                .descripcion("Otra descripcion")
                .build();

        assertThatThrownBy(() -> categoriaRepository.saveAndFlush(duplicada))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("3. Persistir Usuario con los 3 roles, verificar PrePersist fechaCreacion y busqueda por correo case-insensitive")
    void deberiaPersistirUsuariosConTresRolesYBuscarPorCorreoIgnoreCase() {
        Usuario admin = usuarioRepository.saveAndFlush(Usuario.builder()
                .run("11.111.111-1")
                .nombre("Camila")
                .apellido("Rojas")
                .correo("Admin@Norbert.cl")
                .contrasena("$2a$10$hashAdminPlaceholder")
                .direccion("Av. Providencia 100")
                .rol(Rol.ADMINISTRADOR)
                .build());

        Usuario vendedor = usuarioRepository.saveAndFlush(Usuario.builder()
                .run("12.222.222-2")
                .nombre("Diego")
                .apellido("Silva")
                .correo("vendedor@norbert.cl")
                .contrasena("$2a$10$hashVendedorPlaceholder")
                .direccion("Av. Apoquindo 200")
                .rol(Rol.VENDEDOR)
                .build());

        Usuario cliente = usuarioRepository.saveAndFlush(Usuario.builder()
                .run("13.333.333-3")
                .nombre("Valentina")
                .apellido("Perez")
                .correo("cliente@norbert.cl")
                .contrasena("$2a$10$hashClientePlaceholder")
                .direccion("Los Leones 300")
                .rol(Rol.CLIENTE)
                .build());

        entityManager.clear();

        assertThat(admin.getFechaCreacion()).isNotNull();
        assertThat(vendedor.getFechaCreacion()).isNotNull();
        assertThat(cliente.getFechaCreacion()).isNotNull();
        assertThat(admin.getActivo()).isTrue();

        Optional<Usuario> encontrado = usuarioRepository.findByCorreoIgnoreCase("admin@norbert.cl");
        assertThat(encontrado).isPresent();
        assertThat(encontrado.get().getRol()).isEqualTo(Rol.ADMINISTRADOR);
        assertThat(encontrado.get().getFechaCreacion()).isNotNull();

        assertThat(usuarioRepository.existsByCorreoIgnoreCase("CLIENTE@NORBERT.CL")).isTrue();
        assertThat(usuarioRepository.existsByRun("12.222.222-2")).isTrue();
        assertThat(usuarioRepository.findByRol(Rol.ADMINISTRADOR)).hasSize(1);
        assertThat(usuarioRepository.findByRol(Rol.VENDEDOR)).hasSize(1);
        assertThat(usuarioRepository.findByRol(Rol.CLIENTE)).hasSize(1);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("4. Validar restriccion de unicidad en Usuario.correo y Usuario.run")
    void deberiaRechazarCorreoYRunDuplicadosEnUsuario() {
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        try {
            txTemplate.executeWithoutResult(status -> usuarioRepository.saveAndFlush(Usuario.builder()
                    .run("15.555.555-5")
                    .nombre("Sofia")
                    .apellido("Mendez")
                    .correo("sofia@norbert.cl")
                    .contrasena("$2a$10$hashSofia")
                    .rol(Rol.CLIENTE)
                    .build()));

            assertThatThrownBy(() -> txTemplate.executeWithoutResult(status ->
                    usuarioRepository.saveAndFlush(Usuario.builder()
                            .run("16.666.666-6")
                            .nombre("Otra")
                            .apellido("Persona")
                            .correo("sofia@norbert.cl")
                            .contrasena("$2a$10$hashOtra")
                            .rol(Rol.CLIENTE)
                            .build())))
                    .isInstanceOf(DataIntegrityViolationException.class);

            assertThatThrownBy(() -> txTemplate.executeWithoutResult(status ->
                    usuarioRepository.saveAndFlush(Usuario.builder()
                            .run("15.555.555-5")
                            .nombre("Duplicado")
                            .apellido("Run")
                            .correo("otro.correo@norbert.cl")
                            .contrasena("$2a$10$hashOtro")
                            .rol(Rol.VENDEDOR)
                            .build())))
                    .isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            txTemplate.executeWithoutResult(status -> usuarioRepository.deleteAll());
        }
    }

    @Test
    @DisplayName("5. Persistir Boleta con 2 DetalleBoleta en cascada, ordenar por fechaEmision DESC y validar orphanRemoval")
    void deberiaPersistirBoletaConDetallesEnCascadaOrdenarYRemoverHuerfanos() {
        Categoria categoria = categoriaRepository.saveAndFlush(Categoria.builder()
                .nombre("Skincare")
                .descripcion("Cuidado facial")
                .build());

        Producto serum = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Serum Vitamina C")
                .marca("Norbert Care")
                .precio(new BigDecimal("19990.00"))
                .stock(30)
                .categoria(categoria)
                .build());

        Producto crema = productoRepository.saveAndFlush(Producto.builder()
                .nombre("Crema Hidratante Gel")
                .marca("Norbert Care")
                .precio(new BigDecimal("12500.00"))
                .stock(40)
                .categoria(categoria)
                .build());

        Usuario cliente = usuarioRepository.saveAndFlush(Usuario.builder()
                .run("18.888.888-8")
                .nombre("Martina")
                .apellido("Gomez")
                .correo("martina@norbert.cl")
                .contrasena("$2a$10$hashMartina")
                .rol(Rol.CLIENTE)
                .build());

        LocalDateTime fechaAnterior = LocalDateTime.of(2026, 11, 20, 10, 0);
        Boleta boletaAntigua = Boleta.builder()
                .numeroBoleta("BOL-2026-0001")
                .usuario(cliente)
                .fechaEmision(fechaAnterior)
                .total(new BigDecimal("19990.00"))
                .estado(EstadoBoleta.PAGADA)
                .nombreCliente("Martina")
                .apellidosCliente("Gomez")
                .correoCliente("martina@norbert.cl")
                .calle("Av. Las Condes 1234")
                .departamento("Depto 402")
                .region("Region Metropolitana")
                .comuna("Las Condes")
                .indicaciones("Dejar en conserjeria")
                .build();
        boletaAntigua.agregarDetalle(DetalleBoleta.builder()
                .producto(serum)
                .cantidad(1)
                .precioUnitario(new BigDecimal("19990.00"))
                .subtotal(new BigDecimal("19990.00"))
                .build());
        boletaRepository.saveAndFlush(boletaAntigua);

        LocalDateTime fechaReciente = LocalDateTime.of(2026, 11, 25, 18, 30);
        Boleta boletaReciente = Boleta.builder()
                .numeroBoleta("BOL-2026-0002")
                .usuario(cliente)
                .fechaEmision(fechaReciente)
                .total(new BigDecimal("52480.00"))
                .nombreCliente("Martina")
                .apellidosCliente("Gomez")
                .correoCliente("martina@norbert.cl")
                .calle("Av. Las Condes 1234")
                .departamento("Depto 402")
                .region("Region Metropolitana")
                .comuna("Las Condes")
                .indicaciones("Tocar timbre 402")
                .build();

        boletaReciente.agregarDetalle(DetalleBoleta.builder()
                .producto(serum)
                .cantidad(2)
                .precioUnitario(new BigDecimal("19990.00"))
                .subtotal(new BigDecimal("39980.00"))
                .build());

        boletaReciente.agregarDetalle(DetalleBoleta.builder()
                .producto(crema)
                .cantidad(1)
                .precioUnitario(new BigDecimal("12500.00"))
                .subtotal(new BigDecimal("12500.00"))
                .build());

        Boleta guardada = boletaRepository.saveAndFlush(boletaReciente);
        entityManager.clear();

        List<Boleta> boletasCliente = boletaRepository.findByUsuarioIdOrderByFechaEmisionDesc(cliente.getId());
        assertThat(boletasCliente)
                .hasSize(2)
                .extracting(Boleta::getNumeroBoleta)
                .containsExactly("BOL-2026-0002", "BOL-2026-0001");

        assertThat(boletaRepository.findAllByOrderByFechaEmisionDesc())
                .extracting(Boleta::getNumeroBoleta)
                .containsExactly("BOL-2026-0002", "BOL-2026-0001");

        Boleta recargada = boletaRepository.findByNumeroBoleta("BOL-2026-0002").orElseThrow();
        assertThat(recargada.getEstado()).isEqualTo(EstadoBoleta.PENDIENTE);
        assertThat(recargada.getTotal()).isEqualByComparingTo(new BigDecimal("52480.00"));
        assertThat(detalleBoletaRepository.findByBoletaId(guardada.getId())).hasSize(2);

        // Verificar orphanRemoval al quitar un detalle de la coleccion
        DetalleBoleta detalleARemover = recargada.getDetalles().get(0);
        recargada.removerDetalle(detalleARemover);
        boletaRepository.saveAndFlush(recargada);
        entityManager.clear();

        List<DetalleBoleta> detallesRestantes = detalleBoletaRepository.findByBoletaId(guardada.getId());
        assertThat(detallesRestantes).hasSize(1);
    }

    @Test
    @DisplayName("6. Verificar que Boleta rechaza numeroBoleta duplicado")
    void deberiaRechazarNumeroBoletaDuplicado() {
        Usuario cliente = usuarioRepository.saveAndFlush(Usuario.builder()
                .run("19.999.999-9")
                .nombre("Lucas")
                .apellido("Araya")
                .correo("lucas@norbert.cl")
                .contrasena("$2a$10$hashLucas")
                .rol(Rol.CLIENTE)
                .build());

        boletaRepository.saveAndFlush(Boleta.builder()
                .numeroBoleta("BOL-DUP-0001")
                .usuario(cliente)
                .total(new BigDecimal("10000.00"))
                .build());

        Boleta duplicada = Boleta.builder()
                .numeroBoleta("BOL-DUP-0001")
                .usuario(cliente)
                .total(new BigDecimal("25000.00"))
                .build();

        assertThatThrownBy(() -> boletaRepository.saveAndFlush(duplicada))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
