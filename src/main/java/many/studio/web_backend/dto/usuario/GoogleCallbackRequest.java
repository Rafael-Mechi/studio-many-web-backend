package many.studio.web_backend.dto.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public class GoogleCallbackRequest {

    @NotBlank
    @Schema(description = "Authorization code retornado pelo Google no redirect OAuth", example = "4/0AXlq...")
    private String code;

    @NotBlank
    @Schema(description = "Redirect URI usada na autorizacao (deve estar cadastrada no Google Cloud)", example = "http://localhost:5173/auth/google/callback")
    private String redirectUri;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }
}
