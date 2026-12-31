package com.steven.smartrehab.smartrehab_api.session;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patient/sessions")
public class PatientSessionController {

    private final SessionService service;

    public PatientSessionController(SessionService service) {
        this.service = service;
    }

    @PutMapping("/{id}")
    public ResponseEntity<SessionResponse> save(@AuthenticationPrincipal Jwt jwt,
                                                @PathVariable UUID id,
                                                @Valid @RequestBody SessionRequest request) {
        SessionService.SaveResult result = service.save(UUID.fromString(jwt.getSubject()), id, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.session());
    }

    @GetMapping
    public List<SessionResponse> list(@AuthenticationPrincipal Jwt jwt,
                                      @RequestParam(required = false) String exerciseId,
                                      @RequestParam(required = false) Integer limit) {
        return service.list(UUID.fromString(jwt.getSubject()), exerciseId, limit);
    }

    /**
     * Une seance envoyee au serveur fait partie du suivi du kine : le patient ne peut pas la supprimer.
     * La route reste en place pour renvoyer une erreur claire aux anciennes versions de l'application.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", 403,
                "code", "SESSION_DELETE_FORBIDDEN",
                "message", "Une séance enregistrée dans votre suivi ne peut pas être supprimée."));
    }
}
