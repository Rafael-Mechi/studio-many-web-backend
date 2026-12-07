package many.studio.web_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "status_agendamentos")
public class StatusAgendamento {

    public static final String AGUARDANDO_SINAL = "aguardando sinal";
    public static final String SOLICITAR_CONFIRMACAO = "solicitar confirmacao agendamento";
    public static final String AGENDADO = "agendado";
    public static final String REAGENDADO = "reagendado";
    public static final String CHECK_IN = "check-in";
    public static final String EM_ATENDIMENTO = "em atendimento";
    public static final String CONCLUIDO = "concluido";
    public static final String CANCELADO = "cancelado";
    public static final String RECUSADO = "recusado";
    public static final String NO_SHOW = "no-show";

    public static final String ABANDONO_COMPROVANTE = "abandono comprovante";

    public static final long PRAZO_MINUTOS_RESERVA_SINAL = 15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "estado")
    private String estado;

    public StatusAgendamento() {}

    public StatusAgendamento(Long id, String estado) {
        this.id = id;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}