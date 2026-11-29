package many.studio.web_backend.service;

import many.studio.web_backend.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

@Service
public class ArmazenamentoImagemService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ArmazenamentoImagemService.class);
    private static final long TAMANHO_MAXIMO_BYTES = 2L * 1024 * 1024;

    private final S3Client s3Client;


    @Value("${aws.s3.bucket.imagens:${aws.s3.bucket.comprovantes}}")
    private String bucketImagens;

    @Value("${aws.s3.region}")
    private String region;

    @Value("${aws.s3.prefix.servicos:servicos/}")
    private String prefixServicos;

    @Value("${aws.s3.prefix.usuarios:usuarios/}")
    private String prefixUsuarios;

    public ArmazenamentoImagemService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    public String salvarImagemServico(MultipartFile arquivo) {
        return salvarImagem(prefixServicos, arquivo);
    }

    public String salvarImagemUsuario(MultipartFile arquivo) {
        return salvarImagem(prefixUsuarios, arquivo);
    }

    public String salvarImagemUsuarioRemota(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            return salvarBytes(prefixUsuarios, baixarImagem(url));
        } catch (Exception e) {
            LOGGER.warn("Não foi possível importar foto remota para o bucket: {}", e.getMessage());
            return null;
        }
    }

    private byte[] baixarImagem(String url) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + " ao baixar imagem");
        }
        byte[] corpo = response.body();
        if (corpo.length > TAMANHO_MAXIMO_BYTES) {
            throw new IOException("Imagem remota excede 2 MB");
        }
        return corpo;
    }

    private String salvarImagem(String prefix, MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BadRequestException("Selecione uma imagem");
        }

        if (arquivo.getSize() > TAMANHO_MAXIMO_BYTES) {
            throw new BadRequestException("A imagem deve ter no máximo 2 MB");
        }

        try {
            return salvarBytes(prefix, arquivo.getBytes());
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler a imagem", e);
        }
    }

    private String salvarBytes(String prefix, byte[] conteudo) {
        String extensao = detectarExtensao(conteudo);

        String keyName = normalizarPrefixo(prefix) + UUID.randomUUID() + "." + extensao;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketImagens)
                .key(keyName)
                .contentType(contentTypePorExtensao(extensao))
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(conteudo));

        return montarUrl(keyName);
    }

    private String montarUrl(String keyName) {
        return "https://" + bucketImagens + ".s3." + region + ".amazonaws.com/" + keyName;
    }

    private String normalizarPrefixo(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "";
        }
        return prefix.endsWith("/") ? prefix : prefix + "/";
    }

    private String contentTypePorExtensao(String extensao) {
        return "png".equals(extensao) ? "image/png" : "image/jpeg";
    }

    private String detectarExtensao(byte[] b) {
        boolean jpeg = b.length >= 3
                && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
        boolean png = b.length >= 8
                && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47;

        if (jpeg) {
            return "jpg";
        }
        if (png) {
            return "png";
        }
        throw new BadRequestException("Formato inválido: envie uma imagem JPG ou PNG");
    }
}