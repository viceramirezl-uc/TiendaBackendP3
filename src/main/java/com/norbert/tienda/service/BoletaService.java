package com.norbert.tienda.service;

import com.norbert.tienda.dto.boleta.BoletaCreateRequest;
import com.norbert.tienda.dto.boleta.BoletaResponse;
import com.norbert.tienda.dto.boleta.DetalleBoletaRequest;
import com.norbert.tienda.exception.BusinessException;
import com.norbert.tienda.exception.ForbiddenOperationException;
import com.norbert.tienda.exception.ResourceNotFoundException;
import com.norbert.tienda.model.Boleta;
import com.norbert.tienda.model.DetalleBoleta;
import com.norbert.tienda.model.EstadoBoleta;
import com.norbert.tienda.model.Producto;
import com.norbert.tienda.model.Rol;
import com.norbert.tienda.model.Usuario;
import com.norbert.tienda.repository.BoletaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import com.norbert.tienda.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BoletaService {

    private static final DateTimeFormatter BOLETA_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public BoletaResponse crearBoleta(BoletaCreateRequest request, String correoAutenticado) {
        Usuario usuario = buscarUsuarioPorCorreoOError(correoAutenticado);

        Map<Long, Integer> cantidadesConsolidadas = new LinkedHashMap<>();
        for (DetalleBoletaRequest item : request.items()) {
            cantidadesConsolidadas.merge(item.productoId(), item.cantidad(), Integer::sum);
        }

        Boleta boleta = Boleta.builder()
                .numeroBoleta(generarNumeroBoletaUnico())
                .usuario(usuario)
                .estado(EstadoBoleta.PENDIENTE)
                .nombreCliente(request.nombreCliente().trim())
                .apellidosCliente(request.apellidosCliente().trim())
                .correoCliente(normalizarCorreo(request.correoCliente()))
                .calle(request.calle().trim())
                .departamento(normalizarOpcional(request.departamento()))
                .region(request.region().trim())
                .comuna(request.comuna().trim())
                .indicaciones(normalizarOpcional(request.indicaciones()))
                .build();

        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : cantidadesConsolidadas.entrySet()) {
            Long productoId = entry.getKey();
            Integer cantidadTotal = entry.getValue();

            Producto producto = productoRepository.findById(productoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + productoId));

            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new BusinessException("El producto '" + producto.getNombre() + "' no se encuentra activo");
            }

            if (producto.getStock() < cantidadTotal) {
                throw new BusinessException(
                        "Stock insuficiente para el producto '" + producto.getNombre()
                                + "'. Disponible: " + producto.getStock()
                                + ", solicitado: " + cantidadTotal
                );
            }

            producto.setStock(producto.getStock() - cantidadTotal);
            productoRepository.save(producto);

            BigDecimal precioUnitario = producto.getPrecio();
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(cantidadTotal));
            total = total.add(subtotal);

            DetalleBoleta detalle = DetalleBoleta.builder()
                    .producto(producto)
                    .cantidad(cantidadTotal)
                    .precioUnitario(precioUnitario)
                    .subtotal(subtotal)
                    .build();

            boleta.agregarDetalle(detalle);
        }

        boleta.setTotal(total);
        Boleta guardada = boletaRepository.saveAndFlush(boleta);
        return BoletaResponse.from(guardada);
    }

    @Transactional(readOnly = true)
    public List<BoletaResponse> listarMisBoletas(String correoAutenticado) {
        Usuario usuario = buscarUsuarioPorCorreoOError(correoAutenticado);
        return boletaRepository.findByUsuarioIdOrderByFechaEmisionDesc(usuario.getId()).stream()
                .map(BoletaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BoletaResponse> listarTodas(EstadoBoleta estado) {
        List<Boleta> boletas = (estado != null)
                ? boletaRepository.findByEstadoOrderByFechaEmisionDesc(estado)
                : boletaRepository.findAllByOrderByFechaEmisionDesc();

        return boletas.stream()
                .map(BoletaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BoletaResponse obtenerPorId(Long id, String correoAutenticado) {
        Boleta boleta = buscarBoletaOError(id);
        Usuario usuario = buscarUsuarioPorCorreoOError(correoAutenticado);

        if (usuario.getRol() == Rol.CLIENTE && !boleta.getUsuario().getId().equals(usuario.getId())) {
            throw new ForbiddenOperationException("No tiene permisos para consultar una boleta de otro usuario");
        }

        return BoletaResponse.from(boleta);
    }

    @Transactional
    public BoletaResponse actualizarEstado(Long id, EstadoBoleta nuevoEstado) {
        Boleta boleta = buscarBoletaOError(id);
        EstadoBoleta estadoActual = boleta.getEstado();

        if (estadoActual == EstadoBoleta.CANCELADA && nuevoEstado != EstadoBoleta.CANCELADA) {
            throw new BusinessException("No es posible cambiar el estado de una boleta que ya se encuentra CANCELADA");
        }

        if (estadoActual != EstadoBoleta.CANCELADA && nuevoEstado == EstadoBoleta.CANCELADA) {
            reponerStock(boleta);
        }

        boleta.setEstado(nuevoEstado);
        Boleta actualizada = boletaRepository.save(boleta);
        return BoletaResponse.from(actualizada);
    }

    @Transactional
    public void eliminar(Long id) {
        Boleta boleta = buscarBoletaOError(id);
        if (boleta.getEstado() != EstadoBoleta.CANCELADA) {
            reponerStock(boleta);
        }
        boletaRepository.delete(boleta);
    }

    private void reponerStock(Boleta boleta) {
        for (DetalleBoleta detalle : boleta.getDetalles()) {
            Producto producto = detalle.getProducto();
            producto.setStock(producto.getStock() + detalle.getCantidad());
            productoRepository.save(producto);
        }
    }

    private String generarNumeroBoletaUnico() {
        String fecha = LocalDate.now().format(BOLETA_DATE_FORMAT);
        String numero;
        do {
            String sufijo = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
            numero = "BOL-" + fecha + "-" + sufijo;
        } while (boletaRepository.findByNumeroBoleta(numero).isPresent());
        return numero;
    }

    private Boleta buscarBoletaOError(Long id) {
        return boletaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Boleta no encontrada con id: " + id));
    }

    private Usuario buscarUsuarioPorCorreoOError(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(normalizarCorreo(correo))
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
