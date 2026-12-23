
package tn.mawdy.mawdybackend.service;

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

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class TransmissionService {

    // Identifiants des départements existants dans MAWDY
    private static final Long DEPT_JURIDIQUE = 1L;
    private static final Long DEPT_SERVICES_GENERAUX = 2L;
    private static final Long DEPT_OPERATIONS = 3L;
    private static final Long DEPT_REMORQUAGE = 4L;
    private static final Long DEPT_IT = 5L;
    private static final Long DEPT_FINANCE = 6L;
    private static final Long DEPT_RH = 7L;
    private static final Long DEPT_COMMERCIAL = 8L;
    private static final Long DEPT_RECEPTION = 15L;

    // Seul rôle ayant un traitement particulier
    private static final Long ROLE_ADMIN = 1L;

    // Statuts document existants
    private static final Long STATUT_EN_ATTENTE = 22L;
    private static final Long STATUT_TRANSMIS_FINANCE = 26L;

    // Destinations autorisées depuis Réception
    private static final Set<Long> DESTINATIONS_RECEPTION = Set.of(
            DEPT_JURIDIQUE,
            DEPT_REMORQUAGE,
            DEPT_OPERATIONS,
            DEPT_SERVICES_GENERAUX
    );

    // Destinations autorisées depuis Services généraux
    private static final Set<Long> DESTINATIONS_SERVICES_GENERAUX = Set.of(
            DEPT_IT,
            DEPT_FINANCE,
            DEPT_RH,
            DEPT_COMMERCIAL,
            DEPT_SERVICES_GENERAUX,
            DEPT_OPERATIONS
    );

    private final DossierRepository dossierRepository;
    private final DepartementRepository departementRepository;
    private final DocumentRepository documentRepository;
    private final HistoriqueDocumentService historiqueService;
    private final HistoriqueTransmissionRepository historiqueTransmissionRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PieceJointeRepository pieceJointeRepository;

    public TransmissionService(
            DossierRepository dossierRepository,
            DepartementRepository departementRepository,
            DocumentRepository documentRepository,
            HistoriqueTransmissionRepository historiqueTransmissionRepository,
            HistoriqueDocumentService historiqueService,
            UtilisateurRepository utilisateurRepository,
            PieceJointeRepository pieceJointeRepository) {

        this.dossierRepository = dossierRepository;
        this.departementRepository = departementRepository;
        this.documentRepository = documentRepository;
        this.historiqueTransmissionRepository = historiqueTransmissionRepository;
        this.historiqueService = historiqueService;
        this.utilisateurRepository = utilisateurRepository;
        this.pieceJointeRepository = pieceJointeRepository;
    }

    /**
     * Transmet un dossier depuis Réception ou Services généraux.
     *
     * Réception :
     * - Juridique
     * - Remorquage
     * - Opérations
     * - Services généraux
     *
     * Services généraux :
     * - IT
     * - Finance
     * - RH
     * - Commercial
     * - Direction Générale
     * - Services généraux
     * - Opérations
     *
     * Le paramètre parcours contient le parcours JSON choisi
     * par Services généraux.
     *
     * Réception doit avoir déposé sa signature JPEG avant de transmettre.
     */
    @Transactional
    public Dossier transmettreDossier(
            Long dossierId,
            Long nouveauDepartementId,
            String parcours,
            Principal principal) {

        // 1. Vérifier l'authentification

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié."
            );
        }

        if (dossierId == null || nouveauDepartementId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le dossier et le département destinataire sont obligatoires."
            );
        }

        // 2. Récupérer l'utilisateur connecté

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."
                ));

        if (!Integer.valueOf(1).equals(utilisateur.getActif())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Votre compte utilisateur est inactif."
            );
        }

        Long roleId = utilisateur.getRoleId();
        Long departementUtilisateur = utilisateur.getDepartementId();

        // 3. ADMIN ne réalise pas d'opérations métier

        if (Objects.equals(roleId, ROLE_ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "ADMIN ne peut pas transmettre les dossiers."
            );
        }

        if (departementUtilisateur == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Aucun département associé à votre compte."
            );
        }

        // 4. Identifier le département source

        boolean estReception = Objects.equals(
                departementUtilisateur,
                DEPT_RECEPTION
        );

        boolean estServicesGeneraux = Objects.equals(
                departementUtilisateur,
                DEPT_SERVICES_GENERAUX
        );

        if (!estReception && !estServicesGeneraux) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seuls Réception et Services généraux peuvent transmettre un dossier."
            );
        }

        // 5. Récupérer le dossier

        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier introuvable : " + dossierId
                ));

        if ("O".equalsIgnoreCase(dossier.getArchive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de transmettre un dossier archivé."
            );
        }

        if ("ARCHIVE".equalsIgnoreCase(dossier.getStatut())
                || "PAYE".equalsIgnoreCase(dossier.getStatut())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un dossier payé ou archivé ne peut pas être transmis."
            );
        }

        // 6. Vérifier que le dossier appartient au département connecté

        Long departementActuel = dossier.getDepartementActuelId();

        if (!Objects.equals(departementActuel, departementUtilisateur)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce dossier n'est pas actuellement affecté à votre département."
            );
        }

        if (estReception
                && !Objects.equals(
                dossier.getDepartementOrigineId(),
                DEPT_RECEPTION)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce dossier ne provient pas de Réception."
            );
        }

        // 7. Vérifier les destinations autorisées

        boolean destinationAutorisee;

        if (estReception) {

            destinationAutorisee =
                    DESTINATIONS_RECEPTION.contains(nouveauDepartementId);

        } else {

            destinationAutorisee =
                    DESTINATIONS_SERVICES_GENERAUX.contains(nouveauDepartementId)
                            || estDirectionGenerale(nouveauDepartementId);
        }

        if (!destinationAutorisee) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    estReception
                            ? "Réception peut transmettre uniquement vers Juridique, Remorquage, Opérations et Services généraux."
                            : "Destination non autorisée pour Services généraux."
            );
        }

        // 8. Récupérer le département destinataire

        Departement destination = departementRepository
                .findById(nouveauDepartementId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Département destinataire introuvable : "
                                + nouveauDepartementId
                ));

        if (!Integer.valueOf(1).equals(destination.getActif())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le département destinataire est inactif."
            );
        }

        // 9. Vérifier les documents du dossier

        List<Document> documents =
                documentRepository.findByDossierId(dossierId);

        if (documents == null || documents.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ce dossier ne contient aucun document."
            );
        }

        if (documents.size() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le dossier doit contenir exactement un document principal."
            );
        }

        // Même ordre de verrouillage que les décisions : document puis dossier.
        Document document = documentRepository.findByIdForUpdate(
                        documents.get(0).getDocumentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document introuvable."));
        dossier = dossierRepository.findByIdForUpdate(dossierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Dossier introuvable : " + dossierId));

        if (!Objects.equals(dossier.getDepartementActuelId(), departementUtilisateur)
                || "O".equalsIgnoreCase(dossier.getArchive())
                || "ARCHIVE".equalsIgnoreCase(dossier.getStatut())
                || "PAYE".equalsIgnoreCase(dossier.getStatut())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le dossier a déjà changé d'état ou n'est plus affecté à votre département.");
        }

        if (!Objects.equals(
                document.getDepartementActuelId(),
                departementActuel)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le document et le dossier ne sont pas affectés au même département."
            );
        }

        if (Integer.valueOf(1).equals(document.getArchive())
                || Objects.equals(document.getStatutId(), 28L)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un document archivé ne peut pas être transmis.");
        }

        if (document.getPriseEnChargePar() != null
                && !Objects.equals(document.getPriseEnChargePar(), utilisateur.getUtilisateurId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce document est actuellement pris en charge par un autre employé.");
        }

        Long ancienStatut = document.getStatutId();

        if (ancienStatut == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le document ne possède aucun statut."
            );
        }

        // 9 bis. Réception : une signature JPEG déposée par le même
        // utilisateur est obligatoire avant toute transmission.

        if (estReception) {
            verifierSignatureReception(
                    document.getDocumentId(),
                    utilisateur.getUtilisateurId());
        }

        // 10. Vérifier le parcours
        //
        // Le parcours est défini uniquement par Services généraux.
        // Il est conservé dans parcoursJson sous la forme envoyée
        // par le frontend (JSON).

        if (estReception && parcours != null && !parcours.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seuls Services généraux peuvent définir le parcours."
            );
        }

        if (estServicesGeneraux
                && parcours != null
                && !parcours.isBlank()) {

            dossier.setParcoursJson(parcours.trim());
        }

        // 11. Déterminer le statut du document

        Long nouveauStatut = Objects.equals(
                nouveauDepartementId,
                DEPT_FINANCE
        )
                ? STATUT_TRANSMIS_FINANCE
                : STATUT_EN_ATTENTE;

        LocalDateTime maintenant = LocalDateTime.now();

        // 12. Mettre à jour le document

        document.setDepartementActuelId(nouveauDepartementId);
        document.setDateEntreeDepartement(maintenant);
        document.setStatutId(nouveauStatut);
        document.setPriseEnChargePar(null);
        document.setDatePriseEnCharge(null);

        documentRepository.save(document);

        // 13. Mettre à jour le dossier

        dossier.setDepartementActuelId(nouveauDepartementId);

        dossier.setStatut(
                Objects.equals(nouveauDepartementId, DEPT_FINANCE)
                        ? "TRANSMIS_FINANCE"
                        : "EN_COURS"
        );

        Dossier dossierSauvegarde = dossierRepository.save(dossier);

        // 14. Enregistrer l'historique documentaire

        historiqueService.enregistrerAction(
                document.getDocumentId(),
                utilisateur.getUtilisateurId(),
                ancienStatut,
                nouveauStatut,
                "TRANSMISSION",
                "Transmission du dossier "
                        + dossier.getNomDossier()
                        + " depuis "
                        + (estReception ? "Réception" : "Services généraux")
                        + " vers "
                        + destination.getNom()
                        + "."
        );

        // 15. Enregistrer l'historique de transmission

        HistoriqueTransmission transmission =
                new HistoriqueTransmission();

        transmission.setDossierId(dossierId);
        transmission.setDepartementSourceId(departementActuel);
        transmission.setDepartementDestinationId(nouveauDepartementId);
        transmission.setUtilisateurId(utilisateur.getUtilisateurId());
        transmission.setDateTransmission(maintenant);

        transmission.setCommentaire(
                "Transmission du dossier "
                        + dossier.getNomDossier()
                        + " depuis le département "
                        + departementUtilisateur
                        + " vers "
                        + destination.getNom()
        );

        historiqueTransmissionRepository.save(transmission);

        return dossierSauvegarde;
    }

    /**
     * Vérifie qu'une signature JPEG déposée par l'utilisateur Réception
     * connecté existe pour ce document avant la transmission.
     */
    private void verifierSignatureReception(
            Long documentId,
            Long utilisateurId) {

        boolean signatureValide = pieceJointeRepository
                .findByDocumentIdAndTypePieceAndDepartementId(
                        documentId,
                        "SIGNATURE",
                        DEPT_RECEPTION)
                .stream()
                .anyMatch(piece ->
                        "image/jpeg".equalsIgnoreCase(piece.getTypeMime())
                                && piece.getAjoutePar() != null
                                && piece.getAjoutePar().equals(utilisateurId));

        if (!signatureValide) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une signature JPEG déposée par votre compte "
                            + "est obligatoire avant la transmission.");
        }
    }

    /**
     * Vérifie que le département correspond à Direction Générale.
     *
     * Recherche par nom dans Oracle afin de ne pas inventer
     * un identifiant de département.
     */
    private boolean estDirectionGenerale(Long departementId) {

        return departementRepository.findById(departementId)
                .map(departement ->
                        normaliser(departement.getNom())
                                .equals("direction generale"))
                .orElse(false);
    }

    /**
     * Normalise les noms pour comparer les accents et les majuscules.
     */
    private String normaliser(String valeur) {

        if (valeur == null) {
            return "";
        }

        return Normalizer.normalize(
                        valeur.trim().toLowerCase(),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "");
    }
}
