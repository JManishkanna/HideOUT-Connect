package com.hideout.connect.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.hideout.connect.config.AppProperties;
import com.hideout.connect.domain.MediaAsset;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestClient;

class CloudinaryStorageServiceTest {
    @Test
    void privateDownloadLinkIsSignedAndDoesNotExposeTheApiSecret() {
        String secret = "cloudinary-secret-for-test-only";
        CloudinaryStorageService storage = new CloudinaryStorageService(RestClient.builder(),
                new AppProperties(
                        new AppProperties.Jwt("01234567890123456789012345678901", Duration.ofMinutes(15)),
                        new AppProperties.Refresh(Duration.ofDays(30), false),
                        new AppProperties.Cors(List.of("http://localhost:5173")),
                        "http://localhost:5173",
                        new AppProperties.Cupid("", "gpt-4o-mini", "https://api.openai.com/v1", Duration.ofSeconds(20)),
                        new AppProperties.Cloudinary("hideout-test", "test-key", secret,
                                "https://api.cloudinary.com/v1_1", 8_388_608, 20_971_520)));
        MediaAsset asset = new MediaAsset(UUID.randomUUID(), UUID.randomUUID(),
                "hideout/test/voice/asset-id", "video", "webm", "audio/webm", 100, MediaAsset.Kind.VOICE_NOTE);

        String url = storage.privateDownloadUrl(asset);

        assertTrue(url.startsWith("https://api.cloudinary.com/v1_1/hideout-test/video/download?"));
        assertTrue(url.contains("type=authenticated"));
        assertTrue(url.contains("expires_at="));
        assertTrue(url.matches(".*signature=[0-9a-f]{40}.*"));
        assertFalse(url.contains(secret));
    }

    @Test
    void imageUploadsRejectContentThatDoesNotMatchItsDeclaredType() {
        CloudinaryStorageService storage = configuredStorage();
        MockMultipartFile file = new MockMultipartFile(
                "file", "not-an-image.jpg", "image/jpeg", "not an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        ApiException error = assertThrows(ApiException.class,
                () -> storage.upload(file, UUID.randomUUID(), MediaAsset.Kind.PROFILE_PHOTO));

        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, error.getStatus());
    }

    @Test
    void missingCloudinaryCredentialsReturnExplicitSetupError() {
        CloudinaryStorageService storage = new CloudinaryStorageService(RestClient.builder(),
                new AppProperties(
                        new AppProperties.Jwt("01234567890123456789012345678901", Duration.ofMinutes(15)),
                        new AppProperties.Refresh(Duration.ofDays(30), false),
                        new AppProperties.Cors(List.of("http://localhost:5173")),
                        "http://localhost:5173",
                        new AppProperties.Cupid("", "gpt-4o-mini", "https://api.openai.com/v1", Duration.ofSeconds(20)),
                        new AppProperties.Cloudinary("", "", "", "https://api.cloudinary.com/v1_1",
                                8_388_608, 20_971_520)));

        ApiException error = assertThrows(ApiException.class,
                () -> storage.upload(new MockMultipartFile("file", "x.png", "image/png", new byte[] {1}),
                        UUID.randomUUID(), MediaAsset.Kind.CHAT_WALLPAPER));

        assertEquals(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, error.getStatus());
    }

    private CloudinaryStorageService configuredStorage() {
        return new CloudinaryStorageService(RestClient.builder(),
                new AppProperties(
                        new AppProperties.Jwt("01234567890123456789012345678901", Duration.ofMinutes(15)),
                        new AppProperties.Refresh(Duration.ofDays(30), false),
                        new AppProperties.Cors(List.of("http://localhost:5173")),
                        "http://localhost:5173",
                        new AppProperties.Cupid("", "gpt-4o-mini", "https://api.openai.com/v1", Duration.ofSeconds(20)),
                        new AppProperties.Cloudinary("hideout-test", "test-key", "test-secret",
                                "https://api.cloudinary.com/v1_1", 8_388_608, 20_971_520)));
    }
}
