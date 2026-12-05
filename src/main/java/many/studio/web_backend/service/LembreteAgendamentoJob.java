package many.studio.web_backend.service;

import many.studio.web_backend.entity.Agendamento;
import many.studio.web_backend.entity.AgendamentoItem;
import many.studio.web_backend.repository.AgendamentoItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Envia lembrete ~48h antes de cada sessão agendada. Roda de hora em hora e
 * marca {@code lembrete_48h_em} no item para não reenviar. O envio das
 * notificações acontece após o commit (ver NotificacaoAgendamentoService).
 */
@Service
public class LembreteAgendamentoJob {

    private static final Logger log = LoggerFactory.getLogger(LembreteAgendamentoJob.class);

    private final AgendamentoItemRepository agendamentoItemRepository;
    private final NotificacaoAgendamentoService notificacaoAgendamentoService;

    public LembreteAgendamentoJob(
            AgendamentoItemRepository agendamentoItemRepository,
            NotificacaoAgendamentoService notificacaoAgendamentoService
    ) {
        this.agendamentoItemRepository = agendamentoItemRepository;
        this.notificacaoAgendamentoService = notificacaoAgendamentoService;
    }

    @Scheduled(fixedDelay = 3_600_000, initialDelay = 120_000)
    @Transactional
    public void enviarLembretes48h() {
        LocalDateTime agora = LocalDateTime.now();
        // Janela de 4h garante que nenhuma sessão fique de fora entre execuções;
        // a flag lembrete_48h_em impede reenvio.
        List<AgendamentoItem> itens = agendamentoItemRepository
                .findSessoesParaLembrete48h(agora.plusHours(46), agora.plusHours(50));

        for (AgendamentoItem item : itens) {
            item.setLembrete48hEm(agora);
            agendamentoItemRepository.save(item);

            Agendamento agendamento = item.getAgendamento();
            if (agendamento != null) {
                notificacaoAgendamentoService.notificarLembreteSessao(agendamento, item);
            }
        }

        if (!itens.isEmpty()) {
            log.info("Lembretes de 48h enviados para {} sessão(ões)", itens.size());
        }
    }
}
