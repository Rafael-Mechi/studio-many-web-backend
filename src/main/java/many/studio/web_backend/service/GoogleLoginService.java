package many.studio.web_backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import many.studio.web_backend.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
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

    private static final String TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";

    private final GoogleIdTokenVerifier verifier;
    private final String clientId;
    private final String clientSecret;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GoogleLoginService(
            @Value("${google.client-id:}") String clientId,
            @Value("${google.client-secret:}") String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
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

    public GoogleLoginInfo trocarCodigo(String code, String redirectUri) {
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new BadRequestException("Login com Google não configurado no servidor");
        }
        if (code == null || code.isBlank() || redirectUri == null || redirectUri.isBlank()) {
            throw new BadRequestException("Code ou redirectUri do Google não informados");
        }

        String form = String.join("&",
                "code=" + URLEncoder.encode(code, StandardCharsets.UTF_8),
                "client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8),
                "client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8),
                "redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8),
                "grant_type=authorization_code");

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(TOKEN_ENDPOINT))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BadRequestException("Falha ao contatar o Google para validar o login");
        } catch (IOException e) {
            throw new BadRequestException("Falha ao contatar o Google para validar o login");
        }

        if (response.statusCode() != 200) {
            throw new BadRequestException("Código do Google inválido ou expirado");
        }

        try {
            JsonNode idToken = objectMapper.readTree(response.body()).get("id_token");
            if (idToken == null) {
                throw new BadRequestException("Resposta do Google sem id_token");
            }
            return verificar(idToken.asText());
        } catch (IOException e) {
            throw new BadRequestException("Falha ao interpretar resposta do Google");
        }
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
