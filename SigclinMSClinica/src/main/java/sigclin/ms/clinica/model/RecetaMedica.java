package sigclin.ms.clinica.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "receta_medica")
@Getter
@Setter
@NoArgsConstructor
public class RecetaMedica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDate fechaEmision;

    @Column(name = "fecha_firma", nullable = false)
    private LocalDateTime fechaFirma;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String diagnostico;

    @Column(name = "indicaciones_generales", columnDefinition = "TEXT")
    private String indicacionesGenerales;

    @Column(name = "codigo_validacion", nullable = false, unique = true)
    private String codigoValidacion;

    @Column(nullable = false)
    private Boolean firmada = true;

    // Paciente y médico viven en otros microservicios: aquí solo se guarda su id
    @Column(name = "id_paciente", nullable = false)
    private Long pacienteId;

    @Column(name = "id_medico", nullable = false)
    private Long medicoId;

    @OneToMany(mappedBy = "receta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<DetalleReceta> detalles = new ArrayList<>();

    public void agregarDetalle(DetalleReceta detalle) {
        detalle.setReceta(this);
        detalles.add(detalle);
    }
}
