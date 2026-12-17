
package com.kamaky.service;

import com.kamaky.domain.Producto;
import com.kamaky.repository.ProductoRepository;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final FirebaseStorageService firebaseStorageService;

    // Obtener productos
    @Transactional(readOnly = true)
    public List<Producto> getProductos(boolean soloDisponibles) {
        if (soloDisponibles) {
            return productoRepository.findByDisponibleTrueOrderByNombreAsc();
        }
        return productoRepository.findAll();
    }

    // Obtener productos por categoría
    @Transactional(readOnly = true)
    public List<Producto> getProductosPorCategoria(Integer idCategoria) {
        if (idCategoria == null) {
            return productoRepository.findByDisponibleTrueOrderByNombreAsc();
        }

        return productoRepository
                .findByCategoriaIdCategoriaAndDisponibleTrueOrderByNombreAsc(idCategoria);
    }

    // Buscar productos por nombre y categoría
    @Transactional(readOnly = true)
    public List<Producto> buscarProductos(String nombre, Integer idCategoria) {

        if (nombre == null || nombre.isBlank()) {
            return getProductosPorCategoria(idCategoria);
        }

        if (idCategoria == null) {
            return productoRepository
                    .findByNombreContainingIgnoreCaseAndDisponibleTrueOrderByNombreAsc(
                            nombre.trim());
        }

        return productoRepository
                .findByNombreContainingIgnoreCaseAndCategoriaIdCategoriaAndDisponibleTrueOrderByNombreAsc(
                        nombre.trim(), idCategoria);
    }

    // Obtener productos destacados
    @Transactional(readOnly = true)
    public List<Producto> getProductosDestacados() {
        return productoRepository.findTop3ByDisponibleTrueOrderByIdProductoDesc();
    }

    // Obtener un producto por ID
    @Transactional(readOnly = true)
    public Optional<Producto> getProducto(Integer idProducto) {
        return productoRepository.findById(idProducto);
    }

    // Guardar o actualizar un producto
    @Transactional(rollbackFor = IOException.class)
    public void save(Producto producto, MultipartFile imagenFile) throws IOException {

        // Obtener la imagen anterior cuando se edita
        String imagenAnterior = null;

        if (producto.getIdProducto() != null) {
            Optional<Producto> productoExistente
                    = productoRepository.findById(producto.getIdProducto());

            if (productoExistente.isPresent()) {
                imagenAnterior = productoExistente.get().getImagen();
            }
        }

        // Conservar la imagen anterior inicialmente
        producto.setImagen(imagenAnterior);

        // Guardar el producto para obtener su ID
        producto = productoRepository.save(producto);

        // Subir una imagen nueva si se seleccionó un archivo
        if (imagenFile != null && !imagenFile.isEmpty()) {

            String imagenNueva = firebaseStorageService.subirImagen(
                    imagenFile,
                    "producto",
                    producto.getIdProducto()
            );

            // Actualizar la URL de la imagen
            producto.setImagen(imagenNueva);
            productoRepository.save(producto);

            final String nuevaImagen = imagenNueva;
            final String imagenAnteriorFinal = imagenAnterior;

            // Gestionar las imágenes después de finalizar la transacción
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                @Override
                public void afterCompletion(int status) {

                    if (status == STATUS_COMMITTED) {

                        // Eliminar la imagen anterior después de confirmar
                        if (imagenAnteriorFinal != null
                                && !imagenAnteriorFinal.isBlank()) {
                            firebaseStorageService.eliminarImagen(
                                    imagenAnteriorFinal);
                        }

                    } else {

                        // Limpiar la imagen nueva si hubo rollback
                        firebaseStorageService.eliminarImagen(nuevaImagen);
                    }
                }
            });
        }
    }

    // Eliminar un producto y su imagen de Firebase
    @Transactional
    public void delete(Integer idProducto) {

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El producto no existe: " + idProducto));

        String imagen = producto.getImagen();

        productoRepository.delete(producto);

        // Eliminar la imagen solamente después de confirmar la transacción
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

            @Override
            public void afterCompletion(int status) {

                if (status == STATUS_COMMITTED
                        && imagen != null
                        && !imagen.isBlank()) {

                    firebaseStorageService.eliminarImagen(imagen);
                }
            }
        });
    }
}
