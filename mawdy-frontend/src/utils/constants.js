
/*
 * MAWDY - Constantes métier
 * Référentiels Oracle Database
 */

// =====================================================
// ROLES
// =====================================================

export const ROLES = {
  ADMIN: 'ADMIN',
  RESPONSABLE_SERVICE: 'RESPONSABLE_SERVICE',
  EMPLOYE: 'EMPLOYE',
  FINANCE: 'FINANCE',
};

export const ROLE_IDS = {
  ADMIN: 1,
  RESPONSABLE_SERVICE: 2,
  EMPLOYE: 3,
  FINANCE: 4,
};

export const ROLE_LABELS = {
  ADMIN: 'Administrateur',
  RESPONSABLE_SERVICE: 'Responsable de Service',
  EMPLOYE: 'Employé',
  FINANCE: 'Gestionnaire Finance',
};

// =====================================================
// FONCTIONS FINANCE
// =====================================================

export const FINANCE_FUNCTIONS = {
  CONTROLLER: 'CONTROLLER',
  PAYMENT_OFFICER: 'PAYMENT_OFFICER',
};

export const FINANCE_FUNCTION_LABELS = {
  CONTROLLER: 'Finance Controller',
  PAYMENT_OFFICER: 'Responsable paiement',
};

// =====================================================
// DEPARTEMENTS ORACLE
// =====================================================

export const DEPARTEMENTS = [
  { id: 1, nom: 'Juridique', actif: 1 },
  { id: 2, nom: 'Services generaux', actif: 1 },
  { id: 3, nom: 'Operations', actif: 1 },
  { id: 4, nom: 'Remorquage', actif: 1 },
  { id: 5, nom: 'IT', actif: 1 },
  { id: 6, nom: 'Finance', actif: 1 },
  { id: 7, nom: 'RH', actif: 1 },
  { id: 8, nom: 'Commerce', actif: 1 },
  { id: 15, nom: 'Reception', actif: 1 },
];

// Compatibilité avec les anciens composants.
export const DEPARTMENTS = DEPARTEMENTS.map(
    (departement) => departement.nom
);

// Identifiants des départements.
export const DEPT_IDS = {
  JURIDIQUE: 1,
  SERVICES_GENERAUX: 2,
  OPERATIONS: 3,
  REMORQUAGE: 4,
  IT: 5,
  FINANCE: 6,
  RH: 7,
  COMMERCE: 8,
  RECEPTION: 15,
};

// =====================================================
// DEPARTEMENTS AUTORISES POUR RECEPTION
// =====================================================

export const RECEPTION_TARGET_DEPTS = [
  { id: 2, nom: 'Services generaux' },
  { id: 3, nom: 'Operations' },
  { id: 4, nom: 'Remorquage' },
  { id: 1, nom: 'Juridique' },
];

// =====================================================
// STATUTS ORACLE - DOCUMENT
// =====================================================

export const WORKFLOW_STATUS_IDS = {
  RECU: 1,
  EN_COURS: 21,
  EN_ATTENTE_VALIDATION: 22,
  VALIDE: 23,
  REJETE: 24,
  RETOUR_CORRECTION: 25,
  TRANSMIS_FINANCE: 26,
  PAYE: 27, // Ancien statut, conservé pour compatibilité.
  ARCHIVE: 28,
};

// Compatibilité avec les anciens composants.
export const WORKFLOW_STATUS = WORKFLOW_STATUS_IDS;

// =====================================================
// CONFIGURATION DES STATUTS DOCUMENT
// =====================================================

export const STATUS_CONFIG = {
  1: {
    code: 'RECU',
    label: 'Document reçu',
    variant: 'blue',
    color: '#2563EB',
    bgColor: '#EFF6FF',
    borderColor: '#BFDBFE',
  },

  21: {
    code: 'EN_COURS',
    label: 'Pris en charge',
    variant: 'warning',
    color: '#D97706',
    bgColor: '#FEF3C7',
    borderColor: '#FDE68A',
  },

  22: {
    code: 'EN_ATTENTE_VALIDATION',
    label: 'En attente de validation',
    variant: 'purple',
    color: '#7C3AED',
    bgColor: '#F5F3FF',
    borderColor: '#DDD6FE',
  },

  23: {
    code: 'VALIDE',
    label: 'Validé par le Controller',
    description:
        'Le document est validé par le Finance Controller. Le Responsable paiement doit encore intervenir.',
    variant: 'emerald',
    color: '#059669',
    bgColor: '#ECFDF5',
    borderColor: '#A7F3D0',
  },

  24: {
    code: 'REJETE',
    label: 'Document rejeté',
    variant: 'danger',
    color: '#DC2626',
    bgColor: '#FEF2F2',
    borderColor: '#FECACA',
  },

  25: {
    code: 'RETOUR_CORRECTION',
    label: 'Retourné pour correction',
    variant: 'orange',
    color: '#EA580C',
    bgColor: '#FFF7ED',
    borderColor: '#FED7AA',
  },

  26: {
    code: 'TRANSMIS_FINANCE',
    label: 'Transmis au département Finance',
    variant: 'cyan',
    color: '#0891B2',
    bgColor: '#ECFEFF',
    borderColor: '#A5F3FC',
  },

  27: {
    code: 'PAYE',
    label: 'Ancien statut de paiement',
    variant: 'success',
    color: '#16A34A',
    bgColor: '#F0FDF4',
    borderColor: '#BBF7D0',
  },

  28: {
    code: 'ARCHIVE',
    label: 'Document archivé',
    variant: 'neutral',
    color: '#475569',
    bgColor: '#F1F5F9',
    borderColor: '#CBD5E1',
  },
};

// =====================================================
// STATUTS DU WORKFLOW DOSSIER
// Ces valeurs sont des chaînes, pas des IDs Oracle.
// =====================================================

export const DOSSIER_WORKFLOW_STATUS = {
  EN_COURS: 'EN_COURS',
  VALIDE_CONTROLLER: 'VALIDE_CONTROLLER',
  EN_ATTENTE_ARCHIVAGE: 'EN_ATTENTE_ARCHIVAGE',
  ARCHIVE: 'ARCHIVE',
};

// =====================================================
// ACTIONS DU WORKFLOW
// =====================================================

export const WORKFLOW_ACTIONS = {
  VALIDER: 'VALIDER',
  REJETER: 'REJETER',
  TRANSMETTRE: 'TRANSMETTRE',
  ARCHIVER: 'ARCHIVER',
};

// Le paiement n'est plus une action du workflow.
export const DISABLED_WORKFLOW_ACTIONS = ['PAYER'];

// =====================================================
// FORMATS DE FICHIERS
// =====================================================

export const FILE_TYPES = {
  PDF: 'application/pdf',
  SIGNATURE_JPEG: 'image/jpeg',
};

// =====================================================
// CONFIGURATION DES FICHIERS
// =====================================================

export const FILE_CONFIG = {
  MAX_SIZE_MB: 15,
  MAX_SIZE_BYTES: 15 * 1024 * 1024,
  ALLOWED_DOCUMENT_TYPES: ['application/pdf'],
};

// =====================================================
// CATEGORIES DES DOCUMENTS
// =====================================================

// Tableau conservé pour la compatibilité avec les composants
// qui utilisent DOCUMENT_CATEGORIES.map(...).

export const DOCUMENT_CATEGORIES = [
  { value: 'FACTURE', label: 'Facture' },
  { value: 'BON_COMMANDE', label: 'Bon de commande' },
  { value: 'DEVIS', label: 'Devis' },
  { value: 'JUSTIFICATIF', label: 'Justificatif' },
  { value: 'AUTRE', label: 'Autre' },
];

// =====================================================
// CONFIGURATION DETAILLEE DES CATEGORIES
// =====================================================

export const DOCUMENT_CATEGORY_CONFIG = {
  FACTURE: {
    value: 'FACTURE',
    label: 'Facture',
    allowedExtensions: ['.pdf'],
    acceptMimeTypes: '.pdf,application/pdf',
    allowedMimeTypes: ['application/pdf'],
    maxSizeMB: 10,
  },

  BON_COMMANDE: {
    value: 'BON_COMMANDE',
    label: 'Bon de commande',
    allowedExtensions: ['.pdf'],
    acceptMimeTypes: '.pdf,application/pdf',
    allowedMimeTypes: ['application/pdf'],
    maxSizeMB: 10,
  },

  DEVIS: {
    value: 'DEVIS',
    label: 'Devis',
    allowedExtensions: ['.pdf'],
    acceptMimeTypes: '.pdf,application/pdf',
    allowedMimeTypes: ['application/pdf'],
    maxSizeMB: 10,
  },

  JUSTIFICATIF: {
    value: 'JUSTIFICATIF',
    label: 'Pièce justificative',
    allowedExtensions: ['.pdf'],
    acceptMimeTypes: '.pdf,application/pdf',
    allowedMimeTypes: ['application/pdf'],
    maxSizeMB: 10,
  },

  AUTRE: {
    value: 'AUTRE',
    label: 'Autre document',
    allowedExtensions: ['.pdf'],
    acceptMimeTypes: '.pdf,application/pdf',
    allowedMimeTypes: ['application/pdf'],
    maxSizeMB: 10,
  },

  SIGNATURE: {
    value: 'SIGNATURE',
    label: 'Signature documentaire',
    allowedExtensions: ['.jpg', '.jpeg'],
    acceptMimeTypes: '.jpg,.jpeg,image/jpeg',
    allowedMimeTypes: ['image/jpeg'],
    maxSizeMB: 5,
  },
};
