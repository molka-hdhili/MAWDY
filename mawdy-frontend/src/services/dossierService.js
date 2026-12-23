
import apiClient from './api';

import {
  isReception,
  isFinance,
  isAdmin,
} from '../utils/permissions';

import { DEPT_IDS, STATUS_CONFIG } from '../utils/constants';

// =====================================================
// HELPERS
// =====================================================

const unwrapResponse = (response) => {
  let data = response?.data ?? response;

  if (data && !Array.isArray(data) && Array.isArray(data.data)) {
    data = data.data;
  }

  return data;
};

const normalizeList = (response) => {
  const data = unwrapResponse(response);

  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.items)) return data.items;
  if (Array.isArray(data?.content)) return data.content;

  return [];
};

const normalizeDossier = (dossier = {}) => {
  const dossierId =
      dossier.dossierId ??
      dossier.id ??
      dossier.dossier?.dossierId ??
      dossier.dossier?.id ??
      null;

  return {
    ...dossier,
    id: dossierId,
    dossierId,

    nomDossier:
        dossier.nomDossier ??
        dossier.nom ??
        dossier.reference ??
        dossier.dossierRef ??
        '',

    description: dossier.description ?? '',

    departementOrigineId:
        dossier.departementOrigineId ??
        dossier.departementOrigine?.departementId ??
        dossier.departementOrigine?.id ??
        null,

    departementActuelId:
        dossier.departementActuelId ??
        dossier.departementActuel?.departementId ??
        dossier.departementActuel?.id ??
        null,

    nomDepartementActuel:
        dossier.nomDepartementActuel ??
        (typeof dossier.departementActuel === 'string'
            ? dossier.departementActuel
            : null) ??
        dossier.departementActuel?.nomDepartement ??
        dossier.departementActuel?.nom ??
        '',

    creePar:
        dossier.creePar ??
        dossier.utilisateurCreateurId ??
        dossier.createur?.utilisateurId ??
        dossier.utilisateurCreateur?.utilisateurId ??
        null,

    dateCreation:
        dossier.dateCreation ??
        dossier.dateArrivee ??
        null,

    dateArrivee: dossier.dateArrivee ?? dossier.dateCreation ?? null,
    dateEntreeDepartement: dossier.dateEntreeDepartement ?? null,
    statutId: dossier.statutId ?? null,
    documentId: dossier.documentId ?? null,
    numeroFacture: dossier.numeroFacture ?? null,
    fournisseur: dossier.fournisseur ?? null,
    montant: dossier.montant ?? null,
    devise: dossier.devise ?? 'TND',
    dateFacture: dossier.dateFacture ?? null,
    priseEnChargePar: dossier.priseEnChargePar ?? null,
    nomPriseEnChargePar: dossier.nomPriseEnChargePar ?? null,
    datePriseEnCharge: dossier.datePriseEnCharge ?? null,
    departementEmetteurId: dossier.departementEmetteurId ?? null,
    departementEmetteur: dossier.departementEmetteur ?? null,
    derniereAction: dossier.derniereAction ?? null,
    derniereActionDetails: dossier.derniereActionDetails ?? null,
    derniereActionDate: dossier.derniereActionDate ?? null,
    dernierActeurNom: dossier.dernierActeurNom ?? null,

    typeRelation: dossier.typeRelation ?? null,
    statut: dossier.statut ?? dossier.status ?? null,
  };
};

const normalizeDocument = (document = {}) => ({
  ...document,

  documentId:
      document.documentId ??
      document.id ??
      null,

  dossierId:
      document.dossierId ??
      document.dossier?.dossierId ??
      document.dossier?.id ??
      null,

  montant: Number(document.montant ?? 0),
  devise: document.devise ?? 'TND',
});

const getErrorMessage = (
    error,
    fallback = 'Une erreur est survenue.'
) => {
  const responseData = error?.response?.data;

  return (
      responseData?.message ||
      responseData?.error ||
      responseData?.detail ||
      error?.message ||
      fallback
  );
};

// =====================================================
// NORMALISATION DEPARTEMENT DESTINATAIRE
// =====================================================

const DESTINATION_DEPARTMENTS = {
  juridique: 1,
  'services generaux': 2,
  operations: 3,
  remorquage: 4,
  finance: 6,
};

const normalizeDepartmentName = (value) =>
    String(value ?? '')
        .trim()
        .toLowerCase()
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '');

const normalizeDestinationDepartment = (formData) => {
  const value =
      formData?.destinationDepartmentId ??
      formData?.destinationDepartementId ??
      formData?.destinationDeptId ??
      formData?.targetDepartmentId ??
      formData?.destinationDepartment ??
      formData?.destination ??
      formData?.departementId;

  if (value === null || value === undefined || value === '') {
    return null;
  }

  const numericValue = Number(value);

  if (
      Number.isInteger(numericValue) &&
      [1, 2, 3, 4, 6].includes(numericValue)
  ) {
    return numericValue;
  }

  const normalizedName = normalizeDepartmentName(value);

  return DESTINATION_DEPARTMENTS[normalizedName] ?? null;
};

// =====================================================
// SERVICE DOSSIER
// =====================================================

export const dossierService = {

  // ===================================================
  // RECUPERER LES DOSSIERS
  // ===================================================

  async getDossiers(currentUser, filters = {}) {
    if (!currentUser) {
      throw new Error('Utilisateur non authentifié.');
    }

    try {
      const response = await apiClient.get('/dossiers');

      const dossiers = normalizeList(response)
          .map(normalizeDossier)
          .filter((dossier) => dossier.dossierId !== null);

      const enriched = dossiers.map((dossier) => {
        if (dossier.documentId) {
          const doc = normalizeDocument({
            documentId: dossier.documentId,
            dossierId: dossier.dossierId,
            numeroFacture: dossier.numeroFacture,
            fournisseur: dossier.fournisseur,
            montant: dossier.montant,
            devise: dossier.devise,
            dateFacture: dossier.dateFacture,
            dateArrivee: dossier.dateArrivee,
            dateEntreeDepartement: dossier.dateEntreeDepartement,
            statutId: dossier.statutId,
            priseEnChargePar: dossier.priseEnChargePar,
            nomPriseEnChargePar: dossier.nomPriseEnChargePar,
            datePriseEnCharge: dossier.datePriseEnCharge,
            departementActuelId: dossier.departementActuelId,
          });
          return {
            ...dossier,
            document: doc,
            documents: [doc],
          };
        }
        return {
          ...dossier,
          document: null,
          documents: [],
        };
      });

      return this.filterByRole(enriched, currentUser, filters);
    } catch (error) {
      throw new Error(
          getErrorMessage(error, 'Impossible de récupérer les dossiers.')
      );
    }
  },

  // ===================================================
  // FILTRAGE SELON LE ROLE
  // ===================================================

  filterByRole(dossiers, user, filters = {}) {
    if (!user) return [];

    let result = [...dossiers];

    if (isAdmin(user)) {
      result = [...dossiers];
    } else if (isReception(user)) {
      result = [...dossiers];
    } else if (isFinance(user)) {
      result = result.filter(
          (dossier) =>
              Number(dossier.departementActuelId) ===
              Number(DEPT_IDS.FINANCE)
      );
    } else {
      result = result.filter(
          (dossier) =>
              Number(dossier.departementActuelId) ===
              Number(user.departementId ?? user.departmentId)
      );
    }

    if (filters.search?.trim()) {
      const query = filters.search.trim().toLowerCase();

      result = result.filter((dossier) => {
        const document = dossier.document;

        return (
            dossier.nomDossier?.toLowerCase().includes(query) ||
            dossier.description?.toLowerCase().includes(query) ||
            document?.numeroFacture?.toLowerCase().includes(query) ||
            document?.fournisseur?.toLowerCase().includes(query)
        );
      });
    }

    if (filters.status && filters.status !== 'ALL') {
      result = result.filter((dossier) => {
        const status =
            dossier.statutId ??
            dossier.document?.statutId ??
            dossier.statut;

        const selected = String(filters.status).toUpperCase();

        return (
            String(status).toUpperCase() === selected ||
            STATUS_CONFIG[filters.status]?.code ===
            String(status).toUpperCase()
        );
      });
    }

    if (filters.departmentId) {
      result = result.filter(
          (dossier) =>
              Number(dossier.departementActuelId) ===
              Number(filters.departmentId)
      );
    }

    return result;
  },

  // ===================================================
  // DOSSIERS TRANSMIS (TOUS DEPARTEMENTS)
  // ===================================================

  async getTransmittedDossiers(currentUser) {
    if (!currentUser) {
      throw new Error('Utilisateur non authentifié.');
    }

    const response = await apiClient.get('/dossiers/transmis');
    return normalizeList(response).map(normalizeDossier);
  },

  // ===================================================
  // FACTURES TRAITEES PAR L'EMPLOYE CONNECTE
  // ===================================================

  async getProcessedInvoices(currentUser) {
    if (!currentUser) {
      throw new Error('Utilisateur non authentifié.');
    }

    const response = await apiClient.get('/dossiers/traites');
    return normalizeList(response);
  },

  // ===================================================
  // DOSSIERS TRANSMIS PAR LA RECEPTION
  // ===================================================

  async getTransmittedByReception(currentUser) {
    if (!isReception(currentUser)) {
      throw new Error(
          'Cette consultation est réservée au département Réception.'
      );
    }

    const response = await apiClient.get('/dossiers/transmis-reception');

    const dossiers = normalizeList(response).map(normalizeDossier);

    return Promise.all(
        dossiers.map(async (dossier) => {
          try {
            const docs = normalizeList(
                await apiClient.get(
                    `/documents/dossier/${dossier.dossierId}`
                )
            ).map(normalizeDocument);

            return {
              ...dossier,
              document: docs[0] ?? null,
              documents: docs,
            };
          } catch (error) {
            if ([403, 404].includes(error?.response?.status)) {
              return {
                ...dossier,
                document: null,
                documents: [],
              };
            }

            throw error;
          }
        })
    );
  },

  // ===================================================
  // RECUPERER UN DOSSIER PAR ID
  // ===================================================

  async getDossierById(dossierId, currentUser) {
    if (!dossierId) {
      throw new Error('Identifiant du dossier manquant.');
    }

    if (!currentUser) {
      throw new Error('Utilisateur non authentifié.');
    }

    const dossierResponse = await apiClient.get(
        `/dossiers/${dossierId}`
    );

    const dossier = normalizeDossier(
        unwrapResponse(dossierResponse)
    );

    if (!dossier.dossierId) {
      throw new Error('Dossier introuvable ou accès non autorisé.');
    }

    const documentsResponse = await apiClient.get(
        `/documents/dossier/${dossierId}`
    );

    const documents = normalizeList(documentsResponse)
        .map(normalizeDocument);

    return {
      ...dossier,
      document: documents[0] ?? null,
      documents,
    };
  },

  // ===================================================
  // CREATION DOSSIER
  // ===================================================

  async createDossier(formData, file) {
    return this.createAndSubmitDossier(formData, file);
  },

  // ===================================================
  // CREATION ET TRANSMISSION
  // ===================================================

  async createAndSubmitDossier(formData, file) {
    if (!formData) {
      throw new Error('Les informations du dossier sont obligatoires.');
    }

    const dossierReference = String(formData.dossierRef ?? '')
        .trim()
        .toUpperCase();

    const description = String(formData.description ?? '').trim();

    if (!dossierReference || !description) {
      throw new Error(
          'La référence et la description du dossier sont obligatoires.'
      );
    }

    if (!file) {
      throw new Error('Le fichier PDF obligatoire est manquant.');
    }

    const isPdf =
        file.type === 'application/pdf' ||
        file.name?.toLowerCase().endsWith('.pdf');

    if (!isPdf) {
      throw new Error('Seuls les fichiers PDF sont acceptés.');
    }

    if (file.size > 15 * 1024 * 1024) {
      throw new Error('Le fichier ne doit pas dépasser 15 Mo.');
    }

    if (!formData.supplier?.trim()) {
      throw new Error('Le nom du fournisseur est obligatoire.');
    }

    if (!formData.invoiceNumber?.trim()) {
      throw new Error('Le numéro de facture est obligatoire.');
    }

    if (
        !Number.isFinite(Number(formData.amount)) ||
        Number(formData.amount) <= 0
    ) {
      throw new Error(
          'Le montant de la facture doit être supérieur à zéro.'
      );
    }

    try {
      const dossierResponse = await apiClient.post('/dossiers', {
        nomDossier: dossierReference,
        description,
      });

      const newDossier = unwrapResponse(dossierResponse);

      const dossierId =
          newDossier?.dossierId ??
          newDossier?.id;

      if (!dossierId) {
        throw new Error(
            'Le backend n’a pas retourné l’identifiant du dossier.'
        );
      }

      const documentResponse = await apiClient.post('/documents', {
        referenceDocument: `DOC-${dossierReference}`,
        typeDocument: 'FACTURE',
        objet: description,
        fournisseur: formData.supplier.trim(),
        numeroFacture: formData.invoiceNumber.trim().toUpperCase(),
        montant: Number(formData.amount),
        devise: 'TND',
        ...(formData.invoiceDate ? { dateFacture: formData.invoiceDate } : {}),
        dossierId,
      });

      const document = unwrapResponse(documentResponse);

      const documentId =
          document?.documentId ??
          document?.id;

      if (!documentId) {
        throw new Error(
            'Le backend n’a pas retourné l’identifiant du document.'
        );
      }

      const fileData = new FormData();
      fileData.append('fichier', file);

      await apiClient.post(
          `/documents/${documentId}/pieces-jointes/pdf`,
          fileData
      );

      // Le dossier reste à Réception : le département destinataire est
      // choisi ensuite, avec signature, sur la page de détail du dossier.

      const normalizedDossier = normalizeDossier(newDossier);
      const normalizedDocument = normalizeDocument(document);

      return {
        ...normalizedDossier,
        id: dossierId,
        dossierId,
        reference:
            normalizedDossier.nomDossier || dossierReference,
        document: normalizedDocument,
        documents: [normalizedDocument],
      };
    } catch (error) {
      console.error('Erreur createAndSubmitDossier :', error);

      throw new Error(
          getErrorMessage(
              error,
              'Impossible de créer et transmettre le dossier.'
          )
      );
    }
  },

  // ===================================================
  // ENREGISTRER UNE DECISION
  // ===================================================

  async submitDecision(
      dossierId,
      documentId,
      action,
      payload = {},
      signatureFile = null,
      signatureAlreadyUploaded = false
  ) {
    if (!dossierId || !documentId) {
      throw new Error('Dossier ou document introuvable.');
    }

    const normalizedAction = String(action || '')
        .trim()
        .toUpperCase();

    const allowedActions = [
      'VALIDER',
      'REJETER',
      'ARCHIVER',
    ];

    if (!allowedActions.includes(normalizedAction)) {
      throw new Error('Action non autorisée.');
    }

    const justification =
        payload.justification?.trim() || null;

    const destinationDepartementId =
        payload.destinationDepartementId
            ? Number(payload.destinationDepartementId)
            : null;

    if (
        normalizedAction === 'REJETER' &&
        !justification
    ) {
      throw new Error(
          'La justification du rejet est obligatoire.'
      );
    }

    if (
        normalizedAction === 'VALIDER' &&
        !signatureFile &&
        !signatureAlreadyUploaded
    ) {
      throw new Error(
          'Une signature JPEG est obligatoire avant la validation.'
      );
    }

    if (
        normalizedAction !== 'VALIDER' &&
        (signatureFile || signatureAlreadyUploaded)
    ) {
      throw new Error(
          'Une signature ne doit être fournie que lors d’une validation.'
      );
    }

    try {
      if (
          normalizedAction === 'VALIDER' &&
          signatureFile
      ) {
        const isJpeg =
            (
                signatureFile.type === 'image/jpeg' ||
                !signatureFile.type
            ) &&
            /\.(jpe?g)$/i.test(signatureFile.name || '');

        if (!isJpeg) {
          throw new Error(
              'La signature doit être une image JPEG.'
          );
        }

        const signatureData = new FormData();
        signatureData.append('fichier', signatureFile);

        await apiClient.post(
            `/documents/${documentId}/pieces-jointes/signature`,
            signatureData
        );
      }

      // L'archivage utilise le même endpoint uniquement
      // si le backend accepte explicitement l'action ARCHIVER.
      const response = await apiClient.post(
          `/documents/${documentId}/decision`,
          {
            action: normalizedAction,
            justification:
                normalizedAction === 'REJETER'
                    ? justification
                    : null,
            destinationDepartementId:
                normalizedAction === 'VALIDER'
                    ? destinationDepartementId
                    : null,
          }
      );

      return unwrapResponse(response);
    } catch (error) {
      throw new Error(
          getErrorMessage(
              error,
              'Impossible d’enregistrer la décision.'
          )
      );
    }
  },

  // ===================================================
  // NOM DEPARTEMENT
  // ===================================================

  getDeptNameById(deptId) {
    const departments = {
      1: 'Juridique',
      2: 'Services généraux',
      3: 'Operations',
      4: 'Remorquage',
      5: 'IT',
      6: 'Finance',
      7: 'RH',
      8: 'Commercial',
      15: 'Reception',
    };

    return (
        departments[Number(deptId)] ||
        `Département #${deptId}`
    );
  },
};

export default dossierService;
