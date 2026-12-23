
import apiClient from './api';

const DEPARTEMENTS = {
  'JURIDIQUE': 1,
  'SERVICES GENERAUX': 2,
  'SERVICES GÉNÉRAUX': 2,
  'OPERATIONS': 3,
  'OPÉRATIONS': 3,
  'REMORQUAGE': 4,
  'IT': 5,
  'FINANCE': 6,
  'RH': 7,
  'COMMERCE': 8,
  'COMMERCIAL': 8,
  'RECEPTION': 15,
  'RÉCEPTION': 15,
};

const getResponseData = (response) => response?.data ?? response;

const normalizeDepartmentId = (department) => {
  if (department === null || department === undefined) {
    return null;
  }

  const numericId = Number(department);

  if (Number.isInteger(numericId) && numericId > 0) {
    return numericId;
  }

  const normalizedName = String(department)
      .trim()
      .toUpperCase();

  return DEPARTEMENTS[normalizedName] ?? null;
};

const getDocumentId = async (dossierId) => {
  const response = await apiClient.get(
      `/documents/dossier/${dossierId}`
  );

  const documents = getResponseData(response);

  if (!Array.isArray(documents) || documents.length === 0) {
    throw new Error(
        'Aucun document métier trouvé pour ce dossier.'
    );
  }

  if (documents.length > 1) {
    throw new Error(
        'Plusieurs documents sont associés à ce dossier. Le document doit être identifié précisément.'
    );
  }

  const documentId =
      documents[0].documentId ?? documents[0].id;

  if (!documentId) {
    throw new Error(
        'Identifiant du document introuvable dans la réponse du backend.'
    );
  }

  return documentId;
};

export const workflowService = {

  /**
   * Exécute une transmission ou une décision métier.
   *
   * Actions disponibles :
   * TRANSMIT       : transmission initiale depuis Reception.
   * VALIDATE       : décision VALIDER.
   * REJECT         : décision REJETER.
   * TRANSMIT_FINANCE : validation avec destination Finance.
   *
   * Les autorisations définitives sont contrôlées par le backend.
   */
  async executeTransition(
      dossierId,
      actionPayload = {},
      currentUser
  ) {
    if (!dossierId) {
      throw new Error('Identifiant du dossier manquant.');
    }

    if (!currentUser) {
      throw new Error('Utilisateur non authentifié.');
    }

    const actionId = String(
        actionPayload.actionId ?? ''
    ).trim().toUpperCase();

    const justification =
        actionPayload.justification?.trim() ?? '';

    const destination = normalizeDepartmentId(
        actionPayload.destinationDepartmentId ??
        actionPayload.destinationDepartementId ??
        actionPayload.targetDepartmentId ??
        actionPayload.targetDepartment
    );

    /*
     * 1. Transmission initiale depuis Reception.
     */
    if (actionId === 'TRANSMIT') {
      if (!destination) {
        throw new Error(
            'Le département de destination est obligatoire.'
        );
      }

      const response = await apiClient.post(
          `/dossiers/${dossierId}/transmettre`,
          null,
          {
            params: {
              departementId: destination,
            },
          }
      );

      return getResponseData(response);
    }

    /*
     * 2. Identification de la décision métier.
     */
    let action;

    if (
        actionId === 'VALIDATE' ||
        actionId === 'VALIDER'
    ) {
      action = 'VALIDER';
    } else if (
        actionId === 'REJECT' ||
        actionId === 'REJETER'
    ) {
      action = 'REJETER';
    } else if (actionId === 'TRANSMIT_FINANCE') {
      action = 'VALIDER';
    } else {
      throw new Error(
          `Action non prise en charge par le backend : ${actionId || 'vide'}.`
      );
    }

    /*
     * 3. Vérification des données obligatoires.
     */
    if (action === 'REJETER' && !justification) {
      throw new Error(
          'Une justification est obligatoire pour rejeter un document.'
      );
    }

    if (
        actionId === 'TRANSMIT_FINANCE' &&
        destination === null
    ) {
      // La destination Finance est définie par défaut
      // pour cette action spécifique.
    }

    const destinationDepartementId =
        actionId === 'TRANSMIT_FINANCE'
            ? 6
            : destination;

    /*
     * 4. Récupération du document associé au dossier.
     */
    const documentId = await getDocumentId(dossierId);

    /*
     * 5. Appel du véritable endpoint de décision.
     *
     * Le backend récupère lui-même l'utilisateur connecté.
     * Ne pas envoyer utilisateurId depuis le frontend.
     */
    const response = await apiClient.post(
        `/documents/${documentId}/decision`,
        {
          action,
          justification,
          destinationDepartementId,
        }
    );

    return getResponseData(response);
  },

  async libererPriseEnCharge(dossierId) {
    const documentId = await getDocumentId(dossierId);
    const response = await apiClient.post(`/documents/${documentId}/liberer`);
    return getResponseData(response);
  },

  async prendreEnCharge(dossierId) {
    const documentId = await getDocumentId(dossierId);
    const response = await apiClient.post(`/documents/${documentId}/prendre-en-charge`);
    return getResponseData(response);
  },

  /**
   * Récupère l'historique d'un document.
   */
  async getDocumentHistory(documentId) {
    if (!documentId) {
      throw new Error('Identifiant du document manquant.');
    }

    const response = await apiClient.get(
        `/historique/document/${documentId}`
    );

    return getResponseData(response);
  },

  /**
   * Récupère l'historique des transmissions d'un dossier.
   */
  async getDossierTransmissionHistory(dossierId) {
    if (!dossierId) {
      throw new Error('Identifiant du dossier manquant.');
    }

    const response = await apiClient.get(
        `/transmissions/dossier/${dossierId}`
    );

    return getResponseData(response);
  },

  /**
   * Récupère le journal d'audit global paginé et filtré depuis Oracle.
   * Les autorisations par département/rôle sont appliquées par le backend.
   */
  async getGlobalHistory(filters = {}) {
    const params = {};

    if (filters.search?.trim()) {
      params.search = filters.search.trim();
    }
    if (filters.action && filters.action !== 'ALL') {
      params.action = filters.action;
    }
    if (filters.utilisateurId && filters.utilisateurId !== 'ALL') {
      params.utilisateurId = filters.utilisateurId;
    }
    if (filters.serviceId && filters.serviceId !== 'ALL') {
      params.serviceId = filters.serviceId;
    }
    if (filters.dateFrom) {
      params.dateFrom = filters.dateFrom;
    }
    if (filters.dateTo) {
      params.dateTo = filters.dateTo;
    }
    if (filters.page) {
      params.page = filters.page;
    }
    if (filters.size) {
      params.size = filters.size;
    }

    const response = await apiClient.get('/historique', { params });
    return getResponseData(response);
  },

  /**
   * Récupère le résumé chiffré des activités récentes pour le Dashboard.
   */
  async getHistorySummary() {
    const response = await apiClient.get('/historique/summary');
    return getResponseData(response);
  },
};

export default workflowService;
