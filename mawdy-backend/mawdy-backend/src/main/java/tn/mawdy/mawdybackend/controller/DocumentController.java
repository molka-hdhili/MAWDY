
package tn.mawdy.mawdybackend.controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.mawdy.mawdybackend.dto.DecisionDocumentRequest;
import tn.mawdy.mawdybackend.entity.Document;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.HistoriqueTransmission;
import tn.mawdy.mawdybackend.entity.Utilisateur;

import tn.mawdy.mawdybackend.repository.DocumentRepository;
import tn.mawdy.mawdybackend.repository.DossierRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueTransmissionRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;

import tn.mawdy.mawdybackend.service.DecisionDocumentService;
import tn.mawdy.mawdybackend.service.HistoriqueDocumentService;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private static final Long DEPT_RECEPTION = 15L;
    private static final Long DEPT_FINANCE = 6L;

    private static final Long ROLE_ADMIN = 1L;
    private static final Long ROLE_RESPONSABLE_SERVICE = 2L;
    private static final Long ROLE_EMPLOYE = 3L;
    private static final Long ROLE_FINANCE = 4L;

    private static final Long STATUT_RECU = 1L;

    private final DocumentRepository documentRepository;
    private final DossierRepository dossierRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final HistoriqueTransmissionRepository historiqueTransmissionRepository;
    private final HistoriqueDocumentService historiqueService;
    private final DecisionDocumentService decisionDocumentService;

    public DocumentController(
            DocumentRepository documentRepository,
            DossierRepository dossierRepository,
            UtilisateurRepository utilisateurRepository,
            DecisionDocumentService decisionDocumentService,
            HistoriqueDocumentService historiqueService,
            HistoriqueTransmissionRepository historiqueTransmissionRepository) {

        this.documentRepository = documentRepository;
        this.dossierRepository = dossierRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.decisionDocumentService = decisionDocumentService;
        this.historiqueService = historiqueService;
        this.historiqueTransmissionRepository = historiqueTransmissionRepository;
    }

    // =========================================================
    // UTILISATEUR AUTHENTIFIE
    // =========================================================

    private Utilisateur getUtilisateurConnecte(Principal principal) {

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentification obligatoire.");
        }

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."));

        if (!Integer.valueOf(1).equals(utilisateur.getActif())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Utilisateur désactivé.");
        }

        return utilisateur;
    }

    // =========================================================
    // HISTORIQUE DES TRANSMISSIONS
    // =========================================================

    private boolean departementDansHistorique(
            Long dossierId,
            Long departementId) {

        return historiqueTransmissionRepository.findAll()
                .stream()
                .anyMatch(transmission ->
                        Objects.equals(
                                transmission.getDossierId(),
                                dossierId)
                                &&
                                (
                                        Objects.equals(
                                                transmission.getDepartementSourceId(),
                                                departementId)
                                                ||
                                                Objects.equals(
                                                        transmission.getDepartementDestinationId(),
                                                        departementId)
                                )
                );
    }

    // =========================================================
    // VERIFICATION DES DROITS DE CONSULTATION
    // =========================================================

    private void verifierAccesDossier(
            Utilisateur utilisateur,
            Dossier dossier) {

        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        if (roleId == null || departementId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Profil utilisateur incomplet.");
        }

        // ADMIN : aucun accès aux documents métier.
        if (Objects.equals(roleId, ROLE_ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "L'administrateur ne peut pas consulter les documents métier.");
        }

        // FINANCE : accès lorsque le dossier est actuellement affecté à Finance
        // ou lorsque Finance a participé à son workflow (consultation historique).
        if (Objects.equals(roleId, ROLE_FINANCE)) {

            boolean financeConcernee = Objects.equals(departementId, DEPT_FINANCE)
                    && (Objects.equals(dossier.getDepartementActuelId(), DEPT_FINANCE)
                    || departementDansHistorique(dossier.getDossierId(), DEPT_FINANCE));

            if (!financeConcernee) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Accès réservé au département Finance.");
            }

            return;
        }

        // RECEPTION : consultation de ses propres dossiers,
        // même après leur transmission.
        if (Objects.equals(departementId, DEPT_RECEPTION)) {

            if (!Objects.equals(
                    dossier.getCreePar(),
                    utilisateur.getUtilisateurId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Vous ne pouvez consulter que vos propres dossiers.");
            }

            boolean receptionConcernee =
                    Objects.equals(
                            dossier.getDepartementActuelId(),
                            DEPT_RECEPTION)
                            ||
                            departementDansHistorique(
                                    dossier.getDossierId(),
                                    DEPT_RECEPTION);

            if (!receptionConcernee) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Ce dossier ne fait pas partie de votre historique.");
            }

            return;
        }

        // RESPONSABLE_SERVICE et EMPLOYE.
        if (Objects.equals(roleId, ROLE_RESPONSABLE_SERVICE)
                || Objects.equals(roleId, ROLE_EMPLOYE)) {

            // Finance doit utiliser le rôle FINANCE.
            if (Objects.equals(departementId, DEPT_FINANCE)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Accès Finance non autorisé avec ce rôle.");
            }

            boolean departementConcerne =
                    Objects.equals(
                            dossier.getDepartementActuelId(),
                            departementId)
                            ||
                            departementDansHistorique(
                                    dossier.getDossierId(),
                                    departementId);

            if (!departementConcerne) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Ce dossier ne concerne pas votre département.");
            }

            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Accès non autorisé.");
    }

    // =========================================================
    // RECUPERATION DOSSIER
    // =========================================================

    private Dossier getDossier(Long dossierId) {

        return dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier introuvable : " + dossierId));
    }

    // =========================================================
    // RECUPERATION DOCUMENT
    // =========================================================

    private Document getDocument(Long documentId) {

        return documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document introuvable : " + documentId));
    }

    // =========================================================
    // COHERENCE DOCUMENT / DOSSIER
    // =========================================================

    private void verifierCoherenceDocument(
            Document document,
            Dossier dossier) {

        if (!Objects.equals(
                document.getDepartementActuelId(),
                dossier.getDepartementActuelId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le département actuel du document ne correspond pas à celui du dossier.");
        }
    }

    private void verifierDocumentAccessible(
            Utilisateur utilisateur,
            Document document) {

        Dossier dossier = getDossier(document.getDossierId());

        // Consultation autorisée selon l'affectation actuelle
        // ou l'historique du département.
        verifierAccesDossier(utilisateur, dossier);
    }

    // =========================================================
    // GET : TOUS LES DOCUMENTS AUTORISES
    // =========================================================

    @GetMapping
    public List<Document> getAllDocuments(Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        if (Objects.equals(roleId, ROLE_ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "L'administrateur ne dispose pas d'un accès aux documents métier.");
        }

        if (Objects.equals(roleId, ROLE_FINANCE)) {

            if (!Objects.equals(departementId, DEPT_FINANCE)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Accès Finance non autorisé.");
            }

        } else if (!Objects.equals(departementId, DEPT_RECEPTION)
                && !Objects.equals(roleId, ROLE_RESPONSABLE_SERVICE)
                && !Objects.equals(roleId, ROLE_EMPLOYE)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Accès non autorisé.");
        }

        return documentRepository.findAll()
                .stream()
                .filter(document -> {

                    Dossier dossier = dossierRepository
                            .findById(document.getDossierId())
                            .orElse(null);

                    if (dossier == null) {
                        return false;
                    }

                    try {
                        verifierAccesDossier(utilisateur, dossier);
                        return true;
                    } catch (ResponseStatusException exception) {
                        return false;
                    }
                })
                .toList();
    }

    // =========================================================
    // GET : DOCUMENTS D'UN DOSSIER
    // =========================================================

    @GetMapping("/dossier/{dossierId}")
    public List<Document> getDocumentsByDossier(
            @PathVariable Long dossierId,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Dossier dossier = getDossier(dossierId);

        verifierAccesDossier(utilisateur, dossier);

        // Le document principal reste consultable après transmission.
        // Les signatures ne sont pas stockées dans cette table.
        return documentRepository.findByDossierId(dossierId);
    }

    // =========================================================
    // GET : DOCUMENT PAR ID
    // =========================================================

    @GetMapping("/{id}")
    public Document getDocumentById(
            @PathVariable Long id,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        Document document = getDocument(id);

        verifierDocumentAccessible(utilisateur, document);

        return document;
    }

    // =========================================================
    // POST : CREATION D'UN DOCUMENT
    // RECEPTION UNIQUEMENT
    // =========================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Document createDocument(
            @RequestBody Document document,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        if (!Objects.equals(
                utilisateur.getDepartementId(),
                DEPT_RECEPTION)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul le département Reception peut créer un document initial.");
        }

        if (document == null || document.getDossierId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le dossier est obligatoire.");
        }

        Dossier dossier = getDossier(document.getDossierId());

        verifierAccesDossier(utilisateur, dossier);

        if ("O".equalsIgnoreCase(dossier.getArchive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de créer un document dans un dossier archivé.");
        }

        if (!documentRepository.findByDossierId(
                dossier.getDossierId()).isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un document existe déjà pour ce dossier.");
        }

        document.setDocumentId(null);
        document.setCreePar(utilisateur.getUtilisateurId());

        document.setDepartementOrigineId(
                dossier.getDepartementOrigineId());

        document.setDepartementActuelId(
                dossier.getDepartementActuelId());

        LocalDateTime maintenant = LocalDateTime.now();
        document.setDateEntreeDepartement(maintenant);
        document.setDateArrivee(maintenant);

        document.setStatutId(STATUT_RECU);
        document.setArchive(0);

        document.setDateSortie(null);
        document.setDatePaiement(null);
        document.setReferenceVirement(null);
        document.setValide(null);

        Document savedDocument = documentRepository.save(document);

        historiqueService.enregistrerAction(
                savedDocument.getDocumentId(),
                utilisateur.getUtilisateurId(),
                null,
                savedDocument.getStatutId(),
                "CREATION",
                "Création du document : "
                        + savedDocument.getReferenceDocument());

        return savedDocument;
    }

    // =========================================================
    // PUT : MODIFICATION DES INFORMATIONS GENERALES
    // RECEPTION AVANT TRANSMISSION UNIQUEMENT
    // =========================================================

    @PutMapping("/{id}")
    @Transactional
    public Document updateDocument(
            @PathVariable Long id,
            @RequestBody Document updatedDocument,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        if (!Objects.equals(
                utilisateur.getDepartementId(),
                DEPT_RECEPTION)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La modification initiale est réservée à Reception.");
        }

        if (updatedDocument == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le corps de la requête est obligatoire.");
        }

        Document existingDocument = getDocument(id);

        Dossier dossier = getDossier(existingDocument.getDossierId());

        verifierAccesDossier(utilisateur, dossier);

        // La cohérence reste obligatoire pour les modifications.
        verifierCoherenceDocument(existingDocument, dossier);

        if (!Objects.equals(
                existingDocument.getCreePar(),
                utilisateur.getUtilisateurId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez modifier que vos propres documents.");
        }

        if ("O".equalsIgnoreCase(dossier.getArchive())
                || !Objects.equals(
                dossier.getDepartementActuelId(),
                DEPT_RECEPTION)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce document ne peut plus être modifié par Reception.");
        }

        if (updatedDocument.getStatutId() != null
                && !Objects.equals(
                updatedDocument.getStatutId(),
                existingDocument.getStatutId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le statut doit être modifié via /decision.");
        }

        if (updatedDocument.getReferenceDocument() != null) {
            existingDocument.setReferenceDocument(
                    updatedDocument.getReferenceDocument());
        }

        if (updatedDocument.getTypeDocument() != null) {
            existingDocument.setTypeDocument(
                    updatedDocument.getTypeDocument());
        }

        if (updatedDocument.getObjet() != null) {
            existingDocument.setObjet(updatedDocument.getObjet());
        }

        if (updatedDocument.getFournisseur() != null) {
            existingDocument.setFournisseur(
                    updatedDocument.getFournisseur());
        }

        if (updatedDocument.getNumeroFacture() != null) {
            existingDocument.setNumeroFacture(
                    updatedDocument.getNumeroFacture());
        }

        if (updatedDocument.getMontant() != null) {
            existingDocument.setMontant(updatedDocument.getMontant());
        }

        if (updatedDocument.getDevise() != null) {
            existingDocument.setDevise(updatedDocument.getDevise());
        }

        if (updatedDocument.getDateFacture() != null) {
            existingDocument.setDateFacture(
                    updatedDocument.getDateFacture());
        }

        if (updatedDocument.getDateEcheance() != null) {
            existingDocument.setDateEcheance(
                    updatedDocument.getDateEcheance());
        }

        Document savedDocument =
                documentRepository.save(existingDocument);

        historiqueService.enregistrerAction(
                savedDocument.getDocumentId(),
                utilisateur.getUtilisateurId(),
                savedDocument.getStatutId(),
                savedDocument.getStatutId(),
                "MODIFICATION",
                "Modification des informations générales du document.");

        return savedDocument;
    }

    // =========================================================
    // POST : DECISION SUR UN DOCUMENT
    // =========================================================

    @PostMapping("/{id}/decision")
    @Transactional
    public Document prendreDecision(
            @PathVariable Long id,
            @RequestBody DecisionDocumentRequest request,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le corps de la requête est obligatoire.");
        }

        return decisionDocumentService.prendreDecision(
                id,
                request.getAction(),
                request.getJustification(),
                request.getDestinationDepartementId(),
                utilisateur.getUtilisateurId());
    }

    // =========================================================
    // POST : PRENDRE EN CHARGE / LIBERER UN DOCUMENT
    // =========================================================

    @PostMapping("/{id}/prendre-en-charge")
    @Transactional
    public Document prendreEnCharge(
            @PathVariable Long id,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        return decisionDocumentService.prendreEnCharge(id, utilisateur.getUtilisateurId());
    }

    @PostMapping("/{id}/liberer")
    @Transactional
    public Document libererPriseEnCharge(
            @PathVariable Long id,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        return decisionDocumentService.libererPriseEnCharge(id, utilisateur.getUtilisateurId());
    }
}
