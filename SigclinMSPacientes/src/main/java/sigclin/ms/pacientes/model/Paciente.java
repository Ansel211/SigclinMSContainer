package sigclin.ms.pacientes.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/** Mismos campos que el Paciente del monolito (el frontend usa idPaciente). */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pacientes_ms")
public class Paciente {

    // Se mantiene la columna "id" de pacientes_ms para no romper bases ya creadas
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long idPaciente;

    private String nombres;

    @Column(name = "apellido_paterno")
    private String apellidoPaterno;

    @Column(name = "apellido_materno")
    private String apellidoMaterno;

    @Column(name = "num_documento")
    private String numDocumento;

    private String telefono;

    private String direccion;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;
}
