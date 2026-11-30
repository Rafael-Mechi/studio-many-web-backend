package many.studio.web_backend.dto.config;

import jakarta.validation.constraints.Size;

public class MeuPerfilUpdateRequest {

    @Size(max = 75, message = "Nome deve ter no máximo 75 caracteres")
    private String nome;

    @Size(max = 20, message = "Telefone inválido")
    private String telefone;

    @Size(max = 20, message = "CPF inválido")
    private String documento;

    @Size(max = 255, message = "URL da foto inválida")
    private String fotoUrl;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public void setFotoUrl(String fotoUrl) {
        this.fotoUrl = fotoUrl;
    }
}
