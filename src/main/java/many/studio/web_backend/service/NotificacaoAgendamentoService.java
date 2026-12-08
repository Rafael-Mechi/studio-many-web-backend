package many.studio.web_backend.service;

import many.studio.web_backend.entity.Agendamento;
import many.studio.web_backend.entity.AgendamentoItem;
import many.studio.web_backend.entity.StatusAgendamento;
import many.studio.web_backend.repository.PagamentoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Monta e publica as mensagens de WhatsApp relacionadas ao ciclo de vida de um
 * agendamento.
 *
 * <p>O texto é montado ainda dentro da transação (onde as relações JPA estão
 * disponíveis) e o envio é agendado para depois do commit. Assim, uma alteração
 * de status que sofra rollback não gera mensagem para o cliente.</p>
 */
@Service
public class NotificacaoAgendamentoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoAgendamentoService.class);
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", PT_BR);

    private final NotificacaoPublisher notificacaoPublisher;
    private final PagamentoRepository pagamentoRepository;

    public NotificacaoAgendamentoService(
            NotificacaoPublisher notificacaoPublisher,
            PagamentoRepository pagamentoRepository
    ) {
        this.notificacaoPublisher = notificacaoPublisher;
        this.pagamentoRepository = pagamentoRepository;
    }

    public void notificarNovaSolicitacao(Agendamento agendamento) {
        try {
            String detalhes = detalhesAgendamento(agendamento, proximaData(agendamento));

            String mensagemCliente = """
                    Olá, %s! Sua solicitação de agendamento foi registrada.

                    %s

                    ⏱️ Você tem 15 minutos para anexar o comprovante do sinal — lembre que o valor pago é o sinal do pacote.

                    O horário será confirmado pela equipe após a validação do sinal.
                    """.formatted(nomeCliente(agendamento), detalhes);

            enviarParaCliente(agendamento, mensagemCliente);

            if (agendamento.getProfissional() != null
                    && agendamento.getProfissional().getTelefone() != null
                    && !agendamento.getProfissional().getTelefone().isBlank()) {

                String mensagemProfissional = """
                        Nova solicitação de agendamento

                        Cliente: %s
                        %s

                        Confirme ou recuse pelo painel do Studio Essência.
                        """.formatted(nomeCliente(agendamento), detalhes);

                enviar(agendamento.getProfissional().getTelefone(), mensagemProfissional);
            }
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar a notificação de nova solicitação do agendamento {}",
                    agendamento.getId(), ex);
        }
    }

    /**
     * Versão consolidada para quando o cliente agenda vários serviços de uma
     * vez: uma única mensagem para o cliente (com todos os agendamentos e um
     * só aviso de comprovante) e uma mensagem por profissional.
     */
    public void notificarNovaSolicitacaoEmLote(List<Agendamento> agendamentos) {
        try {
            if (agendamentos == null || agendamentos.isEmpty()) {
                return;
            }

            Agendamento primeiro = agendamentos.get(0);
            StringBuilder detalhes = new StringBuilder();
            for (int i = 0; i < agendamentos.size(); i++) {
                Agendamento ag = agendamentos.get(i);
                detalhes.append("\n*Agendamento ").append(i + 1).append("*\n")
                        .append(detalhesAgendamento(ag, proximaData(ag)))
                        .append('\n');
            }

            String mensagemCliente = """
                    Olá, %s! Suas solicitações de agendamento foram registradas.
                    %s
                    ⏱️ Você tem 15 minutos para anexar o comprovante do sinal — um único comprovante cobre todos os agendamentos. Lembre que o valor pago é o sinal do pacote.

                    Os horários serão confirmados pela equipe após a validação do sinal.
                    """.formatted(nomeCliente(primeiro), detalhes.toString().stripTrailing());

            enviarParaCliente(primeiro, mensagemCliente);

            agendamentos.stream()
                    .filter(ag -> ag.getProfissional() != null
                            && ag.getProfissional().getTelefone() != null
                            && !ag.getProfissional().getTelefone().isBlank())
                    .collect(Collectors.groupingBy(
                            ag -> ag.getProfissional().getTelefone()))
                    .forEach((telefone, lista) -> {
                        StringBuilder blocos = new StringBuilder();
                        for (int i = 0; i < lista.size(); i++) {
                            Agendamento ag = lista.get(i);
                            blocos.append("\n*Agendamento ").append(i + 1).append("*\n")
                                    .append(detalhesAgendamento(ag, proximaData(ag)))
                                    .append('\n');
                        }
                        String mensagemProfissional = """
                                %s

                                Cliente: %s%s

                                Confirme ou recuse pelo painel do Studio Essência.
                                """.formatted(
                                lista.size() == 1 ? "Nova solicitação de agendamento" : "Novas solicitações de agendamento",
                                nomeCliente(primeiro),
                                blocos.toString().stripTrailing());
                        enviar(telefone, mensagemProfissional);
                    });
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar a notificação de novas solicitações em lote", ex);
        }
    }

    public void notificarStatus(Agendamento agendamento) {
        try {
            String estado = estadoNormalizado(agendamento);
            if (estado == null) {
                return;
            }

            String mensagem = switch (estado) {
                case StatusAgendamento.AGUARDANDO_SINAL -> """
                Olá, *%s*! 😊
                Recebemos sua solicitação de agendamento e estamos aguardando o pagamento do sinal para dar continuidade ao processo.
                Assim que o pagamento for identificado, encaminharemos seu agendamento para confirmação.
                Agradecemos pela preferência! 
                💙 *STUDIO ESSENCIA*
                        """.formatted(nomeCliente(agendamento));

                case StatusAgendamento.SOLICITAR_CONFIRMACAO -> """
                *%s*! Seu sinal foi recebido com sucesso. ✅
                %s
                Seu agendamento está aguardando a confirmação da equipe. Assim que o comprovante for confirmado pela equipe, avisaremos você por aqui. 
                💙 *STUDIO ESSENCIA*
                        """.formatted(nomeCliente(agendamento), detalhesAgendamento(agendamento, proximaData(agendamento)));

                case StatusAgendamento.AGENDADO -> """
                *%s*! Seu agendamento foi confirmado com sucesso. ✅
                %s
                Caso precise remarcar, entre em contato conosco com antecedência minima de 24 horas ou pelo site.
                💙 *STUDIO ESSENCIA*
                        """.formatted(nomeCliente(agendamento), detalhesAgendamento(agendamento, proximaData(agendamento)));

                case StatusAgendamento.REAGENDADO -> """
                Olá, %s! Seu agendamento foi reagendado.
                Confira a nova data e horário.
                %s
               💙 *STUDIO ESSENCIA*
                        """.formatted(nomeCliente(agendamento), detalhesAgendamento(agendamento, proximaData(agendamento)));

                case StatusAgendamento.CANCELADO -> mensagemCancelamento(agendamento);

                case StatusAgendamento.RECUSADO -> """
                        Olá, *%s. Não foi possível confirmar o agendamento solicitado*.
                        %s
                        Entre em contato com o studio para verificar o ocorrido.
                        """.formatted(nomeCliente(agendamento), detalhesAgendamento(agendamento, proximaData(agendamento)));

                case StatusAgendamento.NO_SHOW -> """
                        Olá, %s. Sentimos sua falta no atendimento.
                        %s
                        Se ainda tiver interesse, é só fazer um novo agendamento pelo site.
                        """.formatted(nomeCliente(agendamento), detalhesAgendamento(agendamento, proximaData(agendamento)));

                case StatusAgendamento.CONCLUIDO -> montarResumoConclusao(agendamento);

                // Etapas operacionais: não geram mensagem ao cliente.
                case StatusAgendamento.CHECK_IN, StatusAgendamento.EM_ATENDIMENTO -> null;

                default -> null;
            };

            if (mensagem != null) {
                enviarParaCliente(agendamento, mensagem);
            }

            if (StatusAgendamento.AGENDADO.equals(estado)) {
                notificarEmailConfirmacao(agendamento);
                notificarProfissionalConfirmacao(agendamento);
            }
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar a notificação de status do agendamento {}",
                    agendamento.getId(), ex);
        }
    }

    private void notificarEmailConfirmacao(Agendamento agendamento) {
        String email = emailCliente(agendamento);
        if (email == null) {
            return;
        }
        agendarAposCommit(() -> {
            try {
                notificacaoPublisher.enviarEmail(email,
                        "Agendamento confirmado — Studio Essência",
                        corpoEmailConfirmacao(agendamento));
            } catch (RuntimeException ex) {
                log.error("Falha ao publicar e-mail de confirmação do agendamento {}",
                        agendamento.getId(), ex);
            }
        });
    }

    private String corpoEmailConfirmacao(Agendamento agendamento) {
        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeCliente(agendamento)).append(",\n\n");
        corpo.append("Seu agendamento foi confirmado. Até lá! 💙\n\n");
        corpo.append(detalhesAgendamento(agendamento, proximaData(agendamento)));
        corpo.append("\n— Studio Essência");
        return corpo.toString();
    }

    private void notificarProfissionalConfirmacao(Agendamento agendamento) {
        if (agendamento.getProfissional() == null) {
            return;
        }
        String mensagem = """
                Olá, %s! Um agendamento foi confirmado. ✅
                %s
                💙 *STUDIO ESSÊNCIA*
                """.formatted(
                nomeProfissional(agendamento),
                detalhesAgendamento(agendamento, proximaData(agendamento)));
        enviar(agendamento.getProfissional().getTelefone(), mensagem);
    }

    public void notificarCancelamento(Agendamento agendamento, boolean canceladoPeloStudio) {
        try {
            boolean sinalPago = pagamentoRepository.existsSinalPago(agendamento.getId());
            String complementoSinal = complementoSinal(canceladoPeloStudio, sinalPago);

            String mensagem = """
                    Olá, %s! Seu agendamento foi cancelado.
                    %s
                    %s
                    %s
                    Para agendar novamente, é só fazer um novo agendamento pelo site.
                    💙 *STUDIO ESSENCIA*
                    """.formatted(
                    nomeCliente(agendamento),
                    detalhesAgendamento(agendamento, proximaData(agendamento)),
                    complementoMotivo(agendamento),
                    complementoSinal);

            enviarParaCliente(agendamento, mensagem);

            String email = emailCliente(agendamento);
            if (email != null) {
                agendarAposCommit(() -> {
                    try {
                        notificacaoPublisher.enviarEmail(email,
                                "Agendamento cancelado — Studio Essência",
                                corpoEmailCancelamento(agendamento, canceladoPeloStudio, sinalPago,
                                        valorSinalPago(agendamento.getId())));
                    } catch (RuntimeException ex) {
                        log.error("Falha ao publicar e-mail de cancelamento do agendamento {}",
                                agendamento.getId(), ex);
                    }
                });
            }
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar a notificação de cancelamento do agendamento {}",
                    agendamento.getId(), ex);
        }
    }

    /**
     * Avisa o cliente que UMA sessão do pacote foi cancelada. As demais sessões
     * continuam mantidas e o sinal não é devolvido.
     */
    public void notificarCancelamentoSessao(
            Agendamento agendamento,
            AgendamentoItem item
    ) {
        try {
            String mensagem = """
                    Olá, %s! Uma sessão do seu pacote foi cancelada.

                    *Sessão cancelada*
                    • Serviço: %s
                    • Profissional: %s
                    • Data: %s

                    As demais sessões do pacote seguem mantidas — o sinal
                    continua reservado para elas.%s

                    Se quiser agendar uma nova sessão, é só fazer um novo agendamento pelo site. 😊
                    💙 *STUDIO ESSÊNCIA*
                    """.formatted(
                    nomeCliente(agendamento),
                    nomeServico(item, agendamento),
                    nomeProfissional(item, agendamento),
                    formatarDataHora(item.getInicioAtendimento()),
                    complementoMotivoSessao(item));

            enviarParaCliente(agendamento, mensagem);

            String email = emailCliente(agendamento);
            if (email != null) {
                agendarAposCommit(() -> {
                    try {
                        notificacaoPublisher.enviarEmail(email,
                                "Sessão cancelada — Studio Essência",
                                corpoEmailCancelamentoSessao(agendamento, item));
                    } catch (RuntimeException ex) {
                        log.error("Falha ao publicar e-mail de sessão cancelada do agendamento {}",
                                agendamento.getId(), ex);
                    }
                });
            }
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar a notificação de sessão cancelada do agendamento {}",
                    agendamento.getId(), ex);
        }
    }

    private String complementoMotivoSessao(AgendamentoItem item) {
        String motivo = item.getCanceladoMotivo();
        return (motivo == null || motivo.isBlank())
                ? ""
                : "\n📝 *Motivo informado:* " + motivo;
    }

    private String corpoEmailCancelamentoSessao(Agendamento agendamento, AgendamentoItem item) {
        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeCliente(agendamento)).append(",\n\n");
        corpo.append("Uma sessão do seu pacote foi cancelada.\n\n");
        corpo.append("SESSÃO CANCELADA\n");
        corpo.append("Serviço: ").append(nomeServico(item, agendamento)).append('\n');
        corpo.append("Profissional: ").append(nomeProfissional(item, agendamento)).append('\n');
        corpo.append("Data: ").append(formatarDataHora(item.getInicioAtendimento())).append('\n');
        corpo.append("Pacote: ").append(nomePacote(agendamento)).append('\n');
        if (item.getCanceladoMotivo() != null && !item.getCanceladoMotivo().isBlank()) {
            corpo.append('\n');
            corpo.append("Motivo informado: ").append(item.getCanceladoMotivo()).append('\n');
        }
        corpo.append('\n');
        corpo.append("As demais sessões do pacote seguem mantidas — o sinal continua reservado para elas.\n\n");
        corpo.append("Se quiser agendar uma nova sessão, é só fazer um novo agendamento pelo site.\n\n");
        corpo.append("— Studio Essência");
        return corpo.toString();
    }

    /**
     * Lembrete ~48h antes da sessão: reforça data/horário e a janela de
     * cancelamento/reagendamento pelo site (regra das 24h).
     */
    public void notificarLembreteSessao(Agendamento agendamento, AgendamentoItem item) {
        try {
            String mensagem = """
                    Olá, %s! Passando para lembrar do seu horário.

                    *Detalhes da sessão*
                    • Serviço: %s
                    • Profissional: %s
                    • Data: %s

                    Dentro de 24h do horário, alterações só acontecem por imprevistos do studio — e cancelamento ou reagendamento podem ser feitos pela plataforma. Faltar sem cancelar é considerada no-show, sem devolução do sinal.

                    Até lá! 💙 *STUDIO ESSÊNCIA*
                    """.formatted(
                    nomeCliente(agendamento),
                    nomeServico(item, agendamento),
                    nomeProfissional(item, agendamento),
                    formatarDataHora(item.getInicioAtendimento()));

            enviarParaCliente(agendamento, mensagem);

            String email = emailCliente(agendamento);
            if (email != null) {
                agendarAposCommit(() -> {
                    try {
                        notificacaoPublisher.enviarEmail(email,
                                "Lembrete do seu horário — Studio Essência",
                                corpoEmailLembreteSessao(agendamento, item));
                    } catch (RuntimeException ex) {
                        log.error("Falha ao publicar e-mail de lembrete do agendamento {}",
                                agendamento.getId(), ex);
                    }
                });
            }
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar o lembrete do agendamento {}",
                    agendamento.getId(), ex);
        }
    }

    private String corpoEmailLembreteSessao(Agendamento agendamento, AgendamentoItem item) {
        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeCliente(agendamento)).append(",\n\n");
        corpo.append("Passando para lembrar do seu horário.\n\n");
        corpo.append("DETALHES DA SESSÃO\n");
        corpo.append("Serviço: ").append(nomeServico(item, agendamento)).append('\n');
        corpo.append("Profissional: ").append(nomeProfissional(item, agendamento)).append('\n');
        corpo.append("Data: ").append(formatarDataHora(item.getInicioAtendimento())).append('\n');
        corpo.append("Pacote: ").append(nomePacote(agendamento)).append('\n');
        corpo.append('\n');
        corpo.append("Dentro de 24h do horário, alterações só acontecem por imprevistos do studio — e cancelamento ou reagendamento podem ser feitos pela plataforma. Faltar sem cancelar é considerada no-show, sem devolução do sinal.\n\n");
        corpo.append("Até lá!\n\n");
        corpo.append("— Studio Essência");
        return corpo.toString();
    }

    private String complementoSinal(boolean canceladoPeloStudio, boolean sinalPago) {
        if (!sinalPago) {
            return "";
        }
        return canceladoPeloStudio
                ? "O sinal pago será devolvido. Nossa equipe entrará em contato com você para combinar a devolução.\n"
                : "O sinal pago será estornado. Para solicitar a devolução, entre em contato com o studio.\n";
    }

    private String complementoMotivo(Agendamento agendamento) {
        String motivo = agendamento.getCancelamentoMotivo();
        return (motivo == null || motivo.isBlank())
                ? ""
                : "Motivo informado: " + motivo + "\n";
    }

    private Double valorSinalPago(Long agendamentoId) {
        List<Double> valores = pagamentoRepository.findValoresSinalPagos(agendamentoId);
        return valores == null || valores.isEmpty() ? null : valores.get(0);
    }

    private String textoSinalCancelamento(boolean sinalPago, Double valorSinal, Boolean canceladoPeloStudio) {
        if (!sinalPago) {
            return "";
        }
        String valor = valorSinal != null ? " (" + formatarValor(valorSinal) + ")" : "";
        if (canceladoPeloStudio == null) {
            return "💳 *Sinal" + valor + ":* será devolvido conforme o combinado com o studio. Em caso de dúvidas, fale com a nossa equipe.";
        }
        return canceladoPeloStudio
                ? "💳 *Sinal" + valor + ":* será devolvido. Nossa equipe entrará em contato para combinar a devolução."
                : "💳 *Sinal" + valor + ":* será estornado. Para solicitar a devolução, entre em contato com o studio.";
    }

    private String corpoEmailCancelamento(
            Agendamento agendamento,
            boolean canceladoPeloStudio,
            boolean sinalPago,
            Double valorSinal
    ) {
        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeCliente(agendamento)).append(",\n\n");
        corpo.append("Sentimos muito, mas seu agendamento foi cancelado.\n\n");
        corpo.append("DETALHES DO AGENDAMENTO\n");
        corpo.append(detalhesAgendamento(agendamento, proximaData(agendamento)));
        corpo.append('\n');
        String motivo = agendamento.getCancelamentoMotivo();
        if (motivo != null && !motivo.isBlank()) {
            corpo.append("Motivo informado: ").append(motivo).append("\n\n");
        }
        String textoSinal = textoSinalCancelamento(sinalPago, valorSinal, canceladoPeloStudio);
        if (!textoSinal.isBlank()) {
            corpo.append("SINAL\n")
                    .append(textoSinal.replace("*", ""))
                    .append("\n\n");
        }
        corpo.append("Para agendar novamente, basta fazer um novo agendamento pelo site.\n\n");
        corpo.append("— Studio Essência");
        return corpo.toString();
    }

    public void notificarReagendamento(Agendamento agendamento, AgendamentoItem item) {
        try {
            String mensagem = """
                Olá, %s! Seu agendamento foi reagendado.
                Confira a nova data e horário.
                %s
               💙 *STUDIO ESSENCIA*
                        """.formatted(nomeCliente(agendamento), detalhesAgendamento(agendamento, proximaData(agendamento)));

            enviarParaCliente(agendamento, mensagem);

            String email = emailCliente(agendamento);
            if (email != null) {
                agendarAposCommit(() -> {
                    try {
                        notificacaoPublisher.enviarEmail(email,
                                "Agendamento reagendado — Studio Essência",
                                corpoEmailReagendamento(agendamento));
                    } catch (RuntimeException ex) {
                        log.error("Falha ao publicar e-mail de reagendamento do agendamento {}",
                                agendamento.getId(), ex);
                    }
                });
            }
            /*"""
                    Olá, %s! Um horário do seu agendamento foi alterado.

                    Pacote: %s
                    Serviço: %s
                    Profissional: %s
                    Nova data/hora: %s

                    Confira os detalhes no painel do Studio Essência.
                    """.formatted(
                    nomeCliente(agendamento),
                    nomePacote(agendamento),
                    nomeServico(item, agendamento),
                    nomeProfissional(item, agendamento),
                    formatarDataHora(item.getInicioAtendimento()));
            */
        } catch (RuntimeException ex) {
            log.error("Não foi possível montar a notificação de reagendamento do agendamento {}",
                    agendamento.getId(), ex);
        }
    }

    private String mensagemCancelamento(Agendamento agendamento) {
        String motivo = agendamento.getCancelamentoMotivo();
        String complemento = (motivo == null || motivo.isBlank())
                ? ""
                : "\nMotivo informado: " + motivo + "\n";

        return """
                Olá, %s. Seu agendamento foi cancelado.
                %s
                %s
                Para agendar novamente, é só fazer um novo agendamento pelo site.
                """.formatted(
                nomeCliente(agendamento),
                detalhesAgendamento(agendamento, proximaData(agendamento)),
                complemento);
    }

    private String montarResumoConclusao(Agendamento agendamento) {
        List<AgendamentoItem> itens = itensOrdenados(agendamento);

        StringBuilder sessoes = new StringBuilder();
        for (AgendamentoItem item : itens) {
            sessoes.append("- ")
                    .append(formatarDataHora(item.getInicioAtendimento()))
                    .append(" | ")
                    .append(nomeServico(item, agendamento))
                    .append(" | ")
                    .append(nomeProfissional(item, agendamento))
                    .append("\n");
        }

        if (sessoes.isEmpty()) {
            sessoes.append("- ").append(formatarDataHora(proximaData(agendamento))).append("\n");
        }

        int quantidadeSessoes = itens.isEmpty() ? totalSessoes(agendamento) : itens.size();

        return """
                Olá, %s! Seu atendimento foi concluído. Obrigado pela visita!

                RESUMO DO AGENDAMENTO
                Pacote: %s
                Serviço: %s
                Profissional: %s
                Sessões (%d):
                %s
                Valor total: %s

                Esperamos você na próxima!
                """.formatted(
                nomeCliente(agendamento),
                nomePacote(agendamento),
                nomeServico(agendamento),
                nomeProfissional(agendamento),
                quantidadeSessoes,
                sessoes.toString().stripTrailing(),
                formatarValor(agendamento.getPrecoFinal()));
    }

    private String detalhesAgendamento(Agendamento agendamento, LocalDateTime dataHora) {
        return """
                Pacote: %s
                Serviço: %s
                Profissional: %s
                Próxima sessão: %s
                Sessões: %d
                Valor: %s
                """.formatted(
                nomePacote(agendamento),
                nomeServico(agendamento),
                nomeProfissional(agendamento),
                formatarDataHora(dataHora),
                totalSessoes(agendamento),
                formatarValor(agendamento.getPrecoFinal()));
    }

    private void enviarParaCliente(Agendamento agendamento, String mensagem) {
        String telefone = agendamento.getCliente() == null
                ? null
                : agendamento.getCliente().getTelefone();

        enviar(telefone, mensagem);
    }

    private void enviar(String telefone, String mensagem) {
        if (telefone == null || telefone.isBlank()) {
            log.warn("Notificação não enviada: cliente/profissional sem telefone cadastrado");
            return;
        }

        agendarAposCommit(() -> {
            try {
                notificacaoPublisher.enviarWhatsApp(telefone, mensagem);
            } catch (RuntimeException ex) {
                // A troca de status já foi confirmada; uma falha no broker não deve
                // desfazer a operação. O worker mantém retentativas e DLQ do seu lado.
                log.error("Falha ao publicar notificação de WhatsApp para {}", telefone, ex);
            }
        });
    }

    private void agendarAposCommit(Runnable envio) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envio.run();
                }
            });
            return;
        }

        envio.run();
    }

    private String emailCliente(Agendamento agendamento) {
        if (agendamento.getCliente() == null
                || agendamento.getCliente().getUsuario() == null) {
            return null;
        }
        String email = agendamento.getCliente().getUsuario().getEmail();
        return email == null || email.isBlank() ? null : email;
    }

    private String corpoEmailReagendamento(Agendamento agendamento) {
        StringBuilder corpo = new StringBuilder();
        corpo.append("Olá, ").append(nomeCliente(agendamento)).append(",\n\n");
        corpo.append("Seu agendamento foi reagendado. Confira a nova data e horário.\n\n");
        corpo.append(detalhesAgendamento(agendamento, proximaData(agendamento)));
        corpo.append("\n— Studio Essência");
        return corpo.toString();
    }

    private List<AgendamentoItem> itensOrdenados(Agendamento agendamento) {
        if (agendamento.getItens() == null) {
            return List.of();
        }
        return agendamento.getItens().stream()
                .filter(item -> item.getInicioAtendimento() != null)
                .sorted(Comparator.comparing(AgendamentoItem::getInicioAtendimento))
                .toList();
    }

    private LocalDateTime proximaData(Agendamento agendamento) {
        List<AgendamentoItem> itens = itensOrdenados(agendamento);
        if (itens.isEmpty()) {
            return null;
        }

        LocalDateTime agora = LocalDateTime.now();
        return itens.stream()
                .map(AgendamentoItem::getInicioAtendimento)
                .filter(data -> !data.isBefore(agora))
                .findFirst()
                .orElseGet(() -> itens.getLast().getInicioAtendimento());
    }

    private String nomeCliente(Agendamento agendamento) {
        return agendamento.getCliente() != null && agendamento.getCliente().getNome() != null
                ? agendamento.getCliente().getNome()
                : "cliente";
    }

    private String nomePacote(Agendamento agendamento) {
        return agendamento.getPacote() != null && agendamento.getPacote().getNome() != null
                ? agendamento.getPacote().getNome()
                : "Não informado";
    }

    private String nomeServico(Agendamento agendamento) {
        return agendamento.getPacote() != null
                && agendamento.getPacote().getServico() != null
                && agendamento.getPacote().getServico().getNome() != null
                ? agendamento.getPacote().getServico().getNome()
                : "Não informado";
    }

    private String nomeServico(AgendamentoItem item, Agendamento agendamento) {
        return item.getServico() != null && item.getServico().getNome() != null
                ? item.getServico().getNome()
                : nomeServico(agendamento);
    }

    private String nomeProfissional(Agendamento agendamento) {
        return agendamento.getProfissional() != null
                && agendamento.getProfissional().getNome() != null
                ? agendamento.getProfissional().getNome()
                : "Não informado";
    }

    private String nomeProfissional(AgendamentoItem item, Agendamento agendamento) {
        return item.getProfissional() != null && item.getProfissional().getNome() != null
                ? item.getProfissional().getNome()
                : nomeProfissional(agendamento);
    }

    private int totalSessoes(Agendamento agendamento) {
        if (agendamento.getPacote() != null && agendamento.getPacote().getTotalSessoes() != null) {
            return agendamento.getPacote().getTotalSessoes();
        }
        return agendamento.getItens() == null ? 0 : agendamento.getItens().size();
    }

    private String estadoNormalizado(Agendamento agendamento) {
        if (agendamento.getStatusAgendamento() == null
                || agendamento.getStatusAgendamento().getEstado() == null) {
            return null;
        }
        return agendamento.getStatusAgendamento().getEstado().trim().toLowerCase(PT_BR);
    }

    private String formatarDataHora(LocalDateTime dataHora) {
        return dataHora == null ? "a definir" : DATA_HORA.format(dataHora);
    }

    private String formatarValor(Double valor) {
        return valor == null ? "a definir" : NumberFormat.getCurrencyInstance(PT_BR).format(valor);
    }
}
