package many.studio.web_backend.dto.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public class GoogleLoginRequest {

    @NotBlank
    @Schema(description = "ID token (credential) retornado pelo Google Sign-In", example = "eyJhbGciOi...")
    private String credential;

    public String getCredential() {
        return credential;
    }

    public void setCredential(String credential) {
        this.credential = credential;
    }
}
