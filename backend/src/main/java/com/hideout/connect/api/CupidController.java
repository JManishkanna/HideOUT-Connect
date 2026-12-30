package com.hideout.connect.api;

import com.hideout.connect.service.CupidService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cupid")
public class CupidController {
    private final CupidService cupid;

    public CupidController(CupidService cupid) {
        this.cupid = cupid;
    }

    @PostMapping("/assist")
    public CupidService.CupidResponse assist(@Valid @RequestBody AssistRequest request) {
        return cupid.assist(request.category(), request.prompt());
    }

    public record AssistRequest(
            @NotNull CupidService.Category category,
            @NotBlank @Size(max = 4000) String prompt) {}
}
