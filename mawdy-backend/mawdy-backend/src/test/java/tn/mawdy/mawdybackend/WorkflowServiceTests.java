package tn.mawdy.mawdybackend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.entity.Document;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.PieceJointe;
import tn.mawdy.mawdybackend.entity.Utilisateur;
import tn.mawdy.mawdybackend.repository.*;
import tn.mawdy.mawdybackend.service.DecisionDocumentService;
import tn.mawdy.mawdybackend.service.HistoriqueDocumentService;
import tn.mawdy.mawdybackend.service.TransmissionService;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTests {
    @Mock DossierRepository dossierRepository;
    @Mock DepartementRepository departementRepository;
    @Mock DocumentRepository documentRepository;
    @Mock HistoriqueDocumentService historiqueService;
    @Mock HistoriqueTransmissionRepository transmissionRepository;
    @Mock UtilisateurRepository utilisateurRepository;
    @Mock PieceJointeRepository pieceJointeRepository;

    private Utilisateur user;
    private Dossier dossier;
    private Document document;
    private Principal principal;

    @BeforeEach
    void setup() {
        user = new Utilisateur();
        user.setUtilisateurId(7L);
        user.setEmail("agent@mawdy.test");
        user.setActif(1);
        user.setDepartementId(15L);
        user.setRoleId(3L);
        principal = () -> "agent@mawdy.test";

        dossier = new Dossier();
        dossier.setDossierId(163L);
        dossier.setNomDossier("DOS-163");
        dossier.setDepartementOrigineId(15L);
        dossier.setDepartementActuelId(15L);
        dossier.setCreePar(7L);
        dossier.setArchive("N");
        dossier.setStatut("RECU");

        document = new Document();
        document.setDocumentId(144L);
        document.setDossierId(163L);
        document.setDepartementOrigineId(15L);
        document.setDepartementActuelId(15L);
        document.setCreePar(7L);
        document.setStatutId(1L);
        document.setArchive(0);
    }

    @Test
    void receptionCanTransmitToActiveServicesGenerauxAndWritesHistories() {
        Departement destination = department(2L, "Services généraux", 1);
        when(utilisateurRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(dossierRepository.findById(163L)).thenReturn(Optional.of(dossier));
        when(dossierRepository.findByIdForUpdate(163L)).thenReturn(Optional.of(dossier));
        when(departementRepository.findById(2L)).thenReturn(Optional.of(destination));
        when(documentRepository.findByDossierId(163L)).thenReturn(List.of(document));
        when(documentRepository.findByIdForUpdate(144L)).thenReturn(Optional.of(document));
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(dossierRepository.save(any(Dossier.class))).thenAnswer(invocation -> invocation.getArgument(0));
        addReceptionSignature(7L);

        TransmissionService service = new TransmissionService(dossierRepository, departementRepository,
                documentRepository, transmissionRepository, historiqueService, utilisateurRepository,
                pieceJointeRepository);
        Dossier updated = service.transmettreDossier(163L, 2L, null, principal);

        assertThat(updated.getDepartementActuelId()).isEqualTo(2L);
        assertThat(updated.getStatut()).isEqualTo("EN_COURS");
        assertThat(document.getDepartementActuelId()).isEqualTo(2L);
        assertThat(document.getStatutId()).isEqualTo(22L);
        verify(transmissionRepository).save(any());
        verify(historiqueService).enregistrerAction(eq(144L), eq(7L), eq(1L), eq(22L), eq("TRANSMISSION"), any());
    }

    @Test
    void receptionTransmissionWithoutSignatureIsRejected() {
        setupReceptionTransmission();
        when(pieceJointeRepository.findByDocumentIdAndTypePieceAndDepartementId(144L, "SIGNATURE", 15L))
                .thenReturn(List.of());
        TransmissionService service = new TransmissionService(dossierRepository, departementRepository,
                documentRepository, transmissionRepository, historiqueService, utilisateurRepository,
                pieceJointeRepository);

        assertThatThrownBy(() -> service.transmettreDossier(163L, 2L, null, principal))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400));
        verify(documentRepository, never()).save(any());
        verify(dossierRepository, never()).save(any());
        verify(transmissionRepository, never()).save(any());
        assertThat(document.getDepartementActuelId()).isEqualTo(15L);
    }

    @Test
    void receptionTransmissionWithSignatureFromAnotherUserIsRejected() {
        setupReceptionTransmission();
        addReceptionSignature(99L);
        TransmissionService service = new TransmissionService(dossierRepository, departementRepository,
                documentRepository, transmissionRepository, historiqueService, utilisateurRepository,
                pieceJointeRepository);

        assertThatThrownBy(() -> service.transmettreDossier(163L, 2L, null, principal))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400));
        verify(documentRepository, never()).save(any());
        verify(transmissionRepository, never()).save(any());
    }

    @Test
    void nonReceptionCannotUseReceptionTransmissionPath() {
        user.setDepartementId(3L);
        TransmissionService service = new TransmissionService(dossierRepository, departementRepository,
                documentRepository, transmissionRepository, historiqueService, utilisateurRepository,
                pieceJointeRepository);
        when(utilisateurRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.transmettreDossier(163L, 2L, null, principal))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(403));
    }

    @Test
    void transmissionWithoutPrincipalDocumentIsRejected() {
        when(utilisateurRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(dossierRepository.findById(163L)).thenReturn(Optional.of(dossier));
        when(departementRepository.findById(2L)).thenReturn(Optional.of(department(2L, "SG", 1)));
        when(documentRepository.findByDossierId(163L)).thenReturn(List.of());
        TransmissionService service = new TransmissionService(dossierRepository, departementRepository,
                documentRepository, transmissionRepository, historiqueService, utilisateurRepository,
                pieceJointeRepository);

        assertThatThrownBy(() -> service.transmettreDossier(163L, 2L, null, principal))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400));
        verify(transmissionRepository, never()).save(any());
    }

    @Test
    void validationWithoutSignatureIsRejected() {
        setupServicesGenerauxDecision();
        when(pieceJointeRepository.findByDocumentIdAndTypePieceAndDepartementId(144L, "SIGNATURE", 2L))
                .thenReturn(List.of());
        DecisionDocumentService service = decisionService();

        assertThatThrownBy(() -> service.prendreDecision(144L, "VALIDER", null, 3L, 8L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400));
        verify(historiqueService, never()).enregistrerAction(any(), any(), any(), any(), any(), any());
    }

    @Test
    void rejectionRequiresJustificationAndReturnsToPreviousDepartment() {
        setupServicesGenerauxDecision();
        when(departementRepository.findById(15L)).thenReturn(Optional.of(department(15L, "Réception", 1)));
        DecisionDocumentService service = decisionService();

        assertThatThrownBy(() -> service.prendreDecision(144L, "REJETER", "  ", null, 8L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400));

        service.prendreDecision(144L, "REJETER", "Facture illisible", null, 8L);
        assertThat(document.getStatutId()).isEqualTo(25L);
        assertThat(document.getDepartementActuelId()).isEqualTo(15L);
        assertThat(dossier.getDepartementActuelId()).isEqualTo(15L);
        assertThat(dossier.getStatut()).isEqualTo("RETOUR_CORRECTION");
        verify(historiqueService).enregistrerAction(eq(144L), eq(8L), eq(22L), eq(25L), eq("REJETER"), contains("Facture illisible"));
        verify(transmissionRepository).save(any());
    }

    @Test
    void itRejectionReturnsToServicesGenerauxNotReception() {
        user.setUtilisateurId(9L);
        user.setDepartementId(5L); // IT
        user.setRoleId(3L);
        dossier.setDepartementOrigineId(15L); // Réception
        dossier.setDepartementActuelId(5L); // IT
        dossier.setStatut("EN_COURS");
        document.setDepartementActuelId(5L);
        document.setStatutId(22L);

        tn.mawdy.mawdybackend.entity.HistoriqueTransmission t1 = new tn.mawdy.mawdybackend.entity.HistoriqueTransmission();
        t1.setDossierId(163L);
        t1.setDepartementSourceId(15L);
        t1.setDepartementDestinationId(2L);
        t1.setDateTransmission(java.time.LocalDateTime.now().minusHours(2));
        t1.setCommentaire("Transmission Réception -> SG");

        tn.mawdy.mawdybackend.entity.HistoriqueTransmission t2 = new tn.mawdy.mawdybackend.entity.HistoriqueTransmission();
        t2.setDossierId(163L);
        t2.setDepartementSourceId(2L);
        t2.setDepartementDestinationId(5L);
        t2.setDateTransmission(java.time.LocalDateTime.now().minusHours(1));
        t2.setCommentaire("Transmission SG -> IT");

        when(utilisateurRepository.findById(9L)).thenReturn(Optional.of(user));
        when(documentRepository.findByIdForUpdate(144L)).thenReturn(Optional.of(document));
        when(dossierRepository.findByIdForUpdate(163L)).thenReturn(Optional.of(dossier));
        when(transmissionRepository.findByDossierIdOrderByDateTransmissionDesc(163L))
                .thenReturn(List.of(t2, t1));
        when(departementRepository.findById(2L)).thenReturn(Optional.of(department(2L, "Services généraux", 1)));
        when(documentRepository.save(any(Document.class))).thenAnswer(i -> i.getArgument(0));
        when(dossierRepository.save(any(Dossier.class))).thenAnswer(i -> i.getArgument(0));

        decisionService().prendreDecision(144L, "REJETER", "Devis manquant", null, 9L);

        assertThat(document.getStatutId()).isEqualTo(25L);
        assertThat(document.getDepartementActuelId()).isEqualTo(2L);
        assertThat(dossier.getDepartementActuelId()).isEqualTo(2L);
        assertThat(dossier.getStatut()).isEqualTo("RETOUR_CORRECTION");
    }

    @Test
    void concurrentEmployeeCannotTakeChargeOrDecideWhenAlreadyLocked() {
        setupServicesGenerauxDecision();
        when(documentRepository.save(any(Document.class))).thenAnswer(i -> i.getArgument(0));
        when(dossierRepository.save(any(Dossier.class))).thenAnswer(i -> i.getArgument(0));

        DecisionDocumentService service = decisionService();
        Document locked = service.prendreEnCharge(144L, 8L);

        assertThat(locked.getPriseEnChargePar()).isEqualTo(8L);
        assertThat(locked.getStatutId()).isEqualTo(21L);

        Utilisateur employee2 = new Utilisateur();
        employee2.setUtilisateurId(12L);
        employee2.setDepartementId(2L);
        employee2.setRoleId(3L);
        employee2.setActif(1);
        when(utilisateurRepository.findById(12L)).thenReturn(Optional.of(employee2));

        assertThatThrownBy(() -> service.prendreEnCharge(144L, 12L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409));

        assertThatThrownBy(() -> service.prendreDecision(144L, "REJETER", "Test", null, 12L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409));
    }

    @Test
    void validationWithStoredJpegSignatureWritesDecisionHistory() {
        setupServicesGenerauxDecision();
        PieceJointe signature = new PieceJointe();
        signature.setTypeMime("image/jpeg");
        signature.setAjoutePar(8L);
        signature.setDepartementId(2L);
        when(pieceJointeRepository.findByDocumentIdAndTypePieceAndDepartementId(144L, "SIGNATURE", 2L))
                .thenReturn(List.of(signature));
        when(utilisateurRepository.findById(8L)).thenReturn(Optional.of(user));
        when(departementRepository.findById(3L)).thenReturn(Optional.of(department(3L, "Operations", 1)));

        DecisionDocumentService service = decisionService();
        service.prendreDecision(144L, "VALIDER", null, 3L, 8L);

        assertThat(document.getStatutId()).isEqualTo(22L);
        assertThat(document.getDepartementActuelId()).isEqualTo(3L);
        assertThat(dossier.getDepartementActuelId()).isEqualTo(3L);
        verify(historiqueService).enregistrerAction(eq(144L), eq(8L), eq(22L), eq(22L), eq("VALIDER"), any());
        verify(transmissionRepository).save(any());
    }

    @Test
    void financeControllerValidationLeavesDocumentUnarchivedForSm() {
        setupFinanceDecision("CONTROLLER", 26L);
        addFinanceSignature();

        decisionService().prendreDecision(144L, "VALIDER", null, null, 8L);

        assertThat(document.getStatutId()).isEqualTo(23L);
        assertThat(document.getDepartementActuelId()).isEqualTo(6L);
        assertThat(document.getArchive()).isEqualTo(0);
        assertThat(dossier.getStatut()).isEqualTo("VALIDE");
        assertThat(dossier.getArchive()).isEqualTo("N");
        verify(historiqueService).enregistrerAction(eq(144L), eq(8L), eq(26L), eq(23L), eq("VALIDER"), contains("Responsable paiement pour validation finale"));
    }

    @Test
    void financeSmValidationArchivesOnlyAfterSignedDecision() {
        setupFinanceDecision("PAYMENT_OFFICER", 23L);
        addFinanceSignature();

        decisionService().prendreDecision(144L, "VALIDER", null, null, 8L);

        assertThat(document.getStatutId()).isEqualTo(23L);
        assertThat(document.getArchive()).isEqualTo(0);
        assertThat(document.getDepartementActuelId()).isEqualTo(6L);
        assertThat(dossier.getStatut()).isEqualTo("EN_ATTENTE_ARCHIVAGE");
        assertThat(dossier.getArchive()).isEqualTo("N");
        verify(historiqueService).enregistrerAction(eq(144L), eq(8L), eq(23L), eq(23L), eq("VALIDER"), contains("Responsable paiement"));
    }

    @Test
    void financeSmRejectionReturnsToControllerWithoutArchiving() {
        setupFinanceDecision("PAYMENT_OFFICER", 23L);

        decisionService().prendreDecision(144L, "REJETER", "Calcul à vérifier", null, 8L);

        assertThat(document.getStatutId()).isEqualTo(26L);
        assertThat(document.getArchive()).isEqualTo(0);
        assertThat(document.getDepartementActuelId()).isEqualTo(6L);
        assertThat(dossier.getStatut()).isEqualTo("TRANSMIS_FINANCE");
        assertThat(dossier.getArchive()).isEqualTo("N");
        verify(historiqueService).enregistrerAction(eq(144L), eq(8L), eq(23L), eq(26L), eq("REJETER"), contains("Calcul à vérifier"));
    }

    private void setupFinanceDecision(String fonction, Long statut) {
        user.setUtilisateurId(8L);
        user.setDepartementId(6L);
        user.setRoleId(4L);
        user.setFonctionFinance(fonction);
        dossier.setDepartementActuelId(6L);
        dossier.setArchive("N");
        dossier.setStatut("VALIDE");
        document.setDepartementActuelId(6L);
        document.setStatutId(statut);
        document.setArchive(0);
        when(utilisateurRepository.findById(8L)).thenReturn(Optional.of(user));
        when(documentRepository.findByIdForUpdate(144L)).thenReturn(Optional.of(document));
        when(dossierRepository.findByIdForUpdate(163L)).thenReturn(Optional.of(dossier));
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(dossierRepository.save(any(Dossier.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void setupReceptionTransmission() {
        when(utilisateurRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(dossierRepository.findById(163L)).thenReturn(Optional.of(dossier));
        when(dossierRepository.findByIdForUpdate(163L)).thenReturn(Optional.of(dossier));
        when(departementRepository.findById(2L)).thenReturn(Optional.of(department(2L, "Services généraux", 1)));
        when(documentRepository.findByDossierId(163L)).thenReturn(List.of(document));
        when(documentRepository.findByIdForUpdate(144L)).thenReturn(Optional.of(document));
    }

    private void addReceptionSignature(Long authorId) {
        PieceJointe signature = new PieceJointe();
        signature.setTypeMime("image/jpeg");
        signature.setAjoutePar(authorId);
        signature.setDepartementId(15L);
        when(pieceJointeRepository.findByDocumentIdAndTypePieceAndDepartementId(144L, "SIGNATURE", 15L))
                .thenReturn(List.of(signature));
    }

    private void addFinanceSignature() {
        PieceJointe signature = new PieceJointe();
        signature.setTypeMime("image/jpeg");
        signature.setAjoutePar(8L);
        signature.setDepartementId(6L);
        when(pieceJointeRepository.findByDocumentIdAndTypePieceAndDepartementId(144L, "SIGNATURE", 6L))
                .thenReturn(List.of(signature));
        when(utilisateurRepository.findById(8L)).thenReturn(Optional.of(user));
    }

    private void setupServicesGenerauxDecision() {
        user.setUtilisateurId(8L);
        user.setDepartementId(2L);
        user.setRoleId(2L);
        dossier.setDepartementActuelId(2L);
        dossier.setStatut("EN_COURS");
        document.setDepartementActuelId(2L);
        document.setStatutId(22L);
        when(utilisateurRepository.findById(8L)).thenReturn(Optional.of(user));
        when(documentRepository.findByIdForUpdate(144L)).thenReturn(Optional.of(document));
        when(dossierRepository.findByIdForUpdate(163L)).thenReturn(Optional.of(dossier));
    }

    private DecisionDocumentService decisionService() {
        return new DecisionDocumentService(documentRepository, dossierRepository, departementRepository,
                pieceJointeRepository, utilisateurRepository, transmissionRepository, historiqueService);
    }

    private Departement department(Long id, String name, int active) {
        Departement dept = new Departement();
        dept.setDepartementId(id);
        dept.setNom(name);
        dept.setActif(active);
        return dept;
    }
}
