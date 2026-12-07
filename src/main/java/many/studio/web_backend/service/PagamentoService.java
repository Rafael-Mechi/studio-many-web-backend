package many.studio.web_backend.service;

import jakarta.transaction.Transactional;
import many.studio.web_backend.dto.ComprovanteResponse;
import many.studio.web_backend.dto.pagamento.PagamentoRequest;
import many.studio.web_backend.entity.*;
import many.studio.web_backend.exception.BadRequestException;
import many.studio.web_backend.exception.EntityConflictException;
import many.studio.web_backend.exception.EntityNotFoundException;
import many.studio.web_backend.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.time.LocalDateTime;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.*;

import static org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK;

@Service
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final StatusAgendamentoRepository statusAgendamentoRepository;
    private final StatusPagamentoRepository statusPagamentoRepository;
    private final TipoPagamentoRepository tipoPagamentoRepository;
    private final ComprovanteRepository comprovanteRepository;
    private final NotificacaoAgendamentoService notificacaoAgendamentoService;

    @Value("${aws.s3.bucket.comprovantes}")
    private String bucketComprovantes;

    @Value("${aws.s3.prefix.comprovantes:}")
    private String prefixComprovantes;

    @Value("${aws.s3.region}")
    private String awsRegion;

    private final S3Client s3Client;

    public PagamentoService(PagamentoRepository pagamentoRepository, AgendamentoRepository agendamentoRepository,
                            StatusAgendamentoRepository statusAgendamentoRepository,
                            StatusPagamentoRepository statusPagamentoRepository, TipoPagamentoRepository tipoPagamentoRepository, ComprovanteRepository comprovanteRepository, S3Client s3Client,
                            NotificacaoAgendamentoService notificacaoAgendamentoService) {
        this.pagamentoRepository = pagamentoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.statusAgendamentoRepository = statusAgendamentoRepository;
        this.statusPagamentoRepository = statusPagamentoRepository;
        this.tipoPagamentoRepository = tipoPagamentoRepository;
        this.comprovanteRepository = comprovanteRepository;
        this.s3Client = s3Client;
        this.notificacaoAgendamentoService = notificacaoAgendamentoService;
    }

    @Transactional
    public List<Pagamento> criarSinal(
            List<Long> idAgendamentos,
            MultipartFile comprovante) {

        List<Pagamento> pagamentos = new ArrayList<>();
        List<String> arquivosEnviados = new ArrayList<>();

        // Registra a compensação antes de iniciar os uploads.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            for (String key : arquivosEnviados) {
                                try {
                                    s3Client.deleteObject(
                                            DeleteObjectRequest.builder()
                                                    .bucket(bucketComprovantes)
                                                    .key(key)
                                                    .build()
                                    );
                                } catch (Exception e) {
                                    System.out.println("Erro ao persistir no banco. Comprovante enviado ao bucket deletado para evitar arquivo órfão. Erro: " + e.getStackTrace());
                                }
                            }
                        }
                    }
                }
        );

        StatusAgendamento statusAgendamento =
                statusAgendamentoRepository
                        .findByEstado(StatusAgendamento.SOLICITAR_CONFIRMACAO)
                        .orElseThrow(() ->
                                new EntityNotFoundException(
                                        "Status de agendamento não encontrado"));

        StatusPagamento status =
                statusPagamentoRepository.findByEstado("pago");

        if (status == null) {
            throw new IllegalStateException("Status de pagamento 'pago' não encontrado");
        }

        TipoPagamento tipoPagamento =
                tipoPagamentoRepository.findByTipo("sinal");

        if (tipoPagamento == null) {
            throw new IllegalStateException("Tipo de pagamento 'sinal' não encontrado");
        }

        String extensao = obterExtensao(comprovante);

        try {
            for (Long id : idAgendamentos) {

                Agendamento agendamento =
                        agendamentoRepository.findById(id)
                                .orElseThrow(() ->
                                        new EntityNotFoundException(
                                                "Agendamento não encontrado: " + id));

                if (reservaSinalExpirada(agendamento)) {
                    throw new EntityConflictException(
                            "O prazo para envio do comprovante expirou. O horário foi liberado — faça um novo agendamento.");
                }

                String nomeCliente =
                        agendamento.getCliente().getNome();

                String keyName = enviarComprovanteS3(
                        s3Client,
                        comprovante,
                        agendamento.getId(),
                        nomeCliente,
                        extensao
                );

                // Guarda a chave assim que o upload retorna com sucesso.
                arquivosEnviados.add(keyName);

                Pagamento pagamento = new Pagamento();

                pagamento.setValor(
                        agendamento.getPacote()
                                .getServico()
                                .getSinalValor()
                );

                pagamento.setAgendamento(agendamento);
                pagamento.setTipoPagamento(tipoPagamento);
                pagamento.setStatusPagamento(status);
                pagamento.setComprovanteUrl(keyName);

                Pagamento saved = pagamentoRepository.save(pagamento);

                agendamento.setStatusAgendamento(statusAgendamento);
                agendamentoRepository.save(agendamento);
                notificacaoAgendamentoService.notificarStatus(agendamento);

                pagamentos.add(saved);
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Erro ao ler o comprovante.", e);
        }

        return pagamentos;
    }

    private String enviarComprovanteS3(
            S3Client s3Client,
            MultipartFile comprovante,
            Long idAgendamento,
            String nomeCliente,
            String extensao) throws IOException {


        String nomeArquivo = gerarNomeComprovante(
                idAgendamento,
                nomeCliente,
                extensao
        );

        String keyName = normalizarPrefixo(prefixComprovantes) + nomeArquivo;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketComprovantes)
                .key(keyName)
                .contentType(comprovante.getContentType())
                .build();

        s3Client.putObject(
                request,
                RequestBody.fromBytes(comprovante.getBytes())
        );

        return keyName;
    }

    public ComprovanteResponse buscarComprovantePorAgendamento(
            Long agendamentoId) {

        Pagamento pagamento = pagamentoRepository
                .findByAgendamentoId(agendamentoId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Comprovante não encontrado"
                ));

        String keyName = pagamento.getComprovanteUrl();

        if (keyName == null || keyName.isBlank()) {
            throw new EntityNotFoundException(
                    "Comprovante não encontrado no pagamento"
            );
        }

        try (S3Client s3Client = S3Client.builder()
                .region(Region.of(awsRegion))
                .build()) {

            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketComprovantes)
                    .key(keyName)
                    .build();

            ResponseBytes<GetObjectResponse> arquivo =
                    s3Client.getObjectAsBytes(request);

            String arquivoBase64 = Base64.getEncoder()
                    .encodeToString(arquivo.asByteArray());

            String tipoArquivo = arquivo.response().contentType();

            return new ComprovanteResponse(
                    arquivoBase64,
                    tipoArquivo
            );

        }
    }

    private String normalizarPrefixo(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "";
        }
        return prefix.endsWith("/") ? prefix : prefix + "/";
    }

    private String gerarNomeComprovante(
            Long idAgendamento,
            String nomeCliente,
            String extensao) {

        String nomeNormalizado = Normalizer
                .normalize(nomeCliente, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");

        int numeroAleatorio = new SecureRandom().nextInt(10_000);

        return idAgendamento + "_" +
                nomeNormalizado + "_" +
                String.format("%04d", numeroAleatorio) +
                "." + extensao;
    }

    private String obterExtensao(MultipartFile arquivo) {
        String contentType = arquivo.getContentType();

        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }

        if ("image/jpeg".equalsIgnoreCase(contentType)) {
            return "jpeg";
        }

        if ("application/pdf".equalsIgnoreCase(contentType)) {
            return "pdf";
        }

        throw new BadRequestException(
                "Formato inválido. Envie PNG, JPEG ou PDF."
        );
    }

    private boolean reservaSinalExpirada(Agendamento agendamento) {
        String estado = agendamento.getStatusAgendamento() == null
                ? null
                : agendamento.getStatusAgendamento().getEstado();

        if (estado == null) {
            return false;
        }

        if (StatusAgendamento.CANCELADO.equalsIgnoreCase(estado.trim())
                || StatusAgendamento.ABANDONO_COMPROVANTE.equalsIgnoreCase(estado.trim())) {
            return true;
        }

        return StatusAgendamento.AGUARDANDO_SINAL.equalsIgnoreCase(estado.trim())
                && agendamento.getCriadoEm() != null
                && agendamento.getCriadoEm().isBefore(
                        LocalDateTime.now().minusMinutes(
                                StatusAgendamento.PRAZO_MINUTOS_RESERVA_SINAL));
    }
}
