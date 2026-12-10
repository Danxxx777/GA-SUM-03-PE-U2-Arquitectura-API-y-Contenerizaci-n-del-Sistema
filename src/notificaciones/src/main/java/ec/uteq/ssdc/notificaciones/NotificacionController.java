package ec.uteq.ssdc.notificaciones;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notificaciones")
public class NotificacionController {

    private static final int TAMANO_MAXIMO = 50;

    private final RepositorioNotificaciones repositorio;

    public NotificacionController(RepositorioNotificaciones repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public PaginaDto listar(@RequestParam(defaultValue = "1") int page,
                            @RequestParam(defaultValue = "10") int size) {
        validarPagina(page, size);
        return repositorio.pagina(page, size);
    }

    static void validarPagina(int page, int size) {
        List<Map<String, String>> errores = new ArrayList<>();
        if (page < 1) {
            errores.add(Map.of("campo", "page", "motivo", "debe ser mayor o igual a 1"));
        }
        if (size < 1 || size > TAMANO_MAXIMO) {
            errores.add(Map.of("campo", "size", "motivo", "debe estar entre 1 y " + TAMANO_MAXIMO));
        }
        if (!errores.isEmpty()) {
            throw new ErrorProblema(422, "validacion", "Datos inválidos",
                    "El cuerpo o los parámetros de la solicitud no son válidos.", errores);
        }
    }
}
