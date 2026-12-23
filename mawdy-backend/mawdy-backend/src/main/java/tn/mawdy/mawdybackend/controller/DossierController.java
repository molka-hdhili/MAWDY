package tn.mawdy.mawdybackend.controller;

import tn.mawdy.mawdybackend.dto.DossierResponse;
import tn.mawdy.mawdybackend.dto.FactureTraiteeResponse;
import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.entity.Document;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.HistoriqueDocument;
import tn.mawdy.mawdybackend.entity.HistoriqueTransmission;
import tn.mawdy.mawdybackend.entity.Utilisateur;
import tn.mawdy.mawdybackend.repository.DepartementRepository;
import tn.mawdy.mawdybackend.repository.DocumentRepository;
import tn.mawdy.mawdybackend.repository.DossierRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueDocumentRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueTransmissionRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;
import tn.mawdy.mawdybackend.service.TransmissionService;
import tn.mawdy.mawdybackend.service.HistoriqueDocumentService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dossiers")
public class DossierController {

    // Identifiants techniques des départements
    private static final Long DEPT_RECEPTION = 15L;
    private static final Long DEPT_FINANCE = 6L;
    private static final Long DEPT_SERVICES_GENERAUX = 2L;

    // Identifiants techniques des rôles (uniquement pour ADMIN)
    private static final Long ROLE_ADMIN = 1L;
    private static final Long ROLE_FINANCE = 4L;
    private static final Long STATUT_VALIDE = 23L;
    private static final Long STATUT_PAYE = 27L;
    private static final Long STATUT_ARCHIVE = 28L;

    private final DossierRepository dossierRepository;
    private final DepartementRepository departementRepository;
    private final DocumentRepository documentRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final HistoriqueTransmissionRepository historiqueTransmissionRepository;
    private final HistoriqueDocumentRepository historiqueDocumentRepository;
    private final TransmissionService transmissionService;
    private final HistoriqueDocumentService historiqueDocumentService;

    public DossierController(
            DossierRepository dossierRepository,
            DepartementRepository departementRepository,
            DocumentRepository documentRepository,
            UtilisateurRepository utilisateurRepository,
            HistoriqueTransmissionRepository historiqueTransmissionRepository,
            HistoriqueDocumentRepository historiqueDocumentRepository,
            TransmissionService transmissionService,
            HistoriqueDocumentService historiqueDocumentService) {

        this.dossierRepository = dossierRepository;
        this.departementRepository = departementRepository;
        this.documentRepository = documentRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.historiqueTransmissionRepository = historiqueTransmissionRepository;
        this.historiqueDocumentRepository = historiqueDocumentRepository;
        this.transmissionService = transmissionService;
        this.historiqueDocumentService = historiqueDocumentService;
    }

    // =====================================================
    // GET /api/dossiers — LISTE DES DOSSIERS
    // =====================================================
    @GetMapping
    public List<DossierResponse> getAllDossiers(Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        // ADMIN : consultation globale en lecture seule
        if (Objects.equals(roleId, ROLE_ADMIN)) {
            return dossierRepository.findAll()
                    .stream()
                    .map(d -> convertToResponse(d, "ADMIN"))
                    .toList();
        }

        if (departementId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Aucun département associé à cet utilisateur."
            );
        }

        // Réception : dossiers encore à Réception (créés et non transmis)
        if (Objects.equals(departementId, DEPT_RECEPTION)) {
            return dossierRepository
                    .findByDepartementActuelId(DEPT_RECEPTION)
                    .stream()
                    .map(d -> convertToResponse(d, "AFFECTE"))
                    .toList();
        }

        // Tous les autres départements (SG, Juridique, Finance, etc.)
        // Dossiers actuellement affectés à leur département
        return dossierRepository
                .findByDepartementActuelId(departementId)
                .stream()
                .map(d -> convertToResponse(d, "AFFECTE"))
                .toList();
    }

    /** Consultation en lecture seule des dossiers transmis par leur créateur Réception. */
    @GetMapping("/transmis-reception")
    public List<DossierResponse> getDossiersTransmisReception(Principal principal) {
        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        if (!Objects.equals(utilisateur.getDepartementId(), DEPT_RECEPTION)
                || Objects.equals(utilisateur.getRoleId(), ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cette consultation est réservée au département Réception.");
        }
        return dossierRepository
                .findByCreeParAndDepartementOrigineIdAndDepartementActuelIdNotOrderByDateCreationDesc(
                        utilisateur.getUtilisateurId(), DEPT_RECEPTION, DEPT_RECEPTION)
                .stream()
                .map(d -> convertToResponse(d, "TRANSMIS"))
                .toList();
    }

    /**
     * Dashboard « Dossiers transmis » : dossiers déjà transmis par le département
     * de l'utilisateur connecté et actuellement affectés à un autre département.
     */
    @GetMapping("/transmis")
    public List<DossierResponse> getDossiersTransmis(Principal principal) {
        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        if (Objects.equals(roleId, ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "L'administrateur ne dispose pas de ce tableau de bord.");
        }
        if (departementId == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Aucun département associé à cet utilisateur.");
        }

        if (Objects.equals(departementId, DEPT_RECEPTION)) {
            return dossierRepository
                    .findByCreeParAndDepartementOrigineIdAndDepartementActuelIdNotOrderByDateCreationDesc(
                            utilisateur.getUtilisateurId(), DEPT_RECEPTION, DEPT_RECEPTION)
                    .stream()
                    .map(d -> convertToResponse(d, "TRANSMIS"))
                    .toList();
        }

        List<HistoriqueTransmission> transmissionsEmises = historiqueTransmissionRepository
                .findByDepartementSourceIdOrderByDateTransmissionDesc(departementId);

        Map<Long, Dossier> dossiersMap = new LinkedHashMap<>();
        for (HistoriqueTransmission t : transmissionsEmises) {
            Long id = t.getDossierId();
            if (id != null && !dossiersMap.containsKey(id)) {
                dossierRepository.findById(id).ifPresent(d -> {
                    if (!Objects.equals(d.getDepartementActuelId(), departementId)) {
                        dossiersMap.put(id, d);
                    }
                });
            }
        }

        return dossiersMap.values().stream()
                .map(d -> convertToResponse(d, "TRANSMIS"))
                .toList();
    }

    /**
     * Dashboard « Factures traitées » : historique personnel des actions de traitement
     * effectuées par l'employé connecté.
     */
    @GetMapping("/traites")
    public List<FactureTraiteeResponse> getFacturesTraitees(Principal principal) {
        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        if (Objects.equals(utilisateur.getRoleId(), ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "L'administrateur ne dispose pas de ce tableau de bord.");
        }

        Set<String> actionsTraitement = Set.of(
                "CREATION", "TRANSMISSION", "VALIDER", "REJETER", "ARCHIVAGE"
        );

        List<HistoriqueDocument> mesActions = historiqueDocumentRepository
                .findByUtilisateurIdOrderByDateActionDesc(utilisateur.getUtilisateurId());

        List<FactureTraiteeResponse> resultat = new ArrayList<>();
        for (HistoriqueDocument action : mesActions) {
            String codeAction = action.getAction() != null
                    ? action.getAction().trim().toUpperCase()
                    : "";
            if (!actionsTraitement.contains(codeAction)) {
                continue;
            }

            Document document = documentRepository.findById(action.getDocumentId()).orElse(null);
            if (document == null || document.getDossierId() == null) {
                continue;
            }
            Dossier dossier = dossierRepository.findById(document.getDossierId()).orElse(null);
            if (dossier == null) {
                continue;
            }

            FactureTraiteeResponse item = new FactureTraiteeResponse();
            item.setHistoriqueId(action.getHistoriqueId());
            item.setDossierId(dossier.getDossierId());
            item.setNomDossier(dossier.getNomDossier());
            item.setDescription(dossier.getDescription());
            item.setDocumentId(document.getDocumentId());
            item.setNumeroFacture(document.getNumeroFacture());
            item.setFournisseur(document.getFournisseur());
            item.setMontant(document.getMontant());
            item.setDevise(document.getDevise());
            item.setDateFacture(document.getDateFacture());
            item.setDateTraitement(action.getDateAction());
            item.setAction(codeAction);
            item.setDetails(action.getDetails());
            item.setStatutResultantId(action.getNouveauStatutId());
            item.setStatutResultant(resolveStatutLabel(action.getNouveauStatutId()));

            item.setDepartementActuelId(dossier.getDepartementActuelId());
            item.setDepartementActuel(resolveDepartementNom(dossier.getDepartementActuelId()));
            item.setStatutActuelId(document.getStatutId());
            item.setStatutActuel(dossier.getStatut());

            // Retrouver la prise en charge effectuée par cet utilisateur juste avant cette action
            historiqueDocumentRepository
                    .findByDocumentIdOrderByDateActionDesc(document.getDocumentId())
                    .stream()
                    .filter(h -> Objects.equals(h.getUtilisateurId(), utilisateur.getUtilisateurId())
                            && "PRISE_EN_CHARGE".equalsIgnoreCase(h.getAction())
                            && h.getDateAction() != null
                            && action.getDateAction() != null
                            && !h.getDateAction().isAfter(action.getDateAction()))
                    .findFirst()
                    .ifPresent(h -> item.setDatePriseEnCharge(h.getDateAction()));

            // Retrouver la transmission correspondante pour identifier le département de traitement et le destinataire
            List<HistoriqueTransmission> transmissions = historiqueTransmissionRepository
                    .findByDossierIdOrderByDateTransmissionDesc(dossier.getDossierId());

            HistoriqueTransmission transmissionAssociee = transmissions.stream()
                    .filter(t -> Objects.equals(t.getUtilisateurId(), utilisateur.getUtilisateurId())
                            && t.getDateTransmission() != null
                            && action.getDateAction() != null
                            && Math.abs(java.time.Duration.between(t.getDateTransmission(), action.getDateAction()).getSeconds()) <= 5)
                    .findFirst()
                    .orElse(null);

            if (transmissionAssociee != null) {
                item.setDepartementTraitementId(transmissionAssociee.getDepartementSourceId());
                item.setDepartementTraitement(resolveDepartementNom(transmissionAssociee.getDepartementSourceId()));
                item.setDepartementDestinataireId(transmissionAssociee.getDepartementDestinationId());
                item.setDepartementDestinataire(resolveDepartementNom(transmissionAssociee.getDepartementDestinationId()));
            } else {
                Long deptTraitementId = "CREATION".equals(codeAction)
                        ? dossier.getDepartementOrigineId()
                        : utilisateur.getDepartementId();
                item.setDepartementTraitementId(deptTraitementId);
                item.setDepartementTraitement(resolveDepartementNom(deptTraitementId));
            }

            resultat.add(item);
        }

        return resultat;
    }

    // =====================================================
    // GET /api/dossiers/{id} — CONSULTER UN DOSSIER
    // =====================================================
    @GetMapping("/{id}")
    public DossierResponse getDossierById(
            @PathVariable Long id,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        Dossier dossier = dossierRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier introuvable : " + id
                ));

        // ADMIN : accès en lecture seule
        if (Objects.equals(roleId, ROLE_ADMIN)) {
            return convertToResponse(dossier, "ADMIN");
        }

        if (departementId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Aucun département associé à cet utilisateur."
            );
        }
        boolean dossierActuel = Objects.equals(
                dossier.getDepartementActuelId(),
                departementId
        );

        boolean aParticipe = aParticipeAuWorkflow(id, departementId);

        if (!dossierActuel && !aParticipe) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce dossier n'est pas accessible à votre département."
            );
        }

        String typeRelation = dossierActuel ? "AFFECTE" : "HISTORIQUE";
        return convertToResponse(dossier, typeRelation);
    }

    // =====================================================
    // POST /api/dossiers — CRÉER UN DOSSIER (RÉCEPTION)
    // =====================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DossierResponse createDossier(
            @RequestBody Dossier dossier,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        // Seul Réception peut créer un dossier
        if (!Objects.equals(utilisateur.getDepartementId(), DEPT_RECEPTION)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "votre role ne vous permet pas de créer un dossier"
            );
        }

        // ADMIN ne réalise aucune opération métier
        if (Objects.equals(utilisateur.getRoleId(), ROLE_ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "ADMIN ne peut pas créer des dossiers."
            );
        }

        dossier.setDossierId(null);
        dossier.setCreePar(utilisateur.getUtilisateurId());
        dossier.setDepartementOrigineId(DEPT_RECEPTION);
        dossier.setDepartementActuelId(DEPT_RECEPTION);
        dossier.setDateCreation(LocalDateTime.now());
        dossier.setStatut("RECU");
        dossier.setArchive("N");
        dossier.setEtapeActuelle(0);

        Dossier sauvegarde = dossierRepository.save(dossier);
        return convertToResponse(sauvegarde, "CREE");
    }

    // =====================================================
    // POST /api/dossiers/{dossierId}/transmettre
    // =====================================================

    @PostMapping("/{dossierId}/transmettre")
    public DossierResponse transmettreDossier(
            @PathVariable Long dossierId,
            @RequestParam Long departementId,
            @RequestParam(required = false) String parcours,
            Principal principal) {

        Dossier dossierTransmis = transmissionService.transmettreDossier(
                dossierId,
                departementId,
                parcours,
                principal
        );

        return convertToResponse(dossierTransmis, "TRANSMIS");
    }

    // =====================================================
    // POST /api/dossiers/{dossierId}/payer — PAIEMENT FINANCE
    // =====================================================

    @Transactional
    @PostMapping("/{dossierId}/payer")
    public DossierResponse payerDossier(
            @PathVariable Long dossierId,
            @RequestBody(required = false) String commentaire,
            Principal principal) {

        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "L'\u00e9tape de paiement a \u00e9t\u00e9 supprim\u00e9e dans le nouveau workflow. "
                        + "La validation finale et l'archivage sont effectu\u00e9s.");
    }

    @Transactional
    @PostMapping("/{dossierId}/archiver")
    public DossierResponse archiverDossier(
            @PathVariable Long dossierId,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateurConnecte(principal);
        verifierFinanceSm(utilisateur, "archiver un dossier");
        Dossier dossier = trouverDossierFinance(dossierId);
        List<tn.mawdy.mawdybackend.entity.Document> documents =
                documentRepository.findByDossierId(dossierId);
        if (documents.size() != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'archivage exige un document unique dans le dossier.");
        }
        Long documentId = documents.get(0).getDocumentId();
        tn.mawdy.mawdybackend.entity.Document document = documentRepository
                .findByIdForUpdate(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document introuvable."));
        if ("O".equalsIgnoreCase(dossier.getArchive())
                || Integer.valueOf(1).equals(document.getArchive())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce dossier est déjà archivé.");
        }
        Long ancienStatut = document.getStatutId();
        // Le statut 23 doit passer par /documents/{id}/decision : cette route
        // vérifie la signature et enregistre la décision finale du SM.
        // Le statut 27 reste accepté uniquement pour les anciens dossiers payés.
        if (STATUT_VALIDE.equals(ancienStatut)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une facture doit être validée et archivée par la décision du Responsable paiement");
        }
        if (!STATUT_PAYE.equals(ancienStatut)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette route d'archivage est réservée aux anciens dossiers payés.");
        }
        document.setStatutId(STATUT_ARCHIVE);
        document.setArchive(1);
        document.setDateSortie(LocalDateTime.now());
        documentRepository.save(document);
        dossier.setStatut("ARCHIVE");
        dossier.setArchive("O");
        Dossier sauvegarde = dossierRepository.save(dossier);
        historiqueDocumentService.enregistrerAction(
                document.getDocumentId(), utilisateur.getUtilisateurId(),
                ancienStatut, STATUT_ARCHIVE, "ARCHIVAGE",
                "Dossier archiv\u00e9 d\u00e9finitivement par le Responsable paiement ("
                        + utilisateur.getPrenom() + " " + utilisateur.getNom() + ").");
        return convertToResponse(sauvegarde, "ARCHIVE");
    }

    private void verifierFinanceSm(Utilisateur utilisateur, String action) {
        if (!Objects.equals(utilisateur.getRoleId(), ROLE_FINANCE)
                || !Objects.equals(utilisateur.getDepartementId(), DEPT_FINANCE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul un gestionnaire actif du d\u00e9partement Finance peut " + action + ".");
        }
        if (!"PAYMENT_OFFICER".equalsIgnoreCase(utilisateur.getFonctionFinance())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul le Responsable paiement est autoris\u00e9 \u00e0 " + action + ".");
        }
    }

    private Dossier trouverDossierFinance(Long dossierId) {
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Dossier introuvable."));
        if (!Objects.equals(dossier.getDepartementActuelId(), DEPT_FINANCE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Ce dossier n'est pas affect\u00e9 \u00e0 Finance.");
        }
        return dossier;
    }

    // =====================================================
    // MÉTHODES PRIVÉES
    // =====================================================

    /**
     * Vérifie si un département a participé au workflow d'un dossier.
     */
    private boolean aParticipeAuWorkflow(Long dossierId, Long departementId) {
        return historiqueTransmissionRepository
                .findByDossierIdOrderByDateTransmissionDesc(dossierId)
                .stream()
                .anyMatch(t ->
                        Objects.equals(t.getDepartementSourceId(), departementId)
                                || Objects.equals(t.getDepartementDestinationId(), departementId)
                );
    }

    /**
     * Récupère l'utilisateur connecté et vérifie qu'il est actif.
     */
    private Utilisateur getUtilisateurConnecte(Principal principal) {

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié."
            );
        }

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."
                ));

        if (!Integer.valueOf(1).equals(utilisateur.getActif())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte utilisateur inactif."
            );
        }

        return utilisateur;
    }

    /**
     * Convertit un Dossier en DossierResponse enrichi.
     */
    private DossierResponse convertToResponse(Dossier dossier, String typeRelation) {

        Departement origine = null;
        if (dossier.getDepartementOrigineId() != null) {
            origine = departementRepository
                    .findById(dossier.getDepartementOrigineId())
                    .orElse(null);
        }

        Departement actuel = null;
        if (dossier.getDepartementActuelId() != null) {
            actuel = departementRepository
                    .findById(dossier.getDepartementActuelId())
                    .orElse(null);
        }

        Utilisateur createur = null;
        if (dossier.getCreePar() != null) {
            createur = utilisateurRepository
                    .findById(dossier.getCreePar())
                    .orElse(null);
        }

        String nomCreateur = createur != null
                ? createur.getPrenom() + " " + createur.getNom()
                : "Utilisateur inconnu";

        DossierResponse response = new DossierResponse();
        response.setDossierId(dossier.getDossierId());
        response.setNomDossier(dossier.getNomDossier());
        response.setDescription(dossier.getDescription());
        response.setDepartementOrigineId(dossier.getDepartementOrigineId());
        response.setDepartementOrigine(origine != null ? origine.getNom() : "Inconnu");
        response.setDepartementActuelId(dossier.getDepartementActuelId());
        response.setDepartementActuel(actuel != null ? actuel.getNom() : "Inconnu");
        response.setCreePar(dossier.getCreePar());
        response.setNomCreateur(nomCreateur);
        response.setDateCreation(dossier.getDateCreation());
        response.setStatut(dossier.getStatut());
        response.setArchive(dossier.getArchive());
        response.setTypeRelation(typeRelation);
        response.setParcoursJson(dossier.getParcoursJson());
        response.setEtapeActuelle(dossier.getEtapeActuelle());

        List<Document> docs = documentRepository.findByDossierId(dossier.getDossierId());
        Document doc = (docs != null && !docs.isEmpty()) ? docs.get(0) : null;
        if (doc != null) {
            response.setDocumentId(doc.getDocumentId());
            response.setNumeroFacture(doc.getNumeroFacture());
            response.setFournisseur(doc.getFournisseur());
            response.setMontant(doc.getMontant());
            response.setDevise(doc.getDevise());
            response.setDateFacture(doc.getDateFacture());
            response.setDateArrivee(doc.getDateArrivee());
            response.setDateEntreeDepartement(doc.getDateEntreeDepartement());
            response.setStatutId(doc.getStatutId());
            response.setPriseEnChargePar(doc.getPriseEnChargePar());
            response.setDatePriseEnCharge(doc.getDatePriseEnCharge());
            if (doc.getPriseEnChargePar() != null) {
                utilisateurRepository.findById(doc.getPriseEnChargePar()).ifPresent(u ->
                        response.setNomPriseEnChargePar(u.getPrenom() + " " + u.getNom()));
            }

            List<HistoriqueDocument> histDocs = historiqueDocumentRepository
                    .findByDocumentIdOrderByDateActionDesc(doc.getDocumentId());
            if (histDocs != null && !histDocs.isEmpty()) {
                HistoriqueDocument derniere = histDocs.get(0);
                response.setDerniereAction(derniere.getAction());
                response.setDerniereActionDetails(derniere.getDetails());
                response.setDerniereActionDate(derniere.getDateAction());
                if (derniere.getUtilisateurId() != null) {
                    utilisateurRepository.findById(derniere.getUtilisateurId()).ifPresent(u ->
                            response.setDernierActeurNom(u.getPrenom() + " " + u.getNom()));
                }
            }
        }

        List<HistoriqueTransmission> transmissions = historiqueTransmissionRepository
                .findByDossierIdOrderByDateTransmissionDesc(dossier.getDossierId());
        if (transmissions != null && !transmissions.isEmpty()) {
            HistoriqueTransmission derniereTransmission = transmissions.stream()
                    .filter(t -> Objects.equals(t.getDepartementDestinationId(), dossier.getDepartementActuelId()))
                    .findFirst()
                    .orElse(transmissions.get(0));
            response.setDepartementEmetteurId(derniereTransmission.getDepartementSourceId());
            response.setDepartementEmetteur(resolveDepartementNom(derniereTransmission.getDepartementSourceId()));
        } else {
            response.setDepartementEmetteurId(dossier.getDepartementOrigineId());
            response.setDepartementEmetteur(response.getDepartementOrigine());
        }

        return response;
    }

    private String resolveDepartementNom(Long departementId) {
        if (departementId == null) {
            return "Inconnu";
        }
        return departementRepository.findById(departementId)
                .map(Departement::getNom)
                .orElse("Département #" + departementId);
    }

    private String resolveStatutLabel(Long statutId) {
        if (statutId == null) {
            return "Inconnu";
        }
        return switch (statutId.intValue()) {
            case 1 -> "Reçu";
            case 21 -> "Pris en charge";
            case 22 -> "En attente de validation";
            case 23 -> "Validé";
            case 24 -> "Rejeté";
            case 25 -> "Retourné pour correction";
            case 26 -> "Transmis à Finance";
            case 27 -> "Payé";
            case 28 -> "Archivé";
            default -> "Statut #" + statutId;
        };
    }
}
