package com.norbert.tienda.config;

import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.model.Producto;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.seed.enabled=true")
@ActiveProfiles("test")
class DataSeederB2Test {

    @Autowired
    private DataSeeder dataSeeder;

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

    @BeforeEach
    void limpiarBaseDeDatos() {
        detalleBoletaRepository.deleteAll();
        boletaRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("9. Ejecutar DataSeeder.seed() dos veces seguidas es 100% idempotente (3 usuarios, 5 categorias, 12 productos)")
    void deberiaSerIdempotenteAlEjecutarSeedDosVecesSeguidas() {
        dataSeeder.seed();
        dataSeeder.seed();

        List<Usuario> usuarios = usuarioRepository.findAll();
        assertThat(usuarios).hasSize(3);
        assertThat(usuarioRepository.findByRol(Rol.ADMINISTRADOR)).hasSize(1);
        assertThat(usuarioRepository.findByRol(Rol.VENDEDOR)).hasSize(1);
        assertThat(usuarioRepository.findByRol(Rol.CLIENTE)).hasSize(1);

        Usuario admin = usuarioRepository.findByCorreoIgnoreCase("admin@norbert.cl").orElseThrow();
        Usuario vendedor = usuarioRepository.findByCorreoIgnoreCase("vendedor@norbert.cl").orElseThrow();
        Usuario cliente = usuarioRepository.findByCorreoIgnoreCase("cliente@norbert.cl").orElseThrow();

        assertThat(admin.getRol()).isEqualTo(Rol.ADMINISTRADOR);
        assertThat(vendedor.getRol()).isEqualTo(Rol.VENDEDOR);
        assertThat(cliente.getRol()).isEqualTo(Rol.CLIENTE);

        assertThat(passwordEncoder.matches("Admin123!", admin.getContrasena())).isTrue();
        assertThat(passwordEncoder.matches("Vendedor123!", vendedor.getContrasena())).isTrue();
        assertThat(passwordEncoder.matches("Cliente123!", cliente.getContrasena())).isTrue();

        List<Categoria> categorias = categoriaRepository.findAll();
        assertThat(categorias)
                .hasSize(5)
                .extracting(Categoria::getNombre)
                .containsExactlyInAnyOrder("Rostro", "Labios", "Ojos", "Accesorios", "Cejas");

        List<Producto> productos = productoRepository.findAll();
        assertThat(productos)
                .hasSize(12)
                .extracting(Producto::getNombre)
                .containsExactlyInAnyOrder(
                        "Base Líquida Alta Cobertura",
                        "Labial Mate Velvet",
                        "Paleta de Sombras Nude",
                        "Máscara de Pestañas Volume+",
                        "Rubor en Polvo Compacto",
                        "Set de Brochas Profesionales",
                        "Corrector de Ojeras Líquido",
                        "Gloss Labial Hidratante",
                        "Delineador de Ojos Plumón Negrura",
                        "Polvos Translúcidos Matificantes",
                        "Pomada para Cejas con Pincel",
                        "Iluminador Highlighter Glow"
                );

        Producto base = productos.stream()
                .filter(p -> p.getNombre().equals("Base Líquida Alta Cobertura"))
                .findFirst()
                .orElseThrow();
        assertThat(base.getPrecio()).isEqualByComparingTo(new BigDecimal("6999.00"));
        assertThat(base.getStock()).isEqualTo(25);
        assertThat(base.getMarca()).isEqualTo("Norbert Beauty");

        List<Producto> sinStock = productos.stream()
                .filter(p -> p.getStock() == 0)
                .toList();
        assertThat(sinStock)
                .hasSize(3)
                .extracting(Producto::getNombre)
                .containsExactlyInAnyOrder(
                        "Paleta de Sombras Nude",
                        "Rubor en Polvo Compacto",
                        "Polvos Translúcidos Matificantes"
                );
    }
}
