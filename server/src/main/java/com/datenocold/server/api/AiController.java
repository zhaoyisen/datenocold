package com.datenocold.server.api;

import com.datenocold.server.ai.AiProxyService;
import com.datenocold.server.ai.OfficialModelService;
import com.datenocold.server.credit.CreditService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final AiProxyService aiProxyService;
    private final OfficialModelService officialModelService;
    private final CreditService creditService;

    public AiController(
            AiProxyService aiProxyService,
            OfficialModelService officialModelService,
            CreditService creditService
    ) {
        this.aiProxyService = aiProxyService;
        this.officialModelService = officialModelService;
        this.creditService = creditService;
    }

    @GetMapping("/models")
    public Dtos.ModelCatalogResponse models(@RequestParam String userId) {
        return new Dtos.ModelCatalogResponse(
                officialModelService.publicModels(),
                creditService.balance(userId)
        );
    }

    @PostMapping("/generate")
    public Dtos.AiAdviceResponse generate(@Valid @RequestBody Dtos.GenerateAdviceRequest request) {
        return aiProxyService.generate(request);
    }

    @PostMapping("/validate-model")
    public Dtos.ValidateModelResponse validateModel(@Valid @RequestBody Dtos.ValidateModelRequest request) {
        return aiProxyService.validateModel(request);
    }
}
