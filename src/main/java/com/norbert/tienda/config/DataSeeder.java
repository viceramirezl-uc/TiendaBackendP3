package com.norbert.tienda.config;

import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.model.Producto;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEFAULT_MARCA = "Norbert Beauty";
    private static final int DEFAULT_STOCK_DISPONIBLE = 25;

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seed();
    }

    @Transactional
    public void seed() {
        int usuariosCreados = seedUsuarios();
        Map<String, Categoria> categoriasPorNombre = seedCategorias();
        int productosCreados = seedProductos(categoriasPorNombre);

        log.info(
                "DataSeeder ejecutado (idempotente): usuariosCreados={}, categoriasTotal={}, productosCreados={}",
                usuariosCreados,
                categoriasPorNombre.size(),
                productosCreados
        );
    }

    private int seedUsuarios() {
        List<UsuarioSeed> usuarios = List.of(
                new UsuarioSeed(
                        "11.111.111-1",
                        "Norbert",
                        "Administrador",
                        "admin@norbert.cl",
                        "Admin123!",
                        "Av. Providencia 1234, Santiago",
                        Rol.ADMINISTRADOR
                ),
                new UsuarioSeed(
                        "12.222.222-2",
                        "Camila",
                        "Vendedora",
                        "vendedor@norbert.cl",
                        "Vendedor123!",
                        "Av. Apoquindo 2500, Las Condes",
                        Rol.VENDEDOR
                ),
                new UsuarioSeed(
                        "13.333.333-3",
                        "Valentina",
                        "Cliente",
                        "cliente@norbert.cl",
                        "Cliente123!",
                        "Av. Irarrazaval 3400, Nunoa",
                        Rol.CLIENTE
                )
        );

        int creados = 0;
        for (UsuarioSeed seed : usuarios) {
            if (!usuarioRepository.existsByCorreoIgnoreCase(seed.correo())) {
                usuarioRepository.save(Usuario.builder()
                        .run(seed.run())
                        .nombre(seed.nombre())
                        .apellido(seed.apellido())
                        .correo(seed.correo())
                        .contrasena(passwordEncoder.encode(seed.contrasenaPlano()))
                        .direccion(seed.direccion())
                        .rol(seed.rol())
                        .activo(true)
                        .build());
                creados++;
            }
        }
        return creados;
    }

    private Map<String, Categoria> seedCategorias() {
        List<CategoriaSeed> categorias = List.of(
                new CategoriaSeed("Rostro", "Bases, correctores, polvos, rubores e iluminadores para el rostro"),
                new CategoriaSeed("Labios", "Labiales mate, gloss y productos de color e hidratacion para labios"),
                new CategoriaSeed("Ojos", "Paletas de sombras, mascaras de pestanas y delineadores"),
                new CategoriaSeed("Accesorios", "Brochas profesionales y herramientas de maquillaje"),
                new CategoriaSeed("Cejas", "Pomadas, geles y productos para definir y fijar cejas")
        );

        Map<String, Categoria> mapa = new HashMap<>();
        for (CategoriaSeed seed : categorias) {
            Categoria categoria = categoriaRepository.findByNombreIgnoreCase(seed.nombre())
                    .orElseGet(() -> categoriaRepository.save(Categoria.builder()
                            .nombre(seed.nombre())
                            .descripcion(seed.descripcion())
                            .activa(true)
                            .build()));
            mapa.put(seed.nombre().toLowerCase(Locale.ROOT), categoria);
        }
        return mapa;
    }

    private int seedProductos(Map<String, Categoria> categoriasPorNombre) {
        List<ProductoSeed> productos = List.of(
                new ProductoSeed("Base Líquida Alta Cobertura", "Rostro", new BigDecimal("6999.00"), true,
                        "Base liquida de alta cobertura y acabado natural de larga duracion"),
                new ProductoSeed("Labial Mate Velvet", "Labios", new BigDecimal("4999.00"), true,
                        "Labial de textura aterciopelada con pigmentacion intensa"),
                new ProductoSeed("Paleta de Sombras Nude", "Ojos", new BigDecimal("12999.00"), false,
                        "Paleta de tonos neutros mate y satinados para uso diario"),
                new ProductoSeed("Máscara de Pestañas Volume+", "Ojos", new BigDecimal("5999.00"), true,
                        "Mascara de pestanas con efecto volumen y definicion sin grumos"),
                new ProductoSeed("Rubor en Polvo Compacto", "Rostro", new BigDecimal("3999.00"), false,
                        "Rubor compacto de textura sedosa y facil difuminado"),
                new ProductoSeed("Set de Brochas Profesionales", "Accesorios", new BigDecimal("14999.00"), true,
                        "Set completo de brochas sinteticas suaves para rostro y ojos"),
                new ProductoSeed("Corrector de Ojeras Líquido", "Rostro", new BigDecimal("4499.00"), true,
                        "Corrector liquido cremoso de alta cobertura para ojeras e imperfecciones"),
                new ProductoSeed("Gloss Labial Hidratante", "Labios", new BigDecimal("3999.00"), true,
                        "Brillo labial hidratante con acabado luminoso no pegajoso"),
                new ProductoSeed("Delineador de Ojos Plumón Negrura", "Ojos", new BigDecimal("4999.00"), true,
                        "Delineador tipo plumon de punta precisa y color negro intenso"),
                new ProductoSeed("Polvos Translúcidos Matificantes", "Rostro", new BigDecimal("5499.00"), false,
                        "Polvos sueltos translucidos que sellan el maquillaje y controlan el brillo"),
                new ProductoSeed("Pomada para Cejas con Pincel", "Cejas", new BigDecimal("4999.00"), true,
                        "Pomada resistente para definir y rellenar cejas con pincel aplicador"),
                new ProductoSeed("Iluminador Highlighter Glow", "Rostro", new BigDecimal("6499.00"), true,
                        "Iluminador compacto de brillo modulable para resaltar puntos de luz")
        );

        Set<String> nombresExistentes = productoRepository.findAll().stream()
                .map(p -> p.getNombre().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        int creados = 0;
        for (ProductoSeed seed : productos) {
            String keyNombre = seed.nombre().toLowerCase(Locale.ROOT);
            if (!nombresExistentes.contains(keyNombre)) {
                Categoria categoria = categoriasPorNombre.get(seed.categoria().toLowerCase(Locale.ROOT));
                productoRepository.save(Producto.builder()
                        .nombre(seed.nombre())
                        .marca(DEFAULT_MARCA)
                        .descripcion(seed.descripcion())
                        .precio(seed.precio())
                        .stock(seed.stocked() ? DEFAULT_STOCK_DISPONIBLE : 0)
                        .activo(true)
                        .categoria(categoria)
                        .build());
                nombresExistentes.add(keyNombre);
                creados++;
            }
        }
        return creados;
    }

    private record UsuarioSeed(
            String run,
            String nombre,
            String apellido,
            String correo,
            String contrasenaPlano,
            String direccion,
            Rol rol
    ) {
    }

    private record CategoriaSeed(String nombre, String descripcion) {
    }

    private record ProductoSeed(
            String nombre,
            String categoria,
            BigDecimal precio,
            boolean stocked,
            String descripcion
    ) {
    }
}
