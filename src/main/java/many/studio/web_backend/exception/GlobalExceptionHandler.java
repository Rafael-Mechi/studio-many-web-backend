package many.studio.web_backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Map<String, String> MENSAGENS_CAMPOS = Map.ofEntries(
            Map.entry("nome", "Nome inválido"),
            Map.entry("nomeCategoria", "Nome inválido"),
            Map.entry("email", "E-mail inválido"),
            Map.entry("senha", "Senha inválida"),
            Map.entry("senhaNova", "Senha inválida"),
            Map.entry("senhaConfirmacao", "Confirmação de senha inválida"),
            Map.entry("telefone", "Telefone inválido"),
            Map.entry("documento", "CPF inválido"),
            Map.entry("cpf", "CPF inválido"),
            Map.entry("foto", "Foto inválida"),
            Map.entry("fotoUrl", "Foto inválida"),
            Map.entry("imagem", "Imagem inválida"),
            Map.entry("descricao", "Descrição inválida"),
            Map.entry("preco", "Preço inválido"),
            Map.entry("precoTotal", "Preço inválido"),
            Map.entry("sinalValor", "Valor do sinal inválido"),
            Map.entry("valor", "Valor inválido"),
            Map.entry("totalSessoes", "Quantidade de sessões inválida"),
            Map.entry("quantidade", "Quantidade inválida"),
            Map.entry("validadeDias", "Validade inválida"),
            Map.entry("destino", "Telefone inválido"),
            Map.entry("codigo", "Código inválido"),
            Map.entry("otp", "Código inválido"),
            Map.entry("resetToken", "Sessão inválida"),
            Map.entry("inicio", "Início inválido"),
            Map.entry("fim", "Fim inválido"),
            Map.entry("horaInicio", "Horário de início inválido"),
            Map.entry("horaFim", "Horário de fim inválido"),
            Map.entry("data", "Data inválida"),
            Map.entry("diaSemana", "Dia da semana inválido"),
            Map.entry("servicoId", "Serviço inválido"),
            Map.entry("pacoteId", "Pacote inválido"),
            Map.entry("profissionalId", "Profissional inválido"),
            Map.entry("clienteId", "Cliente inválido"),
            Map.entry("perfilId", "Perfil inválido"),
            Map.entry("categoriaId", "Categoria inválida"),
            Map.entry("categoria", "Categoria inválida"),
            Map.entry("tipo", "Tipo inválido"),
            Map.entry("tipoPagamento", "Tipo de pagamento inválido"),
            Map.entry("status", "Status inválido"),
            Map.entry("role", "Perfil inválido"),
            Map.entry("ativo", "Status inválido"),
            Map.entry("jornada", "Jornada inválida"),
            Map.entry("almoco", "Almoço inválido"),
            Map.entry("intervalo", "Intervalo inválido"),
            Map.entry("itens", "Itens inválidos"),
            Map.entry("servicos", "Serviços inválidos"),
            Map.entry("dias", "Dias inválidos"),
            Map.entry("comprovante", "Comprovante inválido"),
            Map.entry("arquivo", "Arquivo inválido")
    );

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                401,
                "Unauthorized",
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(401).body(error);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEntityNotFound(
            EntityNotFoundException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                404,
                "Not Found",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(404)
                .body(error);
    }

    @ExceptionHandler(EntityConflictException.class)
    public ResponseEntity<ErrorResponse> handleEntityConflict(
            EntityConflictException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                409,
                "Conflict",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(409)
                .body(error);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleEntityForbidden(
            ForbiddenException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                403,
                "Forbidden",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(403)
                .body(error);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(
            BadRequestException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                400,
                "Bad Request",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(400)
                .body(error);
    }

    @ExceptionHandler(S3Exception.class)
    public ResponseEntity<ErrorResponse> handleS3(
            S3Exception ex,
            HttpServletRequest request
    ) {

        String detalheAws = ex.awsErrorDetails() != null
                ? ex.awsErrorDetails().errorMessage()
                : ex.getMessage();

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                502,
                "Bad Gateway",
                "Falha no armazenamento do arquivo (S3): " + detalheAws,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(502)
                .body(error);
    }

    @ExceptionHandler(SdkClientException.class)
    public ResponseEntity<ErrorResponse> handleSdkClient(
            SdkClientException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                502,
                "Bad Gateway",
                "Não foi possível autenticar/conectar ao AWS (S3): " + ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(502)
                .body(error);
    }

    @ExceptionHandler(OtpInvalidoException.class)
    public ResponseEntity<ErrorResponse> handleOtpInvalido(
            OtpInvalidoException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                422,
                "Unprocessable Entity",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(422)
                .body(error);
    }

    @ExceptionHandler(NonAuthorizedException.class)
    public ResponseEntity<ErrorResponse> handleNonAuthorized(
            NonAuthorizedException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                401,
                "Unauthorized",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(401)
                .body(error);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                403,
                "Forbidden",
                "Você não tem permissão para acessar este recurso",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(403)
                .body(error);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request
    ) {

        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        String mensagem = ex.getReason() != null
                ? ex.getReason()
                : (status != null ? status.getReasonPhrase() : "Erro na requisição");

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                ex.getStatusCode().value(),
                status != null ? status.getReasonPhrase() : "Error",
                mensagem,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {

        var fieldErrors = ex.getBindingResult().getFieldErrors();

        var camposObrigatorios = fieldErrors.stream()
                .filter(this::ehCampoObrigatorio)
                .map(FieldError::getField)
                .collect(Collectors.toSet());

        String mensagem = fieldErrors.stream()
                .filter(fieldError -> !camposObrigatorios.contains(fieldError.getField())
                        || ehCampoObrigatorio(fieldError))
                .map(fieldError -> ehCampoObrigatorio(fieldError)
                        ? "Preencher todos os campos"
                        : mensagemCampoInvalido(fieldError))
                .distinct()
                .collect(Collectors.joining("; "));

        if (mensagem.isEmpty()) {
            mensagem = "Dados inválidos na requisição";
        }

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                400,
                "Bad Request",
                mensagem,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(400)
                .body(error);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequestPayload(
            Exception ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                400,
                "Bad Request",
                "Requisição inválida: verifique os dados enviados",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(400)
                .body(error);
    }

    private boolean ehCampoObrigatorio(FieldError fieldError) {
        return java.util.Arrays.stream(fieldError.getCodes())
                .anyMatch(code -> code.contains("NotBlank")
                        || code.contains("NotNull")
                        || code.contains("NotEmpty"));
    }

    private String mensagemCampoInvalido(FieldError fieldError) {
        String campo = extrairNomeCampo(fieldError.getField());
        String mensagem = MENSAGENS_CAMPOS.get(campo);
        if (mensagem != null) {
            return mensagem;
        }
        return capitalizar(humanizar(campo)) + " inválido";
    }

    private String extrairNomeCampo(String campo) {
        if (campo == null) {
            return "";
        }
        // Campos aninhados chegam como "itens[0].pacoteId" ou "usuario.email"
        int inicio = Math.max(campo.lastIndexOf('.'), campo.lastIndexOf('['));
        return inicio >= 0 ? campo.substring(inicio + 1).replace("]", "") : campo;
    }

    private String capitalizar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return valor;
        }
        return Character.toUpperCase(valor.charAt(0)) + valor.substring(1);
    }

    private String humanizar(String campo) {
        if (campo == null) {
            return "";
        }
        return campo
                .replaceAll("([a-z])([A-Z])", "$1 $2")
                .replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                400,
                "Bad Request",
                ex.getMessage() != null ? ex.getMessage() : "Dados inválidos na requisição",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(400)
                .body(error);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                409,
                "Conflict",
                "Registro duplicado ou vinculado a outro cadastro",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(409)
                .body(error);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                413,
                "Payload Too Large",
                "Arquivo muito grande. O tamanho máximo permitido é 2 MB",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(413)
                .body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(
            Exception ex,
            HttpServletRequest request
    ) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                500,
                "Internal Server Error",
                "Erro interno do servidor. Tente novamente mais tarde",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(500)
                .body(error);
    }
}