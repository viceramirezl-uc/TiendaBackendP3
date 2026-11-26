package com.norbert.tienda.service;

import com.norbert.tienda.dto.categoria.CategoriaRequest;
import com.norbert.tienda.dto.categoria.CategoriaResponse;
import com.norbert.tienda.exception.ConflictException;
import com.norbert.tienda.exception.ResourceNotFoundException;
import com.norbert.tienda.model.Categoria;
import com.norbert.tienda.repository.CategoriaRepository;
import com.norbert.tienda.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(Boolean soloActivas) {
        List<Categoria> categorias = Boolean.TRUE.equals(soloActivas)
                ? categoriaRepository.findByActivaTrue()
                : categoriaRepository.findAll();

        return categorias.stream()
                .map(CategoriaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtenerPorId(Long id) {
        Categoria categoria = buscarPorIdOError(id);
        return CategoriaResponse.from(categoria);
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        String nombreNormalizado = request.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new ConflictException("Ya existe una categoria con el nombre '" + nombreNormalizado + "'");
        }

        Categoria nueva = Categoria.builder()
                .nombre(nombreNormalizado)
                .descripcion(normalizarOpcional(request.descripcion()))
                .activa(request.activa() != null ? request.activa() : true)
                .build();

        Categoria guardada = categoriaRepository.save(nueva);
        return CategoriaResponse.from(guardada);
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscarPorIdOError(id);
        String nombreNormalizado = request.nombre().trim();

        boolean nombreDuplicado = categoriaRepository.findByNombreIgnoreCase(nombreNormalizado)
                .filter(existente -> !existente.getId().equals(id))
                .isPresent();
        if (nombreDuplicado) {
            throw new ConflictException("Ya existe otra categoria con el nombre '" + nombreNormalizado + "'");
        }

        categoria.setNombre(nombreNormalizado);
        categoria.setDescripcion(normalizarOpcional(request.descripcion()));
        if (request.activa() != null) {
            categoria.setActiva(request.activa());
        }

        Categoria actualizada = categoriaRepository.save(categoria);
        return CategoriaResponse.from(actualizada);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscarPorIdOError(id);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ConflictException("No se puede eliminar la categoria porque tiene productos asociados");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscarPorIdOError(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria no encontrada con id: " + id));
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
