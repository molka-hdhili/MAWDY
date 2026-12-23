package tn.mawdy.mawdybackend.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tn.mawdy.mawdybackend.dto.HistoriquePageResponse;
import tn.mawdy.mawdybackend.dto.HistoriqueSummaryResponse;
import tn.mawdy.mawdybackend.entity.HistoriqueDocument;
import tn.mawdy.mawdybackend.service.HistoriqueDocumentService;

@RestController
@RequestMapping("/api/historique")
public class HistoriqueDocumentController {

    private final HistoriqueDocumentService historiqueService;

    public HistoriqueDocumentController(
            HistoriqueDocumentService historiqueService) {
        this.historiqueService = historiqueService;
    }

    @GetMapping
    public ResponseEntity<HistoriquePageResponse> consulterHistoriqueGlobal(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Long utilisateurId,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            Principal principal) {

        HistoriquePageResponse response = historiqueService.consulterHistoriqueGlobal(
                principal,
                search,
                action,
                utilisateurId,
                serviceId,
                dateFrom,
                dateTo,
                page,
                size
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/summary")
    public ResponseEntity<HistoriqueSummaryResponse> consulterResumeHistorique(
            Principal principal) {

        return ResponseEntity.ok(historiqueService.consulterResumeHistorique(principal));
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<List<HistoriqueDocument>> consulterHistorique(
            @PathVariable Long documentId,
            Principal principal) {

        List<HistoriqueDocument> historique =
                historiqueService.consulterHistorique(
                        documentId,
                        principal
                );

        return ResponseEntity.ok(historique);
    }
}
