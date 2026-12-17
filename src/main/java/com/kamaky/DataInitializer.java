
package com.kamaky;

import com.kamaky.domain.Categoria;
import com.kamaky.domain.Producto;
import com.kamaky.service.CategoriaService;
import com.kamaky.service.ProductoService;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CategoriaService categoriaService;
    private final ProductoService productoService;

    public DataInitializer(
            CategoriaService categoriaService,
            ProductoService productoService) {
        this.categoriaService = categoriaService;
        this.productoService = productoService;
    }

    @Override
    public void run(String... args) throws Exception {

        // Obtener productos existentes
        List<Producto> productos = productoService.getProductos(false);

        // Eliminar todos los productos excepto los dos seleccionados
        for (Producto producto : productos) {

            String nombre = producto.getNombre();

            if (nombre == null
                    || (!nombre.equalsIgnoreCase("Queque de chocolate")
                    && !nombre.equalsIgnoreCase("New York Cookie"))) {

                productoService.delete(producto.getIdProducto());
            }
        }

        // Actualizar los productos que se conservarán
        productos = productoService.getProductos(false);

        for (Producto producto : productos) {

            if ("Queque de chocolate".equalsIgnoreCase(producto.getNombre())) {

                producto.setDescripcion(
                        "Esponjoso y húmedo queque de chocolate, relleno "
                        + "de leche condensada cocinada y cubierto con "
                        + "una deliciosa ganache de dulce de leche. "
                        + "Ideal para compartir, con un rendimiento "
                        + "de 8 a 10 porciones.");

                producto.setImagen(
                        "/imagenes/productos/queque-de-chocolate.png");

                producto.setDisponible(true);

                productoService.save(producto);
            }

            if ("New York Cookie".equalsIgnoreCase(producto.getNombre())) {

                producto.setDescripcion(
                        "Galleta estilo americano, suave y gruesita por "
                        + "dentro, ligeramente crujiente por fuera, "
                        + "con abundantes chispas de chocolate. "
                        + "Ideal para disfrutar recién horneada.");

                producto.setImagen(
                        "/imagenes/productos/galletas.jpeg");

                producto.setDisponible(true);

                productoService.save(producto);
            }
        }

        System.out.println(
                "Catálogo Kamaky: productos verificados y actualizados.");
    }
}
