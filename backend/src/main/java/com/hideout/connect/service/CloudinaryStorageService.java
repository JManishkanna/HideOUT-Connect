package com.hideout.connect.service;

import com.hideout.connect.config.AppProperties;
import com.hideout.connect.domain.MediaAsset;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CloudinaryStorageService {
    private static final long DOWNLOAD_URL_TTL_SECONDS = 3600;
    private final AppProperties.Cloudinary properties;
    private final RestClient restClient;

    public CloudinaryStorageService(RestClient.Builder builder, AppProperties appProperties) {
        this.properties = appProperties.cloudinary();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(60));
        this.restClient = builder
                .baseUrl(properties.baseUrl().replaceAll("/+$", ""))
                .requestFactory(requestFactory)
                .build();
    }

    public StoredObject upload(MultipartFile file, UUID coupleId, MediaAsset.Kind kind) {
        ensureConfigured();
        byte[] bytes = readAndValidate(file, kind);
        String contentType = normalizedContentType(file.getContentType());
        String resourceType = kind == MediaAsset.Kind.VOICE_NOTE ? "video" : "image";
        String format = formatFor(contentType);
        String publicId = "hideout/" + coupleId + "/" + kind.name().toLowerCase(java.util.Locale.ROOT)
                + "/" + UUID.randomUUID();
        long timestamp = Instant.now().getEpochSecond();
        Map<String, String> signable = Map.of(
                "public_id", publicId,
                "timestamp", Long.toString(timestamp),
                "type", "authenticated");
        String signature = signature(signable, properties.apiSecret());

        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return "upload." + format;
            }
        };
        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.parseMediaType(contentType));
        LinkedMultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new HttpEntity<>(resource, fileHeaders));
        form.add("api_key", properties.apiKey());
        form.add("timestamp", Long.toString(timestamp));
        form.add("public_id", publicId);
        form.add("type", "authenticated");
        form.add("signature", signature);

        try {
            var response = restClient.post()
                    .uri("/{cloudName}/{resourceType}/upload", properties.cloudName(), resourceType)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(com.fasterxml.jackson.databind.JsonNode.class);
            if (response == null || !publicId.equals(response.path("public_id").asText())
                    || !resourceType.equals(response.path("resource_type").asText())) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Media storage returned an invalid response.");
            }
            String returnedFormat = response.path("format").asText(format);
            long returnedSize = response.path("bytes").asLong(bytes.length);
            if (returnedSize < 1 || returnedSize > maxBytes(kind)) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Media storage returned an invalid asset.");
            }
            return new StoredObject(publicId, resourceType, returnedFormat, contentType, returnedSize);
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not store this media. Please try again.");
        }
    }

    public String privateDownloadUrl(MediaAsset asset) {
        ensureConfigured();
        long timestamp = Instant.now().getEpochSecond();
        long expiresAt = timestamp + DOWNLOAD_URL_TTL_SECONDS;
        Map<String, String> signable = new TreeMap<>();
        signable.put("expires_at", Long.toString(expiresAt));
        signable.put("format", asset.getFormat());
        signable.put("public_id", asset.getPublicId());
        signable.put("timestamp", Long.toString(timestamp));
        signable.put("type", "authenticated");
        String signature = signature(signable, properties.apiSecret());

        return UriComponentsBuilder.fromUriString(properties.baseUrl().replaceAll("/+$", ""))
                .pathSegment(properties.cloudName(), asset.getResourceType(), "download")
                .queryParam("timestamp", timestamp)
                .queryParam("public_id", asset.getPublicId())
                .queryParam("format", asset.getFormat())
                .queryParam("type", "authenticated")
                .queryParam("expires_at", expiresAt)
                .queryParam("signature", signature)
                .queryParam("api_key", properties.apiKey())
                .build()
                .encode()
                .toUriString();
    }

    static String signature(Map<String, String> params, String secret) {
        String canonical = new TreeMap<>(params).entrySet().stream()
                .map(entry -> (entry.getKey() + "=" + entry.getValue()).replace("&", "%26"))
                .collect(java.util.stream.Collectors.joining("&"));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest((canonical + secret).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-1 is unavailable", exception);
        }
    }

    private byte[] readAndValidate(MultipartFile file, MediaAsset.Kind kind) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a non-empty media file.");
        }
        if (file.getSize() > maxBytes(kind)) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "This media file is larger than the allowed limit.");
        }
        try {
            byte[] bytes = file.getBytes();
            String contentType = normalizedContentType(file.getContentType());
            if (kind == MediaAsset.Kind.VOICE_NOTE) {
                if (!validAudioHeader(bytes, contentType)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a supported voice note audio file.");
                }
            } else {
                validateImage(bytes, contentType);
            }
            return bytes;
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded media could not be read.");
        }
    }

    private void validateImage(byte[] bytes, String contentType) throws IOException {
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use a JPEG or PNG image.");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded image is invalid.");
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded image is invalid.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String actual = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                boolean typeMatches = "image/png".equals(contentType) ? actual.equals("png")
                        : actual.equals("jpeg") || actual.equals("jpg");
                if (!typeMatches || width < 1 || height < 1 || width > 8000 || height > 8000
                        || (long) width * height > 40_000_000L) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Use a valid JPEG or PNG image under 40 megapixels.");
                }
            } finally {
                reader.dispose();
            }
        }
    }

    private boolean validAudioHeader(byte[] bytes, String contentType) {
        if ("audio/webm".equals(contentType)) {
            return bytes.length >= 4 && (bytes[0] & 0xff) == 0x1a && (bytes[1] & 0xff) == 0x45
                    && (bytes[2] & 0xff) == 0xdf && (bytes[3] & 0xff) == 0xa3;
        }
        if ("audio/ogg".equals(contentType)) {
            return bytes.length >= 4 && bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S';
        }
        if ("audio/mp4".equals(contentType)) {
            return bytes.length >= 8 && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p';
        }
        if ("audio/mpeg".equals(contentType)) {
            return bytes.length >= 3 && ((bytes[0] == 'I' && bytes[1] == 'D' && bytes[2] == '3')
                    || ((bytes[0] & 0xff) == 0xff && (bytes[1] & 0xe0) == 0xe0));
        }
        return false;
    }

    private String normalizedContentType(String contentType) {
        if (contentType == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The media type is required.");
        }
        return contentType.split(";", 2)[0].trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String formatFor(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "audio/webm" -> "webm";
            case "audio/ogg" -> "ogg";
            case "audio/mp4" -> "m4a";
            case "audio/mpeg" -> "mp3";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "This media type is not supported.");
        };
    }

    private long maxBytes(MediaAsset.Kind kind) {
        return kind == MediaAsset.Kind.VOICE_NOTE ? properties.voiceMaxBytes() : properties.imageMaxBytes();
    }

    private void ensureConfigured() {
        if (properties.cloudName() == null || properties.cloudName().isBlank()
                || properties.apiKey() == null || properties.apiKey().isBlank()
                || properties.apiSecret() == null || properties.apiSecret().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Private media storage is not configured. Set the Cloudinary backend credentials.");
        }
    }

    public record StoredObject(String publicId, String resourceType, String format,
            String contentType, long byteSize) {}
}
