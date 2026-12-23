package tn.mawdy.mawdybackend.controller;

import tn.mawdy.mawdybackend.entity.Document;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.PieceJointe;
import tn.mawdy.mawdybackend.entity.Utilisateur;
import tn.mawdy.mawdybackend.repository.DocumentRepository;
import tn.mawdy.mawdybackend.repository.DossierRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueTransmissionRepository;
import tn.mawdy.mawdybackend.repository.PieceJointeRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;
import tn.mawdy.mawdybackend.service.DecisionDocumentService;
import tn.mawdy.mawdybackend.service.HistoriqueDocumentService;
import tn.mawdy.mawdybackend.service.PieceJointeService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;

import java.security.Principal;

@RestController
@RequestMapping("/api/documents")
public class PieceJointeController {

    private static final Long ROLE_ADMIN = 1L;
    private static final Long ROLE_RESPONSABLE_SERVICE = 2L;
    private static final Long ROLE_EMPLOYE = 3L;
    private static final Long ROLE_FINANCE = 4L;

    private static final Long DEPT_SERVICES_GENERAUX = 2L;
    private static final Long DEPT_FINANCE = 6L;
    private static final Long DEPT_RECEPTION = 15L;

    private final PieceJointeService pieceJointeService;
    private final PieceJointeRepository pieceJointeRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final DocumentRepository documentRepository;
    private final DossierRepository dossierRepository;
    private final HistoriqueTransmissionRepository historiqueTransmissionRepository;
    private final DecisionDocumentService decisionDocumentService;
    private final HistoriqueDocumentService historiqueDocumentService;

    @Value("${mawdy.upload.dir:./mawdy-uploads}")
    private String uploadDirectory;

    public PieceJointeController(
            PieceJointeService pieceJointeService,
            PieceJointeRepository pieceJointeRepository,
            UtilisateurRepository utilisateurRepository,
            DocumentRepository documentRepository,
            DossierRepository dossierRepository,
            HistoriqueTransmissionRepository historiqueTransmissionRepository,
            DecisionDocumentService decisionDocumentService,
            HistoriqueDocumentService historiqueDocumentService) {

        this.pieceJointeService = pieceJointeService;
        this.pieceJointeRepository = pieceJointeRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.documentRepository = documentRepository;
        this.dossierRepository = dossierRepository;
        this.historiqueTransmissionRepository = historiqueTransmissionRepository;
        this.decisionDocumentService = decisionDocumentService;
        this.historiqueDocumentService = historiqueDocumentService;
    }

    // =====================================================
    // AJOUTER UN PDF
    // Autorisé uniquement pour Réception et Services généraux
    // =====================================================

    @PostMapping(
            value = "/{documentId}/pieces-jointes/pdf",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<PieceJointeResponse> importerPdf(
            @PathVariable Long documentId,
            @RequestParam("fichier") MultipartFile fichier,
            Principal principal) throws IOException {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Document document = getDocument(documentId);
        Dossier dossier = getDossier(document.getDossierId());

        verifierCoherence(document, dossier);
        verifierDocumentNonArchive(document, dossier);
        verifierNonAdmin(utilisateur);

        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();


        boolean serviceGeneralAutorise =
                (ROLE_RESPONSABLE_SERVICE.equals(roleId)
                        || ROLE_EMPLOYE.equals(roleId))
                        && DEPT_SERVICES_GENERAUX.equals(departementId)
                        && DEPT_SERVICES_GENERAUX.equals(
                        document.getDepartementActuelId());

// Réception peut ajouter le PDF original
// uniquement à son propre dossier, avant transmission.
        boolean receptionAutorisee =
                ROLE_EMPLOYE.equals(roleId)
                        && DEPT_RECEPTION.equals(departementId)
                        && DEPT_RECEPTION.equals(
                        document.getDepartementActuelId())
                        && DEPT_RECEPTION.equals(
                        dossier.getDepartementActuelId())
                        && DEPT_RECEPTION.equals(
                        dossier.getDepartementOrigineId())
                        && Objects.equals(
                        dossier.getCreePar(),
                        utilisateur.getUtilisateurId()
                );
        if (!serviceGeneralAutorise && !receptionAutorisee) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous n'êtes pas autorisé à ajouter ce PDF."
            );
        }


        verifierAccesDepartement(document, utilisateur);

        if (decisionDocumentService.isLockActive(document)
                && !Objects.equals(utilisateur.getUtilisateurId(), document.getPriseEnChargePar())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce document est actuellement pris en charge par un autre employé."
            );
        }

        PieceJointe piece = pieceJointeService.enregistrerFichier(
                fichier,
                documentId,
                utilisateur.getUtilisateurId(),
                departementId,
                false
        );

        historiqueDocumentService.enregistrerAction(
                documentId,
                utilisateur.getUtilisateurId(),
                document.getStatutId(),
                document.getStatutId(),
                "AJOUT_DOCUMENT",
                "Ajout du document PDF : " + piece.getNomFichier());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(PieceJointeResponse.depuis(piece));
    }

    // =====================================================
    // AJOUTER UNE SIGNATURE
    // Autorisé aux départements qui peuvent valider
    // et à Réception avant la transmission du dossier
    // Les signatures ne sont jamais exposées
    // =====================================================

    @PostMapping(
            value = "/{documentId}/pieces-jointes/signature",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> ajouterSignature(
            @PathVariable Long documentId,
            @RequestParam("fichier") MultipartFile fichier,
            Principal principal) throws IOException {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Document document = getDocument(documentId);
        Dossier dossier = getDossier(document.getDossierId());

        verifierCoherence(document, dossier);
        verifierDocumentNonArchive(document, dossier);
        verifierNonAdmin(utilisateur);

        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        boolean departementAutorise =
                departementId != null
                        && departementId.equals(
                        document.getDepartementActuelId());

        boolean roleAutorise =
                (ROLE_RESPONSABLE_SERVICE.equals(roleId)
                        || ROLE_EMPLOYE.equals(roleId))
                        && !DEPT_FINANCE.equals(departementId)
                        || ROLE_FINANCE.equals(roleId)
                        && DEPT_FINANCE.equals(departementId);

        if (!departementAutorise || !roleAutorise) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous n'êtes pas autorisé à ajouter une signature."
            );
        }

        if (decisionDocumentService.isLockActive(document)
                && !Objects.equals(utilisateur.getUtilisateurId(), document.getPriseEnChargePar())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce document est actuellement pris en charge par un autre employé."
            );
        }

        pieceJointeService.enregistrerFichier(
                fichier,
                documentId,
                utilisateur.getUtilisateurId(),
                departementId,
                true
        );

        historiqueDocumentService.enregistrerAction(
                documentId,
                utilisateur.getUtilisateurId(),
                document.getStatutId(),
                document.getStatutId(),
                "AJOUT_SIGNATURE",
                "Ajout de la signature par " + utilisateur.getPrenom() + " " + utilisateur.getNom() + ".");

        // Ne jamais retourner les informations de la signature.
        return ResponseEntity.status(HttpStatus.CREATED)
                .body("Signature enregistrée avec succès.");
    }

    // =====================================================
    // CONSULTER LES PIECES JOINTES PDF
    // Exclut toujours les signatures
    // =====================================================

    @GetMapping("/{documentId}/pieces-jointes")
    public ResponseEntity<List<PieceJointeResponse>> listerPiecesJointes(
            @PathVariable Long documentId,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Document document = getDocument(documentId);
        Dossier dossier = getDossier(document.getDossierId());

        verifierCoherence(document, dossier);
        verifierAccesConsultation(document, dossier, utilisateur);

        List<PieceJointeResponse> pieces =
                pieceJointeRepository.findByDocumentId(documentId)
                        .stream()
                        .filter(piece ->
                                !"SIGNATURE".equalsIgnoreCase(
                                        piece.getTypePiece()))
                        .filter(piece ->
                                "application/pdf".equalsIgnoreCase(
                                        piece.getTypeMime()))
                        .map(PieceJointeResponse::depuis)
                        .toList();

        return ResponseEntity.ok(pieces);
    }

    // =====================================================
    // CONSULTER / TELECHARGER LE CONTENU PDF
    // =====================================================

    @GetMapping(
            "/{documentId}/pieces-jointes/{pieceJointeId}/contenu"
    )
    public ResponseEntity<Resource> consulterContenu(
            @PathVariable Long documentId,
            @PathVariable Long pieceJointeId,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Document document = getDocument(documentId);
        Dossier dossier = getDossier(document.getDossierId());

        verifierCoherence(document, dossier);
        verifierAccesConsultation(document, dossier, utilisateur);

        PieceJointe piece = pieceJointeRepository.findById(pieceJointeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pièce jointe introuvable."
                ));

        if (!Objects.equals(piece.getDocumentId(), documentId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cette pièce jointe n'appartient pas à ce document."
            );
        }

        if ("SIGNATURE".equalsIgnoreCase(piece.getTypePiece())
                || !"application/pdf".equalsIgnoreCase(piece.getTypeMime())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce fichier n'est pas accessible."
            );
        }

        Path racine = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();

        Path chemin = Paths.get(piece.getCheminFichier())
                .toAbsolutePath()
                .normalize();

        if (!chemin.startsWith(racine)
                || !Files.isRegularFile(chemin)
                || !Files.isReadable(chemin)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Le fichier PDF est introuvable sur le serveur."
            );
        }

        Resource resource = new FileSystemResource(chemin);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + securiserNomFichier(
                                piece.getNomFichier()) + "\""
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resource);
    }

    // =====================================================
    // UTILISATEUR CONNECTE
    // =====================================================

    private Utilisateur getUtilisateurConnecte(Principal principal) {

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié."
            );
        }

        return utilisateurRepository.findByEmail(principal.getName())
                .filter(u -> Integer.valueOf(1).equals(u.getActif()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable ou inactif."
                ));
    }

    // =====================================================
    // RECUPERATION DOCUMENT
    // =====================================================

    private Document getDocument(Long documentId) {

        return documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document introuvable."
                ));
    }

    // =====================================================
    // RECUPERATION DOSSIER
    // =====================================================

    private Dossier getDossier(Long dossierId) {

        return dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier introuvable."
                ));
    }

    // =====================================================
    // COHERENCE DOCUMENT / DOSSIER
    // =====================================================

    private void verifierCoherence(
            Document document,
            Dossier dossier) {

        if (!Objects.equals(
                document.getDepartementActuelId(),
                dossier.getDepartementActuelId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le département actuel du document ne correspond pas "
                            + "à celui du dossier."
            );
        }
    }

    private void verifierDocumentNonArchive(Document document, Dossier dossier) {
        if (Integer.valueOf(1).equals(document.getArchive())
                || "O".equalsIgnoreCase(dossier.getArchive())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible d'ajouter un fichier à un dossier archivé.");
        }
    }

    // =====================================================
    // ACCES AU DEPARTEMENT ACTUEL
    // =====================================================

    private void verifierAccesDepartement(
            Document document,
            Utilisateur utilisateur) {

        verifierNonAdmin(utilisateur);

        Long departementUtilisateur = utilisateur.getDepartementId();

        if (departementUtilisateur == null
                || !departementUtilisateur.equals(
                document.getDepartementActuelId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce document n'est pas affecté à votre département."
            );
        }
    }

    /** Lecture des PDF par les mêmes départements que la consultation du dossier. */
    private void verifierAccesConsultation(
            Document document, Dossier dossier, Utilisateur utilisateur) {
        verifierNonAdmin(utilisateur);
        Long departementId = utilisateur.getDepartementId();
        if (DEPT_RECEPTION.equals(departementId)) {
            boolean dossierReception = DEPT_RECEPTION.equals(dossier.getDepartementOrigineId())
                    && Objects.equals(dossier.getCreePar(), utilisateur.getUtilisateurId());
            if (!dossierReception) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Vous ne pouvez consulter que vos dossiers de Réception.");
            return;
        }

        // Finance conserve l'accès en lecture seule si le dossier est actuellement à Finance
        // ou s'il y est déjà passé dans son historique.
        if (ROLE_FINANCE.equals(utilisateur.getRoleId())) {
            boolean financeConcernee = DEPT_FINANCE.equals(departementId)
                    && (DEPT_FINANCE.equals(document.getDepartementActuelId())
                    || historiqueTransmissionRepository
                    .findByDossierIdOrderByDateTransmissionDesc(dossier.getDossierId())
                    .stream()
                    .anyMatch(transmission -> DEPT_FINANCE.equals(transmission.getDepartementSourceId())
                            || DEPT_FINANCE.equals(transmission.getDepartementDestinationId())));
            if (!financeConcernee) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Accès réservé au département Finance.");
            }
            return;
        }

        boolean roleDepartementAutorise = ROLE_RESPONSABLE_SERVICE.equals(utilisateur.getRoleId())
                || ROLE_EMPLOYE.equals(utilisateur.getRoleId());
        boolean departementConcerne = departementId != null
                && (departementId.equals(document.getDepartementActuelId())
                || historiqueTransmissionRepository
                .findByDossierIdOrderByDateTransmissionDesc(dossier.getDossierId())
                .stream()
                .anyMatch(transmission -> departementId.equals(transmission.getDepartementSourceId())
                        || departementId.equals(transmission.getDepartementDestinationId())));

        if (!roleDepartementAutorise || DEPT_FINANCE.equals(departementId) || !departementConcerne) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Ce document ne concerne pas votre département.");
        }
    }

    // =====================================================
    // INTERDICTION ADMIN POUR LES PIECES JOINTES
    // =====================================================

    private void verifierNonAdmin(Utilisateur utilisateur) {

        if (ROLE_ADMIN.equals(utilisateur.getRoleId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "L'administrateur ne peut pas effectuer cette opération métier."
            );
        }
    }

    // =====================================================
    // SECURISER LE NOM DU FICHIER DANS L'ENTETE HTTP
    // =====================================================

    private String securiserNomFichier(String nom) {

        if (nom == null || nom.isBlank()) {
            return "document.pdf";
        }

        return nom.replaceAll("[\\r\\n\"\\\\]", "_");
    }

    // =====================================================
    // DTO : REPONSE SANS CHEMIN PHYSIQUE
    // =====================================================

    public static class PieceJointeResponse {

        private Long pieceJointeId;
        private Long documentId;
        private String nomFichier;
        private String typeMime;
        private Long tailleOctets;
        private Long ajoutePar;
        private java.time.LocalDateTime dateAjout;
        private String typePiece;
        private Long departementId;

        public static PieceJointeResponse depuis(PieceJointe piece) {

            PieceJointeResponse response = new PieceJointeResponse();

            response.setPieceJointeId(piece.getPieceJointeId());
            response.setDocumentId(piece.getDocumentId());
            response.setNomFichier(piece.getNomFichier());
            response.setTypeMime(piece.getTypeMime());
            response.setTailleOctets(piece.getTailleOctets());
            response.setAjoutePar(piece.getAjoutePar());
            response.setDateAjout(piece.getDateAjout());
            response.setTypePiece(piece.getTypePiece());
            response.setDepartementId(piece.getDepartementId());

            return response;
        }

        public Long getPieceJointeId() {
            return pieceJointeId;
        }

        public void setPieceJointeId(Long pieceJointeId) {
            this.pieceJointeId = pieceJointeId;
        }

        public Long getDocumentId() {
            return documentId;
        }

        public void setDocumentId(Long documentId) {
            this.documentId = documentId;
        }

        public String getNomFichier() {
            return nomFichier;
        }

        public void setNomFichier(String nomFichier) {
            this.nomFichier = nomFichier;
        }

        public String getTypeMime() {
            return typeMime;
        }

        public void setTypeMime(String typeMime) {
            this.typeMime = typeMime;
        }

        public Long getTailleOctets() {
            return tailleOctets;
        }

        public void setTailleOctets(Long tailleOctets) {
            this.tailleOctets = tailleOctets;
        }

        public Long getAjoutePar() {
            return ajoutePar;
        }

        public void setAjoutePar(Long ajoutePar) {
            this.ajoutePar = ajoutePar;
        }

        public java.time.LocalDateTime getDateAjout() {
            return dateAjout;
        }

        public void setDateAjout(java.time.LocalDateTime dateAjout) {
            this.dateAjout = dateAjout;
        }

        public String getTypePiece() {
            return typePiece;
        }

        public void setTypePiece(String typePiece) {
            this.typePiece = typePiece;
        }

        public Long getDepartementId() {
            return departementId;
        }

        public void setDepartementId(Long departementId) {
            this.departementId = departementId;
        }
    }
}
