package many.studio.web_backend.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import many.studio.web_backend.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

/**
 * Valida o ID token (credential) emitido pelo Google Identity Services.
 *
 * <p>A verificacao e feita pelo {@link GoogleIdTokenVerifier}, que valida a
 * assinatura RS256 do token contra os certificados publicos do Google,
 * a expiracao e a audience configurada em {@code google.client-id}.</p>
 */
@Service
public class GoogleLoginService {

    private final GoogleIdTokenVerifier verifier;

    public GoogleLoginService(@Value("${google.client-id:}") String clientId) {
        this.verifier = new GoogleIdTokenVerifier.Builder(
                        new NetHttpTransport(),
                        GsonFactory.getDefaultInstance())
                .setAudience(List.of(clientId))
                .build();
    }

    /**
     * Verifica a credential recebida do frontend e extrai os dados do usuario.
     *
     * @param credential ID token JWT retornado pelo Google Sign-In
     * @return dados do usuario autenticado pelo Google
     * @throws BadRequestException se a credential for invalida, expirada,
     *         tiver audience incorreta ou nao contiver e-mail
     */
    public GoogleLoginInfo verificar(String credential) {
        if (credential == null || credential.isBlank()) {
            throw new BadRequestException("Credencial do Google não informada");
        }

        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(credential);
        } catch (GeneralSecurityException | IOException e) {
            throw new BadRequestException("Falha ao validar credencial do Google");
        }

        if (idToken == null) {
            throw new BadRequestException("Credencial do Google inválida ou expirada");
        }

        GoogleIdToken.Payload payload = idToken.getPayload();

        String email = payload.getEmail();
        if (email == null || email.isBlank()) {
            throw new BadRequestException("Token do Google não contém e-mail");
        }

        // Rejeita explicitamente e-mails nao verificados pelo Google
        if (Boolean.FALSE.equals(payload.getEmailVerified())) {
            throw new BadRequestException("E-mail do Google não verificado");
        }

        return new GoogleLoginInfo(
                email.trim().toLowerCase(),
                comoString(payload.get("name")),
                comoString(payload.get("picture"))
        );
    }

    private static String comoString(Object valor) {
        return valor != null ? valor.toString() : null;
    }

    /**
     * Dados extraidos do ID token do Google.
     */
    public record GoogleLoginInfo(String email, String nome, String fotoUrl) {
    }
}
