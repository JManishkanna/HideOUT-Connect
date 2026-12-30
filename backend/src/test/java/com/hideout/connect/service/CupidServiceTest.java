package com.hideout.connect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hideout.connect.config.AppProperties;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class CupidServiceTest {
    private final CupidService service = new CupidService(
            RestClient.builder(),
            new AppProperties(
                    new AppProperties.Jwt("01234567890123456789012345678901", Duration.ofMinutes(15)),
                    new AppProperties.Refresh(Duration.ofDays(30), false),
                    new AppProperties.Cors(List.of("http://localhost:5173")),
                    "http://localhost:5173",
                    new AppProperties.Cupid("", "gpt-4o-mini", "https://api.openai.com/v1", Duration.ofSeconds(20)),
                    new AppProperties.Cloudinary("", "", "", "https://api.cloudinary.com/v1_1",
                            8_388_608, 20_971_520)),
            new ObjectMapper());

    @Test
    void parsesThemeOnlyWithValidatedHexColors() {
        CupidService.CupidResponse response = service.parseContent(CupidService.Category.THEME, """
                {"reply":"A soft evening palette.","theme":{"name":"Evening","description":"Warm and quiet","colors":{"background":"#111315","surface":"#202326","accent":"#783D4B","text":"#F0E9DF","muted":"#A19A91"}}}
                """);

        assertEquals("Evening", response.theme().name());
        assertEquals("#783D4B", response.theme().colors().accent());
    }

    @Test
    void rejectsMalformedThemeColors() {
        String content = """
                {"reply":"Palette","theme":{"name":"Broken","description":"","colors":{"background":"red","surface":"#202326","accent":"#783D4B","text":"#F0E9DF","muted":"#A19A91"}}}
                """;

        assertThrows(ApiException.class, () -> service.parseContent(CupidService.Category.THEME, content));
    }

    @Test
    void nonThemeRepliesDoNotReturnThemeData() {
        CupidService.CupidResponse response = service.parseContent(
                CupidService.Category.GAME, "{\"reply\":\"Try saving your move.\",\"theme\":null}");

        assertEquals("Try saving your move.", response.reply());
        assertNull(response.theme());
    }
}
