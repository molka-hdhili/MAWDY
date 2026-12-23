package tn.mawdy.mawdybackend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import tn.mawdy.mawdybackend.dto.HistoriquePageResponse;
import tn.mawdy.mawdybackend.dto.HistoriqueSummaryResponse;
import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.entity.Document;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.HistoriqueDocument;
import tn.mawdy.mawdybackend.entity.HistoriqueTransmission;
import tn.mawdy.mawdybackend.entity.Role;
import tn.mawdy.mawdybackend.entity.Utilisateur;
import tn.mawdy.mawdybackend.repository.DepartementRepository;
import tn.mawdy.mawdybackend.repository.DocumentRepository;
import tn.mawdy.mawdybackend.repository.DossierRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueDocumentRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueTransmissionRepository;
import tn.mawdy.mawdybackend.repository.RoleRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;
import tn.mawdy.mawdybackend.service.HistoriqueDocumentService;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoriqueDocumentServiceTests {

    @Mock HistoriqueDocumentRepository historiqueRepository;
    @Mock DocumentRepository documentRepository;
    @Mock DossierRepository dossierRepository;
    @Mock UtilisateurRepository utilisateurRepository;
    @Mock HistoriqueTransmissionRepository transmissionRepository;
    @Mock DepartementRepository departementRepository;
    @Mock RoleRepository roleRepository;

    private HistoriqueDocumentService service;

    @BeforeEach
    void setup() {
        service = new HistoriqueDocumentService(
                historiqueRepository,
                documentRepository,
                dossierRepository,
                utilisateurRepository,
                transmissionRepository,
                departementRepository,
                roleRepository
        );
    }

    @Test
    void adminAndReceptionAreForbiddenFromGlobalHistory() {
        Utilisateur admin = user(1L, "admin@mawdy.test", 1L, 1L);
        Utilisateur reception = user(2L, "reception@mawdy.test", 3L, 15L);

        when(utilisateurRepository.findByEmail("admin@mawdy.test")).thenReturn(Optional.of(admin));
        when(utilisateurRepository.findByEmail("reception@mawdy.test")).thenReturn(Optional.of(reception));

        assertThatThrownBy(() -> service.consulterHistoriqueGlobal(() -> "admin@mawdy.test", null, null, null, null, null, null, 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(403));

        assertThatThrownBy(() -> service.consulterHistoriqueGlobal(() -> "reception@mawdy.test", null, null, null, null, null, null, 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(403));
    }

    @Test
    void globalHistoryMergesWithoutDuplicatesAndFiltersCorrectly() {
        Utilisateur finance = user(10L, "finance@mawdy.test", 4L, 6L);
        finance.setPrenom("Sami");
        finance.setNom("Ben Ali");
        finance.setFonctionFinance("CONTROLLER");

        Dossier dossier = new Dossier();
        dossier.setDossierId(100L);
        dossier.setNomDossier("DOS-2026-100");
        dossier.setDepartementOrigineId(15L);
        dossier.setDepartementActuelId(6L);

        Document doc = new Document();
        doc.setDocumentId(200L);
        doc.setDossierId(100L);
        doc.setNumeroFacture("FAC-2026-999");
        doc.setFournisseur("STEG");
        doc.setDepartementActuelId(6L);

        LocalDateTime now = LocalDateTime.now();

        HistoriqueDocument h1 = new HistoriqueDocument();
        h1.setHistoriqueId(1L);
        h1.setDocumentId(200L);
        h1.setUtilisateurId(10L);
        h1.setAncienStatutId(22L);
        h1.setNouveauStatutId(26L);
        h1.setAction("VALIDER");
        h1.setDetails("Facture validée et transmise à Finance");
        h1.setDateAction(now.minusHours(1));

        // Matching transmission at same timestamp -> should enrich h1, NOT create a duplicate row
        HistoriqueTransmission t1 = new HistoriqueTransmission();
        t1.setDossierId(100L);
        t1.setDepartementSourceId(2L);
        t1.setDepartementDestinationId(6L);
        t1.setUtilisateurId(10L);
        t1.setDateTransmission(now.minusHours(1));
        t1.setCommentaire("Transmission SG -> Finance");

        // Legacy orphan transmission -> should be preserved as a separate entry
        HistoriqueTransmission tLegacy = new HistoriqueTransmission();
        tLegacy.setDossierId(100L);
        tLegacy.setDepartementSourceId(15L);
        tLegacy.setDepartementDestinationId(2L);
        tLegacy.setUtilisateurId(10L);
        tLegacy.setDateTransmission(now.minusDays(3));
        tLegacy.setCommentaire("Ancienne transmission Oracle");

        Departement d2 = dept(2L, "Services généraux");
        Departement d6 = dept(6L, "Finance");
        Departement d15 = dept(15L, "Reception");
        Role r4 = new Role();
        r4.setRoleId(4L);
        r4.setNom("FINANCE");

        Principal principal = () -> "finance@mawdy.test";
        when(utilisateurRepository.findByEmail("finance@mawdy.test")).thenReturn(Optional.of(finance));
        when(documentRepository.findAll()).thenReturn(List.of(doc));
        when(dossierRepository.findAll()).thenReturn(List.of(dossier));
        when(utilisateurRepository.findAll()).thenReturn(List.of(finance));
        when(departementRepository.findAll()).thenReturn(List.of(d2, d6, d15));
        when(roleRepository.findAll()).thenReturn(List.of(r4));
        when(transmissionRepository.findAll()).thenReturn(List.of(t1, tLegacy));
        when(historiqueRepository.findAllByOrderByDateActionDesc()).thenReturn(List.of(h1));

        HistoriquePageResponse page = service.consulterHistoriqueGlobal(principal, null, null, null, null, null, null, 1, 20);
        assertThat(page.getTotal()).isEqualTo(2);
        assertThat(page.getItems().get(0).getAction()).isEqualTo("VALIDER");
        assertThat(page.getItems().get(0).getDepartementSource()).isEqualTo("Services généraux");
        assertThat(page.getItems().get(0).getDepartementDestination()).isEqualTo("Finance");
        assertThat(page.getItems().get(0).getNumeroFacture()).isEqualTo("FAC-2026-999");
        assertThat(page.getItems().get(1).getAction()).isEqualTo("TRANSMISSION");
        assertThat(page.getItems().get(1).getDetails()).isEqualTo("Ancienne transmission Oracle");

        HistoriquePageResponse filtered = service.consulterHistoriqueGlobal(principal, "FAC-2026-999", "VALIDER", null, null, null, null, 1, 20);
        assertThat(filtered.getTotal()).isEqualTo(1);

        HistoriqueSummaryResponse summary = service.consulterResumeHistorique(principal);
        assertThat(summary.getTotalActivities()).isEqualTo(2);
        assertThat(summary.getRecentActivities24h()).isEqualTo(1);
        assertThat(summary.getRecentActivities7d()).isEqualTo(2);
    }

    private Utilisateur user(Long id, String email, Long roleId, Long deptId) {
        Utilisateur u = new Utilisateur();
        u.setUtilisateurId(id);
        u.setEmail(email);
        u.setRoleId(roleId);
        u.setDepartementId(deptId);
        u.setActif(1);
        return u;
    }

    private Departement dept(Long id, String nom) {
        Departement d = new Departement();
        d.setDepartementId(id);
        d.setNom(nom);
        d.setActif(1);
        return d;
    }
}
