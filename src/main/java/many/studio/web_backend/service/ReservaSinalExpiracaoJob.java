package many.studio.web_backend.service;

import many.studio.web_backend.entity.Agendamento;
import many.studio.web_backend.entity.StatusAgendamento;
import many.studio.web_backend.repository.AgendamentoItemRepository;
import many.studio.web_backend.repository.AgendamentoRepository;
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

    private final AgendamentoRepository agendamentoRepository;
    private final AgendamentoItemRepository agendamentoItemRepository;

    public ReservaSinalExpiracaoJob(
            AgendamentoRepository agendamentoRepository,
            AgendamentoItemRepository agendamentoItemRepository
    ) {
        this.agendamentoRepository = agendamentoRepository;
        this.agendamentoItemRepository = agendamentoItemRepository;
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    @Transactional
    public void expirarReservas() {
        LocalDateTime agora = LocalDateTime.now();
        List<Agendamento> expirados = agendamentoRepository.findReservasSinalExpiradas(
                agora.minusMinutes(StatusAgendamento.PRAZO_MINUTOS_RESERVA_SINAL));

        for (Agendamento agendamento : expirados) {
            agendamentoItemRepository.deleteByAgendamentoId(agendamento.getId());
            agendamentoRepository.delete(agendamento);
        }

        if (!expirados.isEmpty()) {
            log.info("{} reserva(s) de sinal expiradas e removidas", expirados.size());
        }
    }
}
