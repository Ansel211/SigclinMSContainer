package sigclin.ms.citas.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Campos de la Cita del monolito. Paciente y médico viven en otros
 * microservicios, por eso se guardan sus ids (y el nombre del paciente
 * desnormalizado para la agenda y el calendario).
 */
@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "citas_ms")
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_paciente")
    private String nombrePaciente;

    @Column(name = "tipo_consulta")
    private String tipoConsulta;

    private LocalDate fecha;

    // Se mantiene la columna hora_inicio de citas_ms
    @Column(name = "hora_inicio")
    @JsonAlias("horaInicio")
    private LocalTime hora;

    @Builder.Default
    @Column(name = "duracion_minutos")
    private Integer duracionMinutos = 30;

    @Builder.Default
    private String estado = "pendiente";

    @Column(name = "paciente_id")
    private Long pacienteId;

    @Column(name = "medico_id")
    private Long medicoId;
}
