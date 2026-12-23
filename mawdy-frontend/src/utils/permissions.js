
import {
  ROLES,
  ROLE_IDS,
  DEPT_IDS,
  FINANCE_FUNCTIONS,
} from './constants';

// =====================================================
// UTILITAIRES
// =====================================================

const sameId = (a, b) => {
  if (a === null || a === undefined || b === null || b === undefined) {
    return false;
  }

  return String(a) === String(b);
};

const normalize = (value) =>
    String(value ?? '')
        .trim()
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toUpperCase();

const getDepartmentId = (user) => {
  const value =
      user?.departementId ??
      user?.departmentId ??
      user?.departement?.departementId ??
      user?.departement?.id ??
      user?.department?.departmentId ??
      user?.department?.id;

  const id = Number(value);
  return Number.isInteger(id) && id > 0 ? id : null;
};

const getRoleId = (user) => {
  const value =
      user?.roleId ??
      user?.role?.roleId ??
      user?.role?.id;

  const id = Number(value);
  return Number.isInteger(id) && id > 0 ? id : null;
};

const getRoleName = (user) =>
    normalize(
        typeof user?.role === 'object'
            ? user?.role?.nom ?? user?.role?.name
            : user?.role ?? user?.roleName
    );

const getStatusId = (dossier) => {
  const value =
      dossier?.document?.statutId ??
      dossier?.document?.statusId ??
      dossier?.statutId ??
      dossier?.statusId;

  const status = Number(value);
  return Number.isFinite(status) ? status : 0;
};

const getDossierWorkflowStatus = (dossier) =>
    normalize(dossier?.statut ?? dossier?.status);

const getCurrentDepartmentId = (dossier) => {
  const value =
      dossier?.departementActuelId ??
      dossier?.departmentActuelId ??
      dossier?.departementActuel?.departementId ??
      dossier?.departementActuel?.id ??
      dossier?.departmentActuel?.departmentId ??
      dossier?.departmentActuel?.id;

  const id = Number(value);
  return Number.isInteger(id) && id > 0 ? id : null;
};

// =====================================================
// IDENTIFICATION
// =====================================================

export const isAdmin = (user) => {
  if (!user) return false;

  return (
      getRoleName(user) === normalize(ROLES.ADMIN) ||
      sameId(getRoleId(user), ROLE_IDS.ADMIN)
  );
};

export const isReception = (user) => {
  if (!user || isAdmin(user)) return false;

  return (
      sameId(getDepartmentId(user), DEPT_IDS.RECEPTION) ||
      normalize(user?.departementName) === 'RECEPTION' ||
      normalize(user?.departmentName) === 'RECEPTION' ||
      normalize(
          typeof user?.department === 'string' ? user.department : ''
      ) === 'RECEPTION'
  );
};

export const isFinance = (user) => {
  if (!user || isAdmin(user)) return false;

  return (
      getRoleName(user) === normalize(ROLES.FINANCE) ||
      sameId(getRoleId(user), ROLE_IDS.FINANCE) ||
      sameId(getDepartmentId(user), DEPT_IDS.FINANCE)
  );
};

// =====================================================
// FONCTIONS FINANCE
// =====================================================

export const isFinanceController = (user) => {
  if (!user || isAdmin(user)) return false;

  return (
      isFinance(user) &&
      sameId(getRoleId(user), ROLE_IDS.FINANCE) &&
      sameId(getDepartmentId(user), DEPT_IDS.FINANCE) &&
      normalize(user?.fonctionFinance) ===
      normalize(FINANCE_FUNCTIONS.CONTROLLER)
  );
};

export const isFinancePaymentOfficer = (user) => {
  if (!user || isAdmin(user)) return false;

  return (
      isFinance(user) &&
      sameId(getRoleId(user), ROLE_IDS.FINANCE) &&
      sameId(getDepartmentId(user), DEPT_IDS.FINANCE) &&
      normalize(user?.fonctionFinance) ===
      normalize(FINANCE_FUNCTIONS.PAYMENT_OFFICER)
  );
};

// =====================================================
// RESPONSABILITE DEPARTEMENTALE
// =====================================================

export const isDepartmentResponsible = (user, dossier) => {
  if (!user || !dossier || isAdmin(user) || isReception(user)) {
    return false;
  }

  const userDepartmentId = getDepartmentId(user);
  const currentDepartmentId = getCurrentDepartmentId(dossier);

  if (userDepartmentId === null || currentDepartmentId === null) {
    return false;
  }

  return sameId(userDepartmentId, currentDepartmentId);
};

// =====================================================
// CONSULTATION
// =====================================================

export const canViewWorkflowTracking = (user) => {
  if (!user || isReception(user)) return false;
  return true;
};

export const canViewAllDossiers = (user) => isAdmin(user);

export const canCreateDossier = (user) => isReception(user);

// =====================================================
// SIGNATURE
// La signature est celle de l'utilisateur qui valide.
// =====================================================

export const canUploadSignature = (user, dossier = null) => {
  if (!user || !dossier || isAdmin(user) || isReception(user)) {
    return false;
  }

  return getAvailableDecisions(user, dossier).some(
      (decision) =>
          decision.id === 'VALIDER' &&
          decision.usesBackendSignature === true
  );
};

// =====================================================
// JUSTIFICATIFS PDF
// =====================================================

export const canUploadJustificatif = (user, dossier = null) => {
  if (!user || isAdmin(user) || isReception(user)) {
    return false;
  }

  const isAllowedDepartment = sameId(
      getDepartmentId(user),
      DEPT_IDS.SERVICES_GENERAUX
  );

  const isAllowedRole = [
    ROLE_IDS.RESPONSABLE_SERVICE,
    ROLE_IDS.EMPLOYE,
  ].some((roleId) => sameId(getRoleId(user), roleId));

  if (!isAllowedDepartment || !isAllowedRole) {
    return false;
  }

  if (dossier) {
    return isDepartmentResponsible(user, dossier);
  }

  return true;
};

// =====================================================
// PAIEMENT
// Aucun paiement direct dans le workflow actuel.
// =====================================================

export const canProcessPayment = () => false;

// =====================================================
// DECISIONS METIER
// =====================================================

export const getAvailableDecisions = (user, dossier) => {
  if (!user || !dossier) return [];

  // Admin : lecture seule.
  if (isAdmin(user)) return [];

  // Réception : création et transmission uniquement.
  if (isReception(user)) return [];

  const statutId = getStatusId(dossier);
  const dossierStatus = getDossierWorkflowStatus(dossier);

  // ===================================================
  // FINANCE
  // ===================================================

  if (isFinance(user)) {
    if (
        !sameId(getRoleId(user), ROLE_IDS.FINANCE) ||
        !sameId(getDepartmentId(user), DEPT_IDS.FINANCE) ||
        !sameId(getCurrentDepartmentId(dossier), DEPT_IDS.FINANCE)
    ) {
      return [];
    }

    // -----------------------------------------------
    // CONTROLLER
    // -----------------------------------------------

    if (isFinanceController(user)) {
      if (statutId !== 26) return [];

      return [
        {
          id: 'VALIDER',
          label: 'Valider le contrôle financier',
          variant: 'success',
          usesBackendSignature: true,
          requiresSignature: true,
          description:
              'Le Controller valide la facture avec sa propre signature. Elle passe ensuite au responsable de paiement.',
        },
        {
          id: 'REJETER',
          label: 'Retourner pour correction',
          variant: 'danger',
          requiresJustification: true,
          description:
              'La facture est retournée à son département d’origine pour correction.',
        },
      ];
    }

    // -----------------------------------------------
    // RESPONSABLE DE PAIEMENT (SM)
    // -----------------------------------------------

    if (isFinancePaymentOfficer(user)) {
      // Le Controller a déjà validé (document 23) et la validation finale
      // du Responsable paiement n'est pas encore faite.
      // Le backend écrit le statut dossier « VALIDE » à la validation du
      // Controller (valeur historique « VALIDE_CONTROLLER » acceptée aussi).
      if (
          statutId === 23 &&
          dossierStatus !== 'EN_ATTENTE_ARCHIVAGE' &&
          dossierStatus !== 'ARCHIVE'
      ) {
        return [
          {
            id: 'VALIDER',
            label: 'Valider définitivement',
            variant: 'success',
            usesBackendSignature: true,
            requiresSignature: true,
            description:
                'Le responsable de paiement valide définitivement la facture avec sa propre signature.',
          },
          {
            id: 'REJETER',
            label: 'Retourner au Controller',
            variant: 'danger',
            requiresJustification: true,
            description:
                'La facture retourne au Controller pour un nouveau contrôle.',
          },
        ];
      }

      // Validation finale terminée : archivage.
      if (
          statutId === 23 &&
          dossierStatus === 'EN_ATTENTE_ARCHIVAGE'
      ) {
        return [
          {
            id: 'ARCHIVER',
            label: 'Archiver la facture',
            variant: 'primary',
            description:
                'Archive définitivement la facture après validation finale.',
          },
        ];
      }

      return [];
    }

    return [];
  }

  // ===================================================
  // AUTRES DEPARTEMENTS
  // ===================================================

  if (!isDepartmentResponsible(user, dossier)) {
    return [];
  }

  if (statutId !== 21 && statutId !== 22 && statutId !== 25) {
    return [];
  }

  return [
    {
      id: 'VALIDER',
      label: 'Valider',
      variant: 'success',
      usesBackendSignature: true,
      requiresSignature: true,
      description:
          'Valider la facture avec la signature personnelle de l’utilisateur connecté.',
    },
    {
      id: 'REJETER',
      label: 'Rejeter',
      variant: 'danger',
      requiresJustification: true,
      description:
          'Le motif du rejet est obligatoire.',
    },
  ];
};

// =====================================================
// COMPATIBILITE
// =====================================================

export const getAvailableWorkflowActions = getAvailableDecisions;
