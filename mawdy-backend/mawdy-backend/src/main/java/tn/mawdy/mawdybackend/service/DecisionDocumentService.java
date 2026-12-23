package tn.mawdy.mawdybackend.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.entity.Document;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.HistoriqueTransmission;
import tn.mawdy.mawdybackend.entity.Utilisateur;

import tn.mawdy.mawdybackend.repository.DepartementRepository;
import tn.mawdy.mawdybackend.repository.DocumentRepository;
import tn.mawdy.mawdybackend.repository.DossierRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueTransmissionRepository;
import tn.mawdy.mawdybackend.repository.PieceJointeRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;

@Service
public class DecisionDocumentService {

    // STATUTS
    private static final Long STATUT_EN_COURS = 21L;
    private static final Long STATUT_EN_ATTENTE = 22L;
    private static final Long STATUT_VALIDE = 23L;
    private static final Long STATUT_REJETE = 24L;
    private static final Long STATUT_RETOUR_CORRECTION = 25L;
    private static final Long STATUT_TRANSMIS_FINANCE = 26L;
    private static final Long STATUT_ARCHIVE = 28L;

    // Statut (chaîne) du dossier après la validation finale du Responsable paiement.
    // Le statut du document reste 23 jusqu'à l'archivage explicite (28).
    private static final String DOSSIER_STATUT_EN_ATTENTE_ARCHIVAGE = "EN_ATTENTE_ARCHIVAGE";

    private static final long LOCK_TIMEOUT_MINUTES = 30L;

    // DEPARTEMENTS
    private static final Long DEPT_SERVICE_GENERAL = 2L;
    private static final Long DEPT_FINANCE = 6L;
    private static final Long DEPT_RECEPTION = 15L;

    // DESTINATIONS AUTORISEES DEPUIS SERVICES GENERAUX
    private static final List<Long> DESTINATIONS_SERVICE_GENERAL =
            List.of(2L, 3L, 5L, 6L, 7L, 8L);

    // ROLES
    private static final Long ROLE_ADMIN = 1L;
    private static final Long ROLE_RESPONSABLE_SERVICE = 2L;
    private static final Long ROLE_EMPLOYE = 3L;
    private static final Long ROLE_FINANCE = 4L;

    private final DocumentRepository documentRepository;
    private final DossierRepository dossierRepository;
    private final DepartementRepository departementRepository;
    private final PieceJointeRepository pieceJointeRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final HistoriqueTransmissionRepository historiqueTransmissionRepository;
    private final HistoriqueDocumentService historiqueService;

    public DecisionDocumentService(
            DocumentRepository documentRepository,
            DossierRepository dossierRepository,
            DepartementRepository departementRepository,
            PieceJointeRepository pieceJointeRepository,
            UtilisateurRepository utilisateurRepository,
            HistoriqueTransmissionRepository historiqueTransmissionRepository,
            HistoriqueDocumentService historiqueService) {

        this.documentRepository = documentRepository;
        this.dossierRepository = dossierRepository;
        this.departementRepository = departementRepository;
        this.pieceJointeRepository = pieceJointeRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.historiqueTransmissionRepository =
                historiqueTransmissionRepository;
        this.historiqueService = historiqueService;
    }

    // =====================================================
    // PRENDRE UNE DECISION
    // =====================================================

    @Transactional
    public Document prendreDecision(
            Long documentId,
            String action,
            String justification,
            Long destinationDepartementId,
            Long utilisateurId) {

        // 1. Vérification des paramètres

        if (utilisateurId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié.");
        }

        if (documentId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identifiant du document obligatoire.");
        }

        if (action == null || action.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "L'action est obligatoire.");
        }

        String actionNormalisee =
                action.trim().toUpperCase(Locale.ROOT);

        if (!"VALIDER".equals(actionNormalisee)
                && !"REJETER".equals(actionNormalisee)
                && !"ARCHIVER".equals(actionNormalisee)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Actions disponibles : VALIDER, REJETER, ARCHIVER.");
        }

        // 2. Récupération de l'utilisateur

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."));

        if (utilisateur.getActif() == null
                || utilisateur.getActif() != 1) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte utilisateur inactif.");
        }

        Long roleUtilisateur = utilisateur.getRoleId();

        // 3. ADMIN ne prend aucune décision métier

        if (ROLE_ADMIN.equals(roleUtilisateur)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "L'administrateur ne peut pas prendre de décision métier.");
        }

        // 4. Récupération du document

        // Le verrou pessimiste sérialise les décisions concurrentes sur ce document.
        Document document = documentRepository.findByIdForUpdate(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document introuvable : " + documentId));

        if (document.getDossierId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le document n'est associé à aucun dossier.");
        }

        Dossier dossier = dossierRepository.findByIdForUpdate(document.getDossierId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier associé introuvable."));

        if ("O".equalsIgnoreCase(dossier.getArchive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de traiter un dossier archivé.");
        }

        if (Integer.valueOf(1).equals(document.getArchive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de traiter un document archivé.");
        }

        // 5. Vérification des départements

        Long departementActuel = dossier.getDepartementActuelId();
        Long departementUtilisateur = utilisateur.getDepartementId();

        if (departementActuel == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le dossier n'a pas de département actuel.");
        }

        if (document.getDepartementActuelId() == null
                || !departementActuel.equals(
                document.getDepartementActuelId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le département actuel du document ne correspond pas "
                            + "à celui du dossier.");
        }

        if (departementUtilisateur == null
                || !departementUtilisateur.equals(departementActuel)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez traiter que les dossiers de votre département.");
        }

        // 6. Réception ne prend aucune décision métier

        if (DEPT_RECEPTION.equals(departementActuel)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La Réception ne peut pas prendre de décision métier.");
        }

        // 7. Vérification des rôles et fonctions

        boolean estFinance = DEPT_FINANCE.equals(departementActuel);
        String fonctionFinance = utilisateur.getFonctionFinance();

        if (estFinance) {

            if (!ROLE_FINANCE.equals(roleUtilisateur)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Seuls les utilisateurs Finance peuvent traiter "
                                + "les dossiers du département Finance.");
            }

            if (fonctionFinance == null
                    || (!"CONTROLLER".equalsIgnoreCase(fonctionFinance)
                    && !isPaymentOfficer(fonctionFinance))) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "L'utilisateur Finance doit avoir une fonction définie (CONTROLLER ou Responsable paiement).");
            }

        } else {

            boolean roleAutorise =
                    ROLE_RESPONSABLE_SERVICE.equals(roleUtilisateur)
                            || ROLE_EMPLOYE.equals(roleUtilisateur);

            if (!roleAutorise) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Seuls le responsable et les employés du département "
                                + "peuvent traiter ce dossier.");
            }
        }

        // Vérification du verrouillage exclusif
        if (isLockActive(document) && !utilisateurId.equals(document.getPriseEnChargePar())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce document est actuellement pris en charge par un autre employé.");
        }

        // 7 bis. Séparation validation finale / archivage
        //
        // - ARCHIVER est réservé au Responsable paiement (Finance).
        // - ARCHIVER n'est possible qu'après la validation finale
        //   (statut document 23 + dossier EN_ATTENTE_ARCHIVAGE).
        // - Une fois la validation finale faite, VALIDER et REJETER sont refusés :
        //   seul l'archivage reste possible.

        boolean validationFinaleFaite =
                DOSSIER_STATUT_EN_ATTENTE_ARCHIVAGE.equalsIgnoreCase(dossier.getStatut());

        if ("ARCHIVER".equals(actionNormalisee)) {

            if (!estFinance || !isPaymentOfficer(fonctionFinance)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Seul le Responsable paiement peut archiver une facture.");
            }

            if (!STATUT_VALIDE.equals(document.getStatutId()) || !validationFinaleFaite) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "L'archivage n'est possible qu'après la validation finale du Responsable paiement.");
            }

        } else if (estFinance
                && isPaymentOfficer(fonctionFinance)
                && STATUT_VALIDE.equals(document.getStatutId())
                && validationFinaleFaite) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La validation finale est déjà effectuée : seule l'archivage est possible.");
        }

        // 8. Vérification du statut
        //
        // Finance CONTROLLER : statut 26 TRANSMIS_FINANCE
        // Finance SM         : statut 23 VALIDE (validé par Controller)
        // Autres départements : statut 22 EN_ATTENTE, 21 EN_COURS (si pris en charge par cet utilisateur)
        // ou statut 25 RETOUR_CORRECTION après un rejet.

        Long ancienStatut = document.getStatutId();

        boolean statutAutorise;

        if (estFinance) {
            if ("CONTROLLER".equalsIgnoreCase(fonctionFinance)) {
                if (STATUT_VALIDE.equals(ancienStatut)) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Cette facture a déjà été validée par le Controller et est en attente du Responsable paiement.");
                }
                statutAutorise = STATUT_TRANSMIS_FINANCE.equals(ancienStatut);
            } else if (isPaymentOfficer(fonctionFinance)) {
                if (STATUT_TRANSMIS_FINANCE.equals(ancienStatut)) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Le Responsable paiement ne peut pas traiter une facture avant la validation du Controller (statut 26).");
                }
                statutAutorise = STATUT_VALIDE.equals(ancienStatut);
            } else {
                statutAutorise = false;
            }
        } else {
            statutAutorise =
                    STATUT_EN_ATTENTE.equals(ancienStatut)
                            || STATUT_RETOUR_CORRECTION.equals(ancienStatut)
                            || (STATUT_EN_COURS.equals(ancienStatut)
                                && utilisateurId.equals(document.getPriseEnChargePar()));
        }

        if (!statutAutorise) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    estFinance
                            ? ("Le document n'est pas au statut attendu pour votre fonction Finance (" + fonctionFinance + ").")
                            : "Le document n'est pas en attente de décision dans votre département.");
        }

        Long nouveauStatut;
        Long destinationFinale = departementActuel;
        String details;
        boolean validationFinaleResponsablePaiement = false;

        // 9. TRAITEMENT DES ACTIONS

        switch (actionNormalisee) {

            // =============================================
            // VALIDER
            // =============================================

            case "VALIDER":

                // Une signature du même utilisateur est obligatoire.

                verifierSignature(
                        documentId,
                        departementActuel,
                        utilisateurId);

                if (estFinance) {

                    if ("CONTROLLER".equalsIgnoreCase(fonctionFinance)) {
                        // Le Controller valide : passe au statut 23 (VALIDE), reste à Finance pour le SM.
                        nouveauStatut = STATUT_VALIDE;
                        destinationFinale = DEPT_FINANCE;
                        details = "Facture validée par le Finance Controller ("
                                + utilisateur.getPrenom() + " " + utilisateur.getNom()
                                + "). Transférée automatiquement au Responsable paiement pour validation finale.";
                    } else if (isPaymentOfficer(fonctionFinance)) {
                        // Le Responsable paiement valide : validation financière finale.
                        // Le document reste au statut 23 ; l'archivage (statut 28) est une
                        // action distincte (ARCHIVER) effectuée ensuite par le même rôle.
                        nouveauStatut = STATUT_VALIDE;
                        destinationFinale = DEPT_FINANCE;
                        validationFinaleResponsablePaiement = true;
                        details = "Validation financière finale effectuée par le Responsable paiement ("
                                + utilisateur.getPrenom() + " " + utilisateur.getNom()
                                + "). Facture en attente d'archivage.";
                    } else {
                        throw new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Fonction Finance non reconnue.");
                    }

                } else if (DEPT_SERVICE_GENERAL.equals(departementActuel)) {

                    // Services généraux doit obligatoirement choisir le département destinataire.
                    if (destinationDepartementId == null) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Services généraux doit sélectionner un département destinataire.");
                    }

                    verifierDestinationServicesGeneraux(destinationDepartementId);

                    if (DEPT_FINANCE.equals(destinationDepartementId)) {
                        destinationFinale = DEPT_FINANCE;
                        nouveauStatut = STATUT_TRANSMIS_FINANCE;
                        details = "Facture validée par Services généraux "
                                + "et transmise automatiquement à Finance (file Controller).";
                    } else {
                        destinationFinale = destinationDepartementId;
                        nouveauStatut = STATUT_EN_ATTENTE;

                        details = "Facture validée par Services généraux "
                                + "et transmise au département ID "
                                + destinationFinale + ".";
                    }

                } else {

                    // Les autres départements transmettent automatiquement
                    // le dossier à Finance après validation.

                    destinationFinale = DEPT_FINANCE;

                    verifierDepartementActif(destinationFinale);

                    nouveauStatut = STATUT_TRANSMIS_FINANCE;

                    details = "Facture validée par le département ID "
                            + departementActuel
                            + " et transmise automatiquement à Finance (file Controller).";
                }

                break;

            // =============================================
            // REJETER
            // =============================================

            case "REJETER":

                if (justification == null || justification.isBlank()) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Une justification est obligatoire pour rejeter.");
                }

                String motif = justification.trim();

                if (estFinance) {

                    if ("CONTROLLER".equalsIgnoreCase(fonctionFinance)) {
                        // Le Controller rejette : retourne le dossier au dernier département
                        // ayant transmis le dossier à Finance.
                        destinationFinale =
                                retrouverDepartementPrecedent(
                                        dossier.getDossierId(),
                                        departementActuel,
                                        dossier.getDepartementOrigineId());

                        verifierDepartementActif(destinationFinale);

                        nouveauStatut = STATUT_RETOUR_CORRECTION;

                        details = "Dossier rejeté par le Finance Controller ("
                                + utilisateur.getPrenom() + " " + utilisateur.getNom()
                                + ") et retourné au département précédent ID " + destinationFinale
                                + " pour correction. Motif : " + motif;

                    } else if (isPaymentOfficer(fonctionFinance)) {
                        // Le Responsable paiement rejette : retourne dans la file du Controller avec statut 26.
                        destinationFinale = DEPT_FINANCE;
                        nouveauStatut = STATUT_TRANSMIS_FINANCE;

                        details = "Facture rejetée par le Responsable paiement ("
                                + utilisateur.getPrenom() + " " + utilisateur.getNom()
                                + ") et retournée dans la file du Finance Controller. Motif : " + motif;

                    } else {
                        throw new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Fonction Finance non reconnue.");
                    }

                } else {

                    // Tout département (y compris Services généraux) retourne le dossier
                    // au département qui le lui a transmis immédiatement avant lui.
                    destinationFinale =
                            retrouverDepartementPrecedent(
                                    dossier.getDossierId(),
                                    departementActuel,
                                    dossier.getDepartementOrigineId());

                    verifierDepartementActif(destinationFinale);

                    nouveauStatut = STATUT_RETOUR_CORRECTION;

                    Departement deptPrecedent = departementRepository
                            .findById(destinationFinale)
                            .orElse(null);
                    String nomDeptPrecedent = deptPrecedent != null
                            ? deptPrecedent.getNom()
                            : ("ID " + destinationFinale);

                    details = "Dossier rejeté et retourné à " + nomDeptPrecedent
                            + " pour correction. Motif : " + motif;
                }

                break;

            // =============================================
            // ARCHIVER (Responsable paiement, après validation finale)
            // =============================================

            case "ARCHIVER":

                // Les garde-fous (rôle, statut 23, validation finale faite)
                // sont vérifiés plus haut (étape 7 bis).
                nouveauStatut = STATUT_ARCHIVE;
                destinationFinale = DEPT_FINANCE;
                details = "Facture archivée définitivement par le Responsable paiement ("
                        + utilisateur.getPrenom() + " " + utilisateur.getNom() + ").";

                break;

            default:

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Action invalide.");
        }

        // 10. Vérification de la destination finale

        if (!destinationFinale.equals(departementActuel)) {
            verifierDepartementActif(destinationFinale);
        }

        // 11. Mise à jour du document

        LocalDateTime maintenant = LocalDateTime.now();

        document.setStatutId(nouveauStatut);
        document.setPriseEnChargePar(null);
        document.setDatePriseEnCharge(null);

        if (STATUT_ARCHIVE.equals(nouveauStatut)) {
            document.setArchive(1);
            document.setDateSortie(maintenant);
        }

        if (!destinationFinale.equals(departementActuel)) {
            document.setDepartementActuelId(destinationFinale);
            document.setDateEntreeDepartement(maintenant);
        }

        Document documentSauvegarde =
                documentRepository.save(document);

        // 12. Mise à jour du dossier

        dossier.setDepartementActuelId(destinationFinale);

        if (STATUT_ARCHIVE.equals(nouveauStatut)) {

            dossier.setStatut("ARCHIVE");
            dossier.setArchive("O");

        } else if (STATUT_REJETE.equals(nouveauStatut)) {

            dossier.setStatut("REJETE");

        } else if (STATUT_RETOUR_CORRECTION.equals(nouveauStatut)) {

            dossier.setStatut("RETOUR_CORRECTION");

        } else if (STATUT_VALIDE.equals(nouveauStatut)) {

            dossier.setStatut(validationFinaleResponsablePaiement
                    ? DOSSIER_STATUT_EN_ATTENTE_ARCHIVAGE
                    : "VALIDE");

        } else if (STATUT_TRANSMIS_FINANCE.equals(nouveauStatut)) {

            dossier.setStatut("TRANSMIS_FINANCE");

        } else {

            dossier.setStatut("EN_COURS");
        }

        dossierRepository.save(dossier);

        // 13. Historique du document

        historiqueService.enregistrerAction(
                documentId,
                utilisateurId,
                ancienStatut,
                nouveauStatut,
                "ARCHIVER".equals(actionNormalisee) ? "ARCHIVAGE" : actionNormalisee,
                details);

        // 14. Historique de transmission

        if (!destinationFinale.equals(departementActuel)) {

            Departement destination = departementRepository
                    .findById(destinationFinale)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Département destinataire introuvable."));

            HistoriqueTransmission transmission =
                    new HistoriqueTransmission();

            transmission.setDossierId(dossier.getDossierId());
            transmission.setDepartementSourceId(departementActuel);
            transmission.setDepartementDestinationId(destinationFinale);
            transmission.setUtilisateurId(utilisateurId);
            transmission.setDateTransmission(maintenant);

            transmission.setCommentaire(
                    "Dossier " + dossier.getNomDossier()
                            + " transmis du département ID "
                            + departementActuel
                            + " vers " + destination.getNom()
                            + ". Action : " + actionNormalisee
                            + ". Détails : " + details);

            historiqueTransmissionRepository.save(transmission);
        }

        return documentSauvegarde;
    }

    // =====================================================
    // RETROUVER LE DEPARTEMENT PRECEDENT DANS LE WORKFLOW
    // =====================================================

    private Long retrouverDepartementPrecedent(
            Long dossierId,
            Long departementActuel,
            Long fallbackDepartementOrigineId) {

        List<HistoriqueTransmission> transmissions =
                historiqueTransmissionRepository.findByDossierIdOrderByDateTransmissionDesc(dossierId);

        Optional<HistoriqueTransmission> derniereTransmissionEntrante = transmissions.stream()
                .filter(t -> departementActuel.equals(t.getDepartementDestinationId())
                        && t.getDepartementSourceId() != null
                        && !departementActuel.equals(t.getDepartementSourceId())
                        && (t.getCommentaire() == null || !t.getCommentaire().contains("Action : REJETER")))
                .findFirst();

        if (derniereTransmissionEntrante.isEmpty()) {
            // Fallback si la seule transmission entrante trouvée n'a pas de commentaire filtrable
            derniereTransmissionEntrante = transmissions.stream()
                    .filter(t -> departementActuel.equals(t.getDepartementDestinationId())
                            && t.getDepartementSourceId() != null
                            && !departementActuel.equals(t.getDepartementSourceId()))
                    .findFirst();
        }

        if (derniereTransmissionEntrante.isPresent()) {
            return derniereTransmissionEntrante.get().getDepartementSourceId();
        }

        if (fallbackDepartementOrigineId != null
                && !departementActuel.equals(fallbackDepartementOrigineId)) {
            return fallbackDepartementOrigineId;
        }

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Impossible de retrouver le département précédent pour le retour.");
    }

    // =====================================================
    // VERIFIER LA SIGNATURE
    // =====================================================

    private void verifierSignature(
            Long documentId,
            Long departementActuel,
            Long utilisateurId) {

        boolean signatureValide =
                pieceJointeRepository
                        .findByDocumentIdAndTypePieceAndDepartementId(
                                documentId,
                                "SIGNATURE",
                                departementActuel)
                        .stream()
                        .anyMatch(piece -> {

                            if (!"image/jpeg".equalsIgnoreCase(
                                    piece.getTypeMime())) {
                                return false;
                            }

                            if (piece.getAjoutePar() == null
                                    || !utilisateurId.equals(
                                    piece.getAjoutePar())) {
                                return false;
                            }

                            Utilisateur auteur = utilisateurRepository
                                    .findById(piece.getAjoutePar())
                                    .orElse(null);

                            if (auteur == null
                                    || auteur.getActif() == null
                                    || auteur.getActif() != 1
                                    || !departementActuel.equals(
                                    auteur.getDepartementId())) {
                                return false;
                            }

                            Long roleAuteur = auteur.getRoleId();

                            if (!DEPT_FINANCE.equals(departementActuel)) {
                                return ROLE_RESPONSABLE_SERVICE.equals(roleAuteur)
                                        || ROLE_EMPLOYE.equals(roleAuteur);
                            }

                            return ROLE_FINANCE.equals(roleAuteur);
                        });

        if (!signatureValide) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une signature JPEG déposée par votre compte "
                            + "est obligatoire avant la validation.");
        }
    }

    // =====================================================
    // DESTINATIONS AUTORISEES DE SERVICES GENERAUX
    // =====================================================

    private void verifierDestinationServicesGeneraux(Long destinationId) {

        if (destinationId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le département destinataire est obligatoire.");
        }

        if (!DESTINATIONS_SERVICE_GENERAL.contains(destinationId)
                && !estDirectionGenerale(destinationId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Services généraux peut transmettre uniquement vers "
                            + "IT, Finance, RH, Commercial, Direction Générale, Services généraux ou Opérations.");
        }

        verifierDepartementActif(destinationId);
    }

    private boolean estDirectionGenerale(Long departementId) {
        return departementRepository.findById(departementId)
                .map(departement -> {
                    String nom = departement.getNom();
                    if (nom == null) {
                        return false;
                    }
                    String normalized = java.text.Normalizer
                            .normalize(nom, java.text.Normalizer.Form.NFD)
                            .replaceAll("\\p{M}", "")
                            .trim()
                            .toUpperCase(Locale.ROOT);
                    return normalized.contains("DIRECTION GENERALE");
                })
                .orElse(false);
    }

    // =====================================================
    // PRISE EN CHARGE EXCLUSIVE ET LIBERATION DU VERROU
    // =====================================================

    @Transactional
    public Document prendreEnCharge(Long documentId, Long utilisateurId) {
        if (utilisateurId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur non authentifié.");
        }
        if (documentId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identifiant du document obligatoire.");
        }

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));

        if (utilisateur.getActif() == null || utilisateur.getActif() != 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte utilisateur inactif.");
        }
        if (ROLE_ADMIN.equals(utilisateur.getRoleId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "L'administrateur ne peut pas prendre en charge un document.");
        }

        Document document = documentRepository.findByIdForUpdate(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable : " + documentId));

        if (document.getDossierId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le document n'est associé à aucun dossier.");
        }

        Dossier dossier = dossierRepository.findByIdForUpdate(document.getDossierId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dossier associé introuvable."));

        if ("O".equalsIgnoreCase(dossier.getArchive()) || Integer.valueOf(1).equals(document.getArchive())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Impossible de prendre en charge un document archivé.");
        }

        Long departementActuel = dossier.getDepartementActuelId();
        if (departementActuel == null || !departementActuel.equals(document.getDepartementActuelId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Incohérence de département entre le dossier et le document.");
        }
        if (!departementActuel.equals(utilisateur.getDepartementId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez prendre en charge que les documents de votre département.");
        }
        if (DEPT_RECEPTION.equals(departementActuel)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La Réception ne prend pas en charge les décisions métier.");
        }

        boolean estFinance = DEPT_FINANCE.equals(departementActuel);
        String fonctionFinance = utilisateur.getFonctionFinance();
        if (estFinance) {
            if (!ROLE_FINANCE.equals(utilisateur.getRoleId())
                    || fonctionFinance == null
                    || (!"CONTROLLER".equalsIgnoreCase(fonctionFinance) && !isPaymentOfficer(fonctionFinance))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès Finance non autorisé.");
            }
        } else if (!ROLE_RESPONSABLE_SERVICE.equals(utilisateur.getRoleId())
                && !ROLE_EMPLOYE.equals(utilisateur.getRoleId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Rôle non autorisé pour la prise en charge.");
        }

        if (isLockActive(document)) {
            if (utilisateurId.equals(document.getPriseEnChargePar())) {
                return document;
            }
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce document est déjà pris en charge par un autre employé.");
        }

        Long ancienStatut = document.getStatutId();
        Long nouveauStatut = ancienStatut;
        if (estFinance) {
            boolean statutFinanceValide = ("CONTROLLER".equalsIgnoreCase(fonctionFinance) && STATUT_TRANSMIS_FINANCE.equals(ancienStatut))
                    || (isPaymentOfficer(fonctionFinance) && STATUT_VALIDE.equals(ancienStatut));
            if (!statutFinanceValide) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le document n'est pas au statut attendu pour votre fonction Finance.");
            }
        } else {
            boolean statutDeptValide = STATUT_EN_ATTENTE.equals(ancienStatut)
                    || STATUT_RETOUR_CORRECTION.equals(ancienStatut)
                    || STATUT_EN_COURS.equals(ancienStatut);
            if (!statutDeptValide) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le document n'est pas disponible pour prise en charge.");
            }
            nouveauStatut = STATUT_EN_COURS;
            document.setStatutId(nouveauStatut);
            dossier.setStatut("EN_COURS_DE_TRAITEMENT");
            dossierRepository.save(dossier);
        }

        document.setPriseEnChargePar(utilisateurId);
        document.setDatePriseEnCharge(LocalDateTime.now());
        Document saved = documentRepository.save(document);

        historiqueService.enregistrerAction(
                documentId,
                utilisateurId,
                ancienStatut,
                nouveauStatut,
                "PRISE_EN_CHARGE",
                "Facture prise en charge par " + utilisateur.getPrenom() + " " + utilisateur.getNom() + ".");

        return saved;
    }

    @Transactional
    public Document libererPriseEnCharge(Long documentId, Long utilisateurId) {
        if (utilisateurId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur non authentifié.");
        }

        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));

        Document document = documentRepository.findByIdForUpdate(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable : " + documentId));

        if (document.getPriseEnChargePar() == null) {
            return document;
        }

        boolean lockExpired = !isLockActive(document);
        if (!utilisateurId.equals(document.getPriseEnChargePar()) && !lockExpired) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul l'employé ayant pris en charge le document peut le libérer avant expiration.");
        }

        Long ancienStatut = document.getStatutId();
        Long nouveauStatut = ancienStatut;

        if (!DEPT_FINANCE.equals(document.getDepartementActuelId()) && STATUT_EN_COURS.equals(ancienStatut)) {
            nouveauStatut = STATUT_EN_ATTENTE;
            document.setStatutId(nouveauStatut);
            if (document.getDossierId() != null) {
                dossierRepository.findById(document.getDossierId()).ifPresent(dossier -> {
                    dossier.setStatut("EN_ATTENTE");
                    dossierRepository.save(dossier);
                });
            }
        }

        document.setPriseEnChargePar(null);
        document.setDatePriseEnCharge(null);
        Document saved = documentRepository.save(document);

        historiqueService.enregistrerAction(
                documentId,
                utilisateurId,
                ancienStatut,
                nouveauStatut,
                "LIBERATION",
                "Prise en charge libérée par " + utilisateur.getPrenom() + " " + utilisateur.getNom() + ".");

        return saved;
    }

    private boolean isPaymentOfficer(String fonctionFinance) {
        return "PAYMENT_OFFICER".equalsIgnoreCase(fonctionFinance);
    }

    public boolean isLockActive(Document document) {
        return document != null && document.getPriseEnChargePar() != null;
    }

    // =====================================================
    // VERIFIER QUE LE DEPARTEMENT EST ACTIF
    // =====================================================

    private void verifierDepartementActif(Long departementId) {

        Departement departement = departementRepository
                .findById(departementId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Département destinataire introuvable : "
                                + departementId));

        if (departement.getActif() == null
                || departement.getActif() != 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le département destinataire est inactif.");
        }
    }
}
