package many.studio.web_backend.dto.usuario;

public class ResumoEquipeDto {

    private Long funcionariosAtivos;
    private Long clientesAtendidos;

    public ResumoEquipeDto() {}

    public ResumoEquipeDto(Long funcionariosAtivos, Long clientesAtendidos) {
        this.funcionariosAtivos = funcionariosAtivos;
        this.clientesAtendidos = clientesAtendidos;
    }

    public Long getFuncionariosAtivos() {
        return funcionariosAtivos;
    }

    public void setFuncionariosAtivos(Long funcionariosAtivos) {
        this.funcionariosAtivos = funcionariosAtivos;
    }

    public Long getClientesAtendidos() {
        return clientesAtendidos;
    }

    public void setClientesAtendidos(Long clientesAtendidos) {
        this.clientesAtendidos = clientesAtendidos;
    }
}
