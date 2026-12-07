package many.studio.web_backend.dto.anamnese;

public class AnamneseRequest extends AnamneseDados {
    private Long cliente;

    public AnamneseRequest(){}

    public Long getCliente() {
        return cliente;
    }

    public void setCliente(Long cliente) {
        this.cliente = cliente;
    }
}
