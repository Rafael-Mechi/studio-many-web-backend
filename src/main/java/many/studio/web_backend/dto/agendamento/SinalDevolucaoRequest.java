package many.studio.web_backend.dto.agendamento;

import jakarta.validation.constraints.Size;

public class SinalDevolucaoRequest {

    private Boolean devolvido;

    @Size(max = 500)
    private String observacao;

    public Boolean getDevolvido() {
        return devolvido;
    }

    public void setDevolvido(Boolean devolvido) {
        this.devolvido = devolvido;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }
}
