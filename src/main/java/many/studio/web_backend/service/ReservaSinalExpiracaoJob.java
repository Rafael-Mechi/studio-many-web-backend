package many.studio.web_backend.service;

import many.studio.web_backend.entity.Agendamento;
import many.studio.web_backend.entity.StatusAgendamento;
import many.studio.web_backend.repository.AgendamentoRepository;
import many.studio.web_backend.repository.StatusAgendamentoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReservaSinalExpiracaoJob {

    private static final Logger log = LoggerFactory.getLogger(ReservaSinalExpiracaoJob.class);
    private static final long PRAZO_RESERVA_MINUTOS = 15;

    private final AgendamentoRepository agendamentoRepository;
    private final StatusAgendamentoRepository statusAgendamentoRepository;

    public ReservaSinalExpiracaoJob(
            AgendamentoRepository agendamentoRepository,
            StatusAgendamentoRepository statusAgendamentoRepository
    ) {
        this.agendamentoRepository = agendamentoRepository;
        this.statusAgendamentoRepository = statusAgendamentoRepository;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    @Transactional
    public void expirarReservas() {
        StatusAgendamento cancelado = statusAgendamentoRepository
                .findByEstado(StatusAgendamento.CANCELADO)
                .orElse(null);
        if (cancelado == null) {
            return;
        }

        LocalDateTime agora = LocalDateTime.now();
        List<Agendamento> expirados = agendamentoRepository.findReservasSinalExpiradas(
                agora.minusMinutes(PRAZO_RESERVA_MINUTOS));

        for (Agendamento agendamento : expirados) {
            agendamento.setStatusAgendamento(cancelado);
            agendamento.setCanceladoEm(agora);
            agendamento.setCancelamentoMotivo("Prazo para envio do comprovante expirado");
            agendamentoRepository.save(agendamento);
        }

        if (!expirados.isEmpty()) {
            log.info("{} reserva(s) de sinal expiradas e liberadas", expirados.size());
        }
    }
}
