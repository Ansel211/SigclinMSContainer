package sigclin.ms.auth.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sigclin.ms.auth.model.Modulo;
import sigclin.ms.auth.repository.ModuloRepository;

import java.util.List;

/** Vía Gateway: /auth/modulos */
@RestController
@RequestMapping("/api/auth/modulos")
@RequiredArgsConstructor
public class ModuloController {

    private final ModuloRepository moduloRepository;

    @GetMapping
    public List<Modulo> listar() {
        return moduloRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Modulo> crear(@RequestBody Modulo modulo) {
        if (modulo.getDescripcion() == null || modulo.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("El campo 'descripcion' es obligatorio.");
        }
        if (modulo.getUrl() == null || modulo.getUrl().isBlank()) {
            throw new IllegalArgumentException("El campo 'url' es obligatorio.");
        }
        modulo.setIdMod(null);
        if (modulo.getActivo() == null) {
            modulo.setActivo(true);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(moduloRepository.save(modulo));
    }
}
