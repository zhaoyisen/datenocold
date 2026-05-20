package com.datenocold.server.api;

import com.datenocold.server.ai.OfficialModelService;
import com.datenocold.server.audit.AuditService;
import com.datenocold.server.config.ServerProperties;
import com.datenocold.server.credit.CreditService;
import com.datenocold.server.error.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AuditService auditService;
    private final CreditService creditService;
    private final OfficialModelService officialModelService;
    private final ServerProperties properties;

    public AdminController(
            AuditService auditService,
            CreditService creditService,
            OfficialModelService officialModelService,
            ServerProperties properties
    ) {
        this.auditService = auditService;
        this.creditService = creditService;
        this.officialModelService = officialModelService;
        this.properties = properties;
    }

    @GetMapping("/audit-events")
    public Dtos.AdminAuditResponse auditEvents(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @RequestParam(defaultValue = "100") int limit
    ) {
        requireAdmin(token);
        return new Dtos.AdminAuditResponse(auditService.list(limit));
    }

    @PostMapping("/credits/grant")
    public Dtos.CreditBalanceDto grantCredits(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @Valid @RequestBody Dtos.GrantCreditRequest request
    ) {
        requireAdmin(token);
        return creditService.grant(request.userId(), request.amount());
    }

    @GetMapping("/models")
    public List<Dtos.AdminModelConfigDto> models(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requireAdmin(token);
        return officialModelService.adminModels();
    }

    @PostMapping("/models")
    public Dtos.AdminModelConfigDto saveModel(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @Valid @RequestBody Dtos.SaveModelConfigRequest request
    ) {
        requireAdmin(token);
        return officialModelService.save(request);
    }

    @DeleteMapping("/models/{id}")
    public void deleteModel(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @PathVariable String id
    ) {
        requireAdmin(token);
        officialModelService.delete(id);
    }

    private void requireAdmin(String token) {
        String expected = properties.getAdmin().getToken();
        if (expected == null || expected.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ADMIN_TOKEN_MISSING", "Admin token is not configured.");
        }
        if (token == null || !expected.equals(token)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ADMIN_UNAUTHORIZED", "Admin token is invalid.");
        }
    }
}
