package many.studio.web_backend.dto.agendamento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class ResumoAgendamento {
    private Long id;
    private Long itemId;
    private Long clienteId;
    private LocalDate data;
    private LocalTime hora;
    private Long servicoId;
    private String servicoNome;
    private Double servicoPreco;
    private Integer servicoDuracao;
    private String categoria;
    private Long pacoteId;
    private String pacoteNome;
    private Long profissionalId;
    private String profissionalEmail;
    private String profissionalNome;
    private String profissionalTelefone;
    private String profissionalFotoUrl;
    private String statusAgendamento;
    private Double sinalPago;
    private Boolean sinalDevolvido;
    private LocalDateTime sinalDevolvidoEm;
    private Boolean sessaoCancelada;
    private Integer totalSessoes;

    public ResumoAgendamento(
            Long id,
            Long itemId,
            Long clienteId,
            LocalDateTime inicioAtendimento,
            Long servicoId,
            String servicoNome,
            Double servicoPreco,
            Integer servicoDuracao,
            String categoria,
            Long pacoteId,
            String pacoteNome,
            Long profissionalId,
            String profissionalEmail, String profissionalNome,
            String profissionalTelefone, String profissionalFotoUrl,
            String statusAgendamento,
            Double sinalPago,
            Boolean sinalDevolvido,
            LocalDateTime sinalDevolvidoEm,
            Boolean sessaoCancelada,
            Integer totalSessoes
    ) {
        this.id = id;
        this.itemId = itemId;
        this.clienteId = clienteId;
        this.data = inicioAtendimento.toLocalDate();
        this.hora = inicioAtendimento.toLocalTime();
        this.servicoId = servicoId;
        this.servicoNome = servicoNome;
        this.servicoPreco = servicoPreco;
        this.servicoDuracao = servicoDuracao;
        this.categoria = categoria;
        this.pacoteId = pacoteId;
        this.pacoteNome = pacoteNome;
        this.profissionalId = profissionalId;
        this.profissionalEmail = profissionalEmail;
        this.profissionalNome = profissionalNome;
        this.profissionalTelefone = profissionalTelefone;
        this.profissionalFotoUrl = profissionalFotoUrl;
        this.statusAgendamento = statusAgendamento;
        this.sinalPago = sinalPago;
        this.sinalDevolvido = sinalDevolvido;
        this.sinalDevolvidoEm = sinalDevolvidoEm;
        this.sessaoCancelada = sessaoCancelada;
        this.totalSessoes = totalSessoes;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public LocalTime getHora() {
        return hora;
    }

    public void setHora(LocalTime hora) {
        this.hora = hora;
    }

    public Long getServicoId() {
        return servicoId;
    }

    public void setServicoId(Long servicoId) {
        this.servicoId = servicoId;
    }

    public String getServicoNome() {
        return servicoNome;
    }

    public void setServicoNome(String servicoNome) {
        this.servicoNome = servicoNome;
    }

    public Double getServicoPreco() {
        return servicoPreco;
    }

    public void setServicoPreco(Double servicoPreco) {
        this.servicoPreco = servicoPreco;
    }

    public Integer getServicoDuracao() {
        return servicoDuracao;
    }

    public void setServicoDuracao(Integer servicoDuracao) {
        this.servicoDuracao = servicoDuracao;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Long getPacoteId() {
        return pacoteId;
    }

    public void setPacoteId(Long pacoteId) {
        this.pacoteId = pacoteId;
    }

    public String getPacoteNome() {
        return pacoteNome;
    }

    public void setPacoteNome(String pacoteNome) {
        this.pacoteNome = pacoteNome;
    }

    public Long getProfissionalId() {
        return profissionalId;
    }

    public void setProfissionalId(Long profissionalId) {
        this.profissionalId = profissionalId;
    }

    public String getProfissionalEmail() {
        return profissionalEmail;
    }

    public void setProfissionalEmail(String profissionalEmail) {
        this.profissionalEmail = profissionalEmail;
    }

    public String getProfissionalTelefone() {
        return profissionalTelefone;
    }

    public void setProfissionalTelefone(String profissionalTelefone) {
        this.profissionalTelefone = profissionalTelefone;
    }

    public String getProfissionalFotoUrl() {
        return profissionalFotoUrl;
    }

    public void setProfissionalFotoUrl(String profissionalFotoUrl) {
        this.profissionalFotoUrl = profissionalFotoUrl;
    }

    public String getStatusAgendamento() {
        return statusAgendamento;
    }

    public void setStatusAgendamento(String statusAgendamento) {
        this.statusAgendamento = statusAgendamento;
    }

    public String getProfissionalNome() {
        return profissionalNome;
    }

    public void setProfissionalNome(String profissionalNome) {
        this.profissionalNome = profissionalNome;
    }

    public Double getSinalPago() {
        return sinalPago;
    }

    public void setSinalPago(Double sinalPago) {
        this.sinalPago = sinalPago;
    }

    public Boolean getSinalDevolvido() {
        return sinalDevolvido;
    }

    public void setSinalDevolvido(Boolean sinalDevolvido) {
        this.sinalDevolvido = sinalDevolvido;
    }

    public LocalDateTime getSinalDevolvidoEm() {
        return sinalDevolvidoEm;
    }

    public void setSinalDevolvidoEm(LocalDateTime sinalDevolvidoEm) {
        this.sinalDevolvidoEm = sinalDevolvidoEm;
    }

    public Boolean getSessaoCancelada() {
        return sessaoCancelada;
    }

    public void setSessaoCancelada(Boolean sessaoCancelada) {
        this.sessaoCancelada = sessaoCancelada;
    }

    public Integer getTotalSessoes() {
        return totalSessoes;
    }

    public void setTotalSessoes(Integer totalSessoes) {
        this.totalSessoes = totalSessoes;
    }
}