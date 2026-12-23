package tn.mawdy.mawdybackend.service;

import tn.mawdy.mawdybackend.dto.HistoriqueGlobalResponse;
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

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HistoriqueDocumentService {

    private static final Long ROLE_ADMIN = 1L;
    private static final Long ROLE_RESPONSABLE_SERVICE = 2L;
    private static final Long ROLE_EMPLOYE = 3L;
    private static final Long ROLE_FINANCE = 4L;

    private static final Long DEPT_FINANCE = 6L;
    private static final Long DEPT_RECEPTION = 15L;

    private final HistoriqueDocumentRepository historiqueRepository;
    private final DocumentRepository documentRepository;
    private final DossierRepository dossierRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final HistoriqueTransmissionRepository historiqueTransmissionRepository;
    private final DepartementRepository departementRepository;
    private final RoleRepository roleRepository;

    public HistoriqueDocumentService(
            HistoriqueDocumentRepository historiqueRepository,
            DocumentRepository documentRepository,
            DossierRepository dossierRepository,
            UtilisateurRepository utilisateurRepository,
            HistoriqueTransmissionRepository historiqueTransmissionRepository,
            DepartementRepository departementRepository,
            RoleRepository roleRepository) {

        this.historiqueRepository = historiqueRepository;
        this.documentRepository = documentRepository;
        this.dossierRepository = dossierRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.historiqueTransmissionRepository = historiqueTransmissionRepository;
        this.departementRepository = departementRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public HistoriqueDocument enregistrerAction(
            Long documentId,
            Long utilisateurId,
            Long ancienStatutId,
            Long nouveauStatutId,
            String action,
            String details) {

        HistoriqueDocument historique = new HistoriqueDocument();

        historique.setDocumentId(documentId);
        historique.setUtilisateurId(utilisateurId);
        historique.setAncienStatutId(ancienStatutId);
        historique.setNouveauStatutId(nouveauStatutId);
        historique.setAction(action);
        historique.setDetails(details);

        return historiqueRepository.save(historique);
    }

    @Transactional(readOnly = true)
    public List<HistoriqueDocument> consulterHistorique(
            Long documentId,
            Principal principal) {

        Utilisateur utilisateur = getAuthorizedUser(principal, true);
        Long departementId = utilisateur.getDepartementId();
        boolean estReception = DEPT_RECEPTION.equals(departementId);

        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document introuvable."
                ));

        Dossier dossierDocument = document.getDossierId() == null ? null
                : dossierRepository.findById(document.getDossierId()).orElse(null);

        boolean aParticipe = dossierDocument != null
                && historiqueTransmissionRepository
                .findByDossierIdOrderByDateTransmissionDesc(dossierDocument.getDossierId())
                .stream()
                .anyMatch(t -> Objects.equals(t.getDepartementSourceId(), departementId)
                        || Objects.equals(t.getDepartementDestinationId(), departementId));

        if (estReception) {
            boolean receptionAutorisee = dossierDocument != null
                    && Objects.equals(dossierDocument.getCreePar(), utilisateur.getUtilisateurId())
                    && (DEPT_RECEPTION.equals(dossierDocument.getDepartementActuelId()) || aParticipe);
            if (!receptionAutorisee) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "La Réception ne peut consulter que l'historique de ses propres dossiers.");
            }
        } else {
            boolean departementAutorise = departementId.equals(document.getDepartementActuelId()) || aParticipe;
            if (!departementAutorise) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Ce document ne concerne pas votre département."
                );
            }
        }

        return historiqueRepository.findByDocumentIdOrderByDateActionDesc(documentId);
    }

    /**
     * Retourne le journal d'audit global paginé et filtré depuis Oracle,
     * restreint aux dossiers et actions accessibles au département de l'utilisateur.
     */
    @Transactional(readOnly = true)
    public HistoriquePageResponse consulterHistoriqueGlobal(
            Principal principal,
            String search,
            String action,
            Long utilisateurId,
            Long serviceId,
            LocalDate dateFrom,
            LocalDate dateTo,
            int page,
            int size) {

        Utilisateur utilisateur = getAuthorizedUser(principal, false);
        List<HistoriqueGlobalResponse> authorizedEntries = buildAuthorizedEntries(utilisateur);

        // Facettes calculées sur l'ensemble des entrées autorisées
        Map<Long, String> userFacets = new LinkedHashMap<>();
        Map<Long, String> serviceFacets = new LinkedHashMap<>();
        Map<String, String> actionFacets = new LinkedHashMap<>();

        for (HistoriqueGlobalResponse entry : authorizedEntries) {
            if (entry.getUtilisateurId() != null && entry.getUtilisateurNom() != null) {
                userFacets.putIfAbsent(entry.getUtilisateurId(), entry.getUtilisateurNom());
            }
            if (entry.getServiceId() != null && entry.getServiceNom() != null) {
                serviceFacets.putIfAbsent(entry.getServiceId(), entry.getServiceNom());
            }
            if (entry.getAction() != null) {
                actionFacets.putIfAbsent(entry.getAction(), entry.getActionLabel());
            }
        }

        String normalizedSearch = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        String normalizedAction = action != null ? action.trim().toUpperCase(Locale.ROOT) : "";
        LocalDateTime fromDateTime = dateFrom != null ? dateFrom.atStartOfDay() : null;
        LocalDateTime toDateTime = dateTo != null ? dateTo.atTime(LocalTime.MAX) : null;

        List<HistoriqueGlobalResponse> filtered = authorizedEntries.stream()
                .filter(item -> {
                    if (!normalizedAction.isEmpty() && !"ALL".equals(normalizedAction)) {
                        if (!normalizedAction.equalsIgnoreCase(item.getAction())) {
                            return false;
                        }
                    }
                    if (utilisateurId != null && !Objects.equals(utilisateurId, item.getUtilisateurId())) {
                        return false;
                    }
                    if (serviceId != null && !Objects.equals(serviceId, item.getServiceId())) {
                        return false;
                    }
                    if (fromDateTime != null && item.getDateAction() != null
                            && item.getDateAction().isBefore(fromDateTime)) {
                        return false;
                    }
                    if (toDateTime != null && item.getDateAction() != null
                            && item.getDateAction().isAfter(toDateTime)) {
                        return false;
                    }
                    if (!normalizedSearch.isEmpty()) {
                        String haystack = String.join(" ",
                                safe(item.getNomDossier()),
                                safe(item.getNumeroFacture()),
                                safe(item.getFournisseur()),
                                safe(item.getUtilisateurNom()),
                                safe(item.getAction()),
                                safe(item.getActionLabel()),
                                safe(item.getServiceNom()),
                                safe(item.getDepartementSource()),
                                safe(item.getDepartementDestination()),
                                safe(item.getDetails())
                        ).toLowerCase(Locale.ROOT);
                        return haystack.contains(normalizedSearch);
                    }
                    return true;
                })
                .toList();

        int safeSize = Math.min(Math.max(size, 1), 100);
        int total = filtered.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / safeSize));
        int safePage = Math.min(Math.max(page, 1), totalPages);
        int fromIndex = (safePage - 1) * safeSize;
        int toIndex = Math.min(fromIndex + safeSize, total);

        HistoriquePageResponse response = new HistoriquePageResponse();
        response.setItems(fromIndex < total ? filtered.subList(fromIndex, toIndex) : List.of());
        response.setTotal(total);
        response.setPage(safePage);
        response.setSize(safeSize);
        response.setTotalPages(totalPages);

        response.setAvailableUsers(userFacets.entrySet().stream()
                .map(e -> new HistoriquePageResponse.FilterOption(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(HistoriquePageResponse.FilterOption::getLabel, String.CASE_INSENSITIVE_ORDER))
                .toList());
        response.setAvailableServices(serviceFacets.entrySet().stream()
                .map(e -> new HistoriquePageResponse.FilterOption(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(HistoriquePageResponse.FilterOption::getLabel, String.CASE_INSENSITIVE_ORDER))
                .toList());
        response.setAvailableActions(actionFacets.entrySet().stream()
                .map(e -> new HistoriquePageResponse.ActionOption(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(HistoriquePageResponse.ActionOption::getLabel, String.CASE_INSENSITIVE_ORDER))
                .toList());

        return response;
    }

    /**
     * Retourne un résumé chiffré des activités récentes pour le Dashboard principal.
     */
    @Transactional(readOnly = true)
    public HistoriqueSummaryResponse consulterResumeHistorique(Principal principal) {
        Utilisateur utilisateur = getAuthorizedUser(principal, false);
        List<HistoriqueGlobalResponse> authorizedEntries = buildAuthorizedEntries(utilisateur);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime last24h = now.minusHours(24);
        LocalDateTime last7d = now.minusDays(7);

        long count24h = authorizedEntries.stream()
                .filter(e -> e.getDateAction() != null && !e.getDateAction().isBefore(last24h))
                .count();
        long count7d = authorizedEntries.stream()
                .filter(e -> e.getDateAction() != null && !e.getDateAction().isBefore(last7d))
                .count();

        return new HistoriqueSummaryResponse(authorizedEntries.size(), count24h, count7d);
    }

    private Utilisateur getAuthorizedUser(Principal principal, boolean allowReception) {
        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentification obligatoire."
            );
        }

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."
                ));

        if (utilisateur.getActif() == null || utilisateur.getActif() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte utilisateur inactif."
            );
        }

        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        if (roleId == null || departementId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Profil utilisateur incomplet."
            );
        }

        if (ROLE_ADMIN.equals(roleId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous n'etes pas autorise a consulter cet historique."
            );
        }

        boolean estReception = DEPT_RECEPTION.equals(departementId);
        if (estReception && !allowReception) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La Réception n'est pas autorisée à consulter l'historique global."
            );
        }

        boolean profilService = ROLE_RESPONSABLE_SERVICE.equals(roleId)
                || ROLE_EMPLOYE.equals(roleId);
        boolean profilFinance = ROLE_FINANCE.equals(roleId)
                && DEPT_FINANCE.equals(departementId);

        if (!estReception && !profilService && !profilFinance) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acces a l'historique non autorise."
            );
        }

        return utilisateur;
    }

    private List<HistoriqueGlobalResponse> buildAuthorizedEntries(Utilisateur utilisateur) {
        Long userDeptId = utilisateur.getDepartementId();

        Map<Long, Document> documentsMap = documentRepository.findAll().stream()
                .collect(Collectors.toMap(Document::getDocumentId, d -> d, (a, b) -> a));
        Map<Long, Dossier> dossiersMap = dossierRepository.findAll().stream()
                .collect(Collectors.toMap(Dossier::getDossierId, d -> d, (a, b) -> a));
        Map<Long, Utilisateur> usersMap = utilisateurRepository.findAll().stream()
                .collect(Collectors.toMap(Utilisateur::getUtilisateurId, u -> u, (a, b) -> a));
        Map<Long, Departement> deptsMap = departementRepository.findAll().stream()
                .collect(Collectors.toMap(Departement::getDepartementId, d -> d, (a, b) -> a));
        Map<Long, Role> rolesMap = roleRepository.findAll().stream()
                .collect(Collectors.toMap(Role::getRoleId, r -> r, (a, b) -> a));

        List<HistoriqueTransmission> allTransmissions = historiqueTransmissionRepository.findAll();
        Map<Long, List<HistoriqueTransmission>> transmissionsByDossier = new HashMap<>();
        Set<Long> dossiersParticipes = new HashSet<>();

        for (HistoriqueTransmission t : allTransmissions) {
            if (t.getDossierId() != null) {
                transmissionsByDossier
                        .computeIfAbsent(t.getDossierId(), k -> new ArrayList<>())
                        .add(t);
                if (Objects.equals(t.getDepartementSourceId(), userDeptId)
                        || Objects.equals(t.getDepartementDestinationId(), userDeptId)) {
                    dossiersParticipes.add(t.getDossierId());
                }
            }
        }

        // Pré-indexer les documents principaux par dossier pour rattacher d'éventuelles transmissions orphelines
        Map<Long, Document> docByDossier = new HashMap<>();
        for (Document doc : documentsMap.values()) {
            if (doc.getDossierId() != null) {
                docByDossier.putIfAbsent(doc.getDossierId(), doc);
            }
        }

        List<HistoriqueDocument> docHistories = historiqueRepository.findAllByOrderByDateActionDesc();
        List<HistoriqueGlobalResponse> result = new ArrayList<>();
        Set<HistoriqueTransmission> matchedTransmissions = Collections.newSetFromMap(new IdentityHashMap<>());

        for (HistoriqueDocument h : docHistories) {
            Document doc = h.getDocumentId() != null ? documentsMap.get(h.getDocumentId()) : null;
            Dossier dossier = (doc != null && doc.getDossierId() != null)
                    ? dossiersMap.get(doc.getDossierId())
                    : null;
            Utilisateur actor = h.getUtilisateurId() != null ? usersMap.get(h.getUtilisateurId()) : null;

            boolean authorized = isAuthorizedForEntry(userDeptId, utilisateur.getUtilisateurId(), doc, dossier, actor, dossiersParticipes);
            if (!authorized) {
                continue;
            }

            HistoriqueGlobalResponse item = new HistoriqueGlobalResponse();
            item.setId(h.getHistoriqueId());
            item.setSourceType("DOCUMENT");
            item.setDocumentId(h.getDocumentId());
            item.setDossierId(dossier != null ? dossier.getDossierId() : (doc != null ? doc.getDossierId() : null));
            item.setNomDossier(dossier != null ? dossier.getNomDossier()
                    : (doc != null && doc.getReferenceDocument() != null ? doc.getReferenceDocument() : "-"));
            item.setNumeroFacture(doc != null ? doc.getNumeroFacture() : null);
            item.setFournisseur(doc != null ? doc.getFournisseur() : null);

            item.setUtilisateurId(h.getUtilisateurId());
            if (actor != null) {
                item.setUtilisateurNom((safe(actor.getPrenom()) + " " + safe(actor.getNom())).trim());
                Role role = actor.getRoleId() != null ? rolesMap.get(actor.getRoleId()) : null;
                item.setUtilisateurRole(resolveRoleLabel(role, actor));
            } else {
                item.setUtilisateurNom(h.getUtilisateurId() != null ? "Utilisateur #" + h.getUtilisateurId() : "Système");
                item.setUtilisateurRole("");
            }

            String actionCode = h.getAction() != null ? h.getAction().trim().toUpperCase(Locale.ROOT) : "ACTION";
            item.setAction(actionCode);
            item.setActionLabel(resolveActionLabel(actionCode, h.getNouveauStatutId()));

            item.setAncienStatutId(h.getAncienStatutId());
            item.setAncienStatut(resolveStatutLabel(h.getAncienStatutId()));
            item.setNouveauStatutId(h.getNouveauStatutId());
            item.setNouveauStatut(resolveStatutLabel(h.getNouveauStatutId()));
            item.setDetails(h.getDetails());
            item.setDateAction(h.getDateAction());

            // Associer une éventuelle transmission correspondante sans créer de doublon
            HistoriqueTransmission matchedTransmission = findMatchingTransmission(
                    dossier != null ? dossier.getDossierId() : null,
                    h.getUtilisateurId(),
                    h.getDateAction(),
                    actionCode,
                    transmissionsByDossier,
                    matchedTransmissions
            );

            if (matchedTransmission != null) {
                matchedTransmissions.add(matchedTransmission);
                Departement src = deptsMap.get(matchedTransmission.getDepartementSourceId());
                Departement dst = deptsMap.get(matchedTransmission.getDepartementDestinationId());
                item.setDepartementSource(src != null ? src.getNom() : "Dépt #" + matchedTransmission.getDepartementSourceId());
                item.setDepartementDestination(dst != null ? dst.getNom() : "Dépt #" + matchedTransmission.getDepartementDestinationId());
                item.setServiceId(matchedTransmission.getDepartementSourceId());
                item.setServiceNom(item.getDepartementSource());
            } else {
                Long serviceId = resolveServiceId(actor, doc, dossier);
                item.setServiceId(serviceId);
                Departement dept = serviceId != null ? deptsMap.get(serviceId) : null;
                item.setServiceNom(dept != null ? dept.getNom() : (serviceId != null ? "Dépt #" + serviceId : "-"));
            }

            result.add(item);
        }

        // Conserver d'éventuelles anciennes transmissions Oracle sans ligne HistoriqueDocument associée
        for (HistoriqueTransmission t : allTransmissions) {
            if (matchedTransmissions.contains(t)) {
                continue;
            }
            Dossier dossier = t.getDossierId() != null ? dossiersMap.get(t.getDossierId()) : null;
            Document doc = t.getDossierId() != null ? docByDossier.get(t.getDossierId()) : null;
            Utilisateur actor = t.getUtilisateurId() != null ? usersMap.get(t.getUtilisateurId()) : null;

            boolean authorized = isAuthorizedForEntry(userDeptId, utilisateur.getUtilisateurId(), doc, dossier, actor, dossiersParticipes)
                    || Objects.equals(t.getDepartementSourceId(), userDeptId)
                    || Objects.equals(t.getDepartementDestinationId(), userDeptId);
            if (!authorized) {
                continue;
            }

            HistoriqueGlobalResponse item = new HistoriqueGlobalResponse();
            item.setId(t.getTransmissionId() != null ? -t.getTransmissionId() : null);
            item.setSourceType("TRANSMISSION");
            item.setDocumentId(doc != null ? doc.getDocumentId() : null);
            item.setDossierId(t.getDossierId());
            item.setNomDossier(dossier != null ? dossier.getNomDossier() : "Dossier #" + t.getDossierId());
            item.setNumeroFacture(doc != null ? doc.getNumeroFacture() : null);
            item.setFournisseur(doc != null ? doc.getFournisseur() : null);
            item.setUtilisateurId(t.getUtilisateurId());
            if (actor != null) {
                item.setUtilisateurNom((safe(actor.getPrenom()) + " " + safe(actor.getNom())).trim());
                Role role = actor.getRoleId() != null ? rolesMap.get(actor.getRoleId()) : null;
                item.setUtilisateurRole(resolveRoleLabel(role, actor));
            } else {
                item.setUtilisateurNom(t.getUtilisateurId() != null ? "Utilisateur #" + t.getUtilisateurId() : "Système");
                item.setUtilisateurRole("");
            }

            Departement src = deptsMap.get(t.getDepartementSourceId());
            Departement dst = deptsMap.get(t.getDepartementDestinationId());
            item.setDepartementSource(src != null ? src.getNom() : "Dépt #" + t.getDepartementSourceId());
            item.setDepartementDestination(dst != null ? dst.getNom() : "Dépt #" + t.getDepartementDestinationId());
            item.setServiceId(t.getDepartementSourceId());
            item.setServiceNom(item.getDepartementSource());

            item.setAction("TRANSMISSION");
            item.setActionLabel("Transmission");
            item.setDetails(t.getCommentaire());
            item.setDateAction(t.getDateTransmission());

            result.add(item);
        }

        result.sort(Comparator.comparing(
                HistoriqueGlobalResponse::getDateAction,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));

        return result;
    }

    private boolean isAuthorizedForEntry(
            Long userDeptId,
            Long userId,
            Document doc,
            Dossier dossier,
            Utilisateur actor,
            Set<Long> dossiersParticipes) {

        if (doc != null && Objects.equals(doc.getDepartementActuelId(), userDeptId)) {
            return true;
        }
        if (dossier != null && Objects.equals(dossier.getDepartementActuelId(), userDeptId)) {
            return true;
        }
        if (dossier != null && dossiersParticipes.contains(dossier.getDossierId())) {
            return true;
        }
        if (actor != null && Objects.equals(actor.getUtilisateurId(), userId)) {
            return true;
        }
        return actor != null && Objects.equals(actor.getDepartementId(), userDeptId);
    }

    private HistoriqueTransmission findMatchingTransmission(
            Long dossierId,
            Long utilisateurId,
            LocalDateTime dateAction,
            String actionCode,
            Map<Long, List<HistoriqueTransmission>> transmissionsByDossier,
            Set<HistoriqueTransmission> matchedTransmissions) {

        if (dossierId == null || dateAction == null) {
            return null;
        }
        if (!Set.of("TRANSMISSION", "VALIDER", "REJETER").contains(actionCode)) {
            return null;
        }

        List<HistoriqueTransmission> candidates = transmissionsByDossier.get(dossierId);
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }

        return candidates.stream()
                .filter(t -> !matchedTransmissions.contains(t))
                .filter(t -> Objects.equals(t.getUtilisateurId(), utilisateurId))
                .filter(t -> t.getDateTransmission() != null
                        && Math.abs(Duration.between(t.getDateTransmission(), dateAction).getSeconds()) <= 5)
                .min(Comparator.comparingLong(t -> Math.abs(Duration.between(t.getDateTransmission(), dateAction).getSeconds())))
                .orElse(null);
    }

    private Long resolveServiceId(Utilisateur actor, Document doc, Dossier dossier) {
        if (actor != null && actor.getDepartementId() != null) {
            return actor.getDepartementId();
        }
        if (doc != null && doc.getDepartementActuelId() != null) {
            return doc.getDepartementActuelId();
        }
        return dossier != null ? dossier.getDepartementActuelId() : null;
    }

    private String resolveRoleLabel(Role role, Utilisateur actor) {
        if (actor != null && actor.getFonctionFinance() != null && !actor.getFonctionFinance().isBlank()) {
            if ("CONTROLLER".equalsIgnoreCase(actor.getFonctionFinance())) {
                return "Finance Controller";
            }
            if ("PAYMENT_OFFICER".equalsIgnoreCase(actor.getFonctionFinance())) {
                return "Responsable paiement";
            }
        }
        if (role == null || role.getNom() == null) {
            return "";
        }
        return switch (role.getNom().trim().toUpperCase(Locale.ROOT)) {
            case "ADMIN" -> "Administrateur";
            case "RESPONSABLE_SERVICE" -> "Responsable de service";
            case "EMPLOYE" -> "Employé";
            case "FINANCE" -> "Gestionnaire Finance";
            default -> role.getNom();
        };
    }

    private String resolveActionLabel(String actionCode, Long nouveauStatutId) {
        if (actionCode == null) {
            return "Action";
        }
        return switch (actionCode) {
            case "CREATION" -> "Création de facture";
            case "MODIFICATION" -> "Modification de facture";
            case "PRISE_EN_CHARGE" -> "Prise en charge";
            case "LIBERATION" -> "Libération prise en charge";
            case "TRANSMISSION" -> "Transmission";
            case "VALIDER", "VALIDATION" -> "Validation";
            case "REJETER", "REJET" -> Long.valueOf(25L).equals(nouveauStatutId)
                    ? "Retour pour correction"
                    : "Rejet";
            case "AJOUT_SIGNATURE" -> "Ajout de signature";
            case "AJOUT_DOCUMENT" -> "Ajout de pièce jointe";
            case "PAIEMENT", "PAYER" -> "Paiement";
            case "ARCHIVAGE", "ARCHIVER" -> "Archivage";
            default -> actionCode.replace('_', ' ');
        };
    }

    private String resolveStatutLabel(Long statutId) {
        if (statutId == null) {
            return null;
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

    private String safe(String value) {
        return value != null ? value : "";
    }
}
