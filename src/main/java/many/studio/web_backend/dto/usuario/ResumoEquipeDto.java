package many.studio.web_backend.dto.usuario;

public class ResumoEquipeDto {

    private Long funcionariosAtivos;
    private Long clientesAtivos;
    private Long clientesAtendidos;

    public ResumoEquipeDto() {}

    public ResumoEquipeDto(Long funcionariosAtivos, Long clientesAtivos, Long clientesAtendidos) {
        this.funcionariosAtivos = funcionariosAtivos;
        this.clientesAtivos = clientesAtivos;
        this.clientesAtendidos = clientesAtendidos;
    }

    public Long getFuncionariosAtivos() {
        return funcionariosAtivos;
    }

    public void setFuncionariosAtivos(Long funcionariosAtivos) {
        this.funcionariosAtivos = funcionariosAtivos;
    }

    public Long getClientesAtivos() {
        return clientesAtivos;
    }

    public void setClientesAtivos(Long clientesAtivos) {
        this.clientesAtivos = clientesAtivos;
    }

    public Long getClientesAtendidos() {
        return clientesAtendidos;
    }

    public void setClientesAtendidos(Long clientesAtendidos) {
        this.clientesAtendidos = clientesAtendidos;
    }
}
