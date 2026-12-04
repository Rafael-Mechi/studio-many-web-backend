package many.studio.web_backend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import many.studio.web_backend.exception.ErrorResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class AutenticacaoEntryPoint implements AuthenticationEntryPoint {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        int status;
        String error;
        String message;

        if (authException instanceof BadCredentialsException) {
            status = HttpServletResponse.SC_UNAUTHORIZED;
            error = "Unauthorized";
            message = authException.getMessage() != null
                    ? authException.getMessage()
                    : "E-mail ou senha inválidos";
        } else if (authException instanceof InsufficientAuthenticationException) {
            // 401: token ausente ou sessão não autenticada
            status = HttpServletResponse.SC_UNAUTHORIZED;
            error = "Unauthorized";
            message = "Não autorizado";
        } else {
            // 403: autenticado, mas sem permissão suficiente para o recurso
            status = HttpServletResponse.SC_FORBIDDEN;
            error = "Forbidden";
            message = "Acesso negado";
        }

        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                status,
                error,
                message,
                request.getRequestURI()
        );

        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(paraJson(errorResponse));
    }

    private String paraJson(ErrorResponse error) {
        return "{"
                + "\"timestamp\":\"" + FORMATO_DATA.format(error.timestamp()) + "\","
                + "\"status\":" + error.status() + ","
                + "\"error\":\"" + escapar(error.error()) + "\","
                + "\"message\":\"" + escapar(error.message()) + "\","
                + "\"path\":\"" + escapar(error.path()) + "\""
                + "}";
    }

    private String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
