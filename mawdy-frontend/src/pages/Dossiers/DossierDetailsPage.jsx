
import React, {
  useCallback,
  useEffect,
  useMemo,
  useState,
} from 'react';

import { useNavigate, useParams } from 'react-router-dom';

import {
  ArrowLeft,
  FileText,
  Download,
  Eye,
  RefreshCw,
  AlertCircle,
  CheckCircle,
  Clock,
  Building2,
  User,
  Calendar,
  Banknote,
  Send,
  Shield,
  UploadCloud,
  XCircle,
} from 'lucide-react';

import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

import dossierService from '../../services/dossierService';
import documentService from '../../services/documentService';
import workflowService from '../../services/workflowService';

import Button from '../../components/common/Button';
import DossierStatusBadge from '../../components/dossiers/DossierStatusBadge';

import {
  Card,
  CardHeader,
  CardBody,
} from '../../components/common/Card';

// Départements autorisés pour la transmission initiale par la Réception.
const RECEPTION_DESTINATIONS = [
  { id: 1, name: 'Juridique' },
  { id: 2, name: 'Services généraux' },
  { id: 3, name: 'Operations' },
  { id: 4, name: 'Remorquage' },
];

// Destinations possibles pour Services généraux lors de la validation.
const VALIDATION_DESTINATIONS = [
  { id: 2, name: 'Services généraux' },
  { id: 3, name: 'Operations' },
  { id: 5, name: 'IT' },
  { id: 6, name: 'Finance' },
  { id: 7, name: 'RH' },
  { id: 8, name: 'Commerce' },
];

const STATUS_LABELS = {
  1: 'Reçu',
  21: 'En cours',
  22: 'En attente de validation',
  23: 'Validé',
  24: 'Rejeté',
  25: 'Retour pour correction',
  26: 'Transmis à Finance',
  27: 'Payé',
  28: 'Archivé',

  RECU: 'Reçu',
  EN_COURS: 'En cours',
  EN_ATTENTE_VALIDATION: 'En attente de validation',
  VALIDE: 'Validé',
  REJETE: 'Rejeté',
  RETOUR_CORRECTION: 'Retour pour correction',
  TRANSMIS_FINANCE: 'Transmis à Finance',
  PAYE: 'Payé',
  ARCHIVE: 'Archivé',
};

const normalize = (value) =>
    String(value ?? '')
        .trim()
        .toLowerCase()
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '');

const getResponseData = (response) =>
    response?.data ?? response;

// Gère les réponses API directes et les réponses imbriquées.
const getArray = (response) => {
  let data = getResponseData(response);

  for (let i = 0; i < 3 && data && !Array.isArray(data); i += 1) {
    if (Array.isArray(data.items)) return data.items;
    if (Array.isArray(data.content)) return data.content;

    if (data.data !== undefined) {
      data = data.data;
    } else {
      break;
    }
  }

  return Array.isArray(data) ? data : [];
};

const getErrorMessage = (error) => {
  if (typeof error === 'string') return error;

  return (
      error?.response?.data?.message ||
      error?.response?.data?.error ||
      error?.response?.data?.detail ||
      error?.userMessage ||
      error?.message ||
      'Une erreur est survenue. Veuillez réessayer.'
  );
};

const getUserDepartmentId = (user) =>
    Number(user?.departmentId ?? user?.departementId ?? 0);

const getUserDepartment = (user) =>
    user?.departmentName ||
    user?.departementName ||
    user?.department ||
    user?.departement ||
    '';

const getUserRole = (user) =>
    user?.roleName ||
    user?.role ||
    user?.authority ||
    '';

const isReceptionUser = (user) =>
    getUserDepartmentId(user) === 15 ||
    normalize(getUserDepartment(user)).includes('reception');

const isAdminUser = (user) =>
    Number(user?.roleId) === 1 ||
    normalize(getUserRole(user)).includes('admin');

const isServicesGenerauxUser = (user) =>
    getUserDepartmentId(user) === 2 ||
    normalize(getUserDepartment(user)).includes('services generaux');

const formatDate = (value) => {
  if (!value) return 'Non renseignée';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return date.toLocaleDateString('fr-TN', {
    day: '2-digit',
    month: 'long',
    year: 'numeric',
  });
};

const formatDateTime = (value) => {
  if (!value) return 'Non renseignée';

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return date.toLocaleString('fr-TN');
};

const formatAmount = (value, currency = 'TND') => {
  if (
      value === null ||
      value === undefined ||
      value === ''
  ) {
    return 'Non renseigné';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return 'Non renseigné';
  }

  const devise = String(currency || 'TND').trim().toUpperCase();

  try {
    return new Intl.NumberFormat('fr-TN', {
      style: 'currency',
      currency: devise,
      ...(devise === 'TND'
          ? { minimumFractionDigits: 3, maximumFractionDigits: 3 }
          : {}),
    }).format(amount);
  } catch {
    return `${amount.toLocaleString('fr-TN')} ${devise}`;
  }
};

const getStatusLabel = (status, departmentId) =>
    Number(status) === 23 && Number(departmentId) === 6
        ? 'Validé par Controller — En attente du Responsable paiement'
        : STATUS_LABELS[status] || status || 'Non renseigné';

const getDepartmentName = (id) => {
  const departments = {
    1: 'Juridique',
    2: 'Services généraux',
    3: 'Operations',
    4: 'Remorquage',
    5: 'IT',
    6: 'Finance',
    7: 'RH',
    8: 'Commerce',
    15: 'Reception',
  };

  return departments[Number(id)] || 'Non affecté';
};

const getDocumentId = (document) =>
    document?.documentId ?? document?.id ?? null;

const getAttachmentId = (attachment) =>
    attachment?.pieceJointeId ??
    attachment?.id ??
    null;

const getAttachmentName = (attachment) =>
    attachment?.nomFichier ||
    attachment?.fileName ||
    attachment?.name ||
    'Document sans nom';

const getAttachmentMime = (attachment) =>
    String(
        attachment?.typeMime ||
        attachment?.mimeType ||
        attachment?.contentType ||
        ''
    )
        .split(';')[0]
        .trim()
        .toLowerCase();

const getActionId = (action) => {
  if (typeof action === 'string') return action.toUpperCase();

  return (
      action?.actionId ||
      action?.id ||
      action?.value ||
      action?.action ||
      ''
  ).toString().toUpperCase();
};

const normalizeHistoryEntry = (entry, type) => {
  if (type === 'document') {
    const actionId = String(entry?.action || '').toUpperCase();

    const actionLabels = {
      VALIDER: 'Document validé',
      VALIDATION: 'Document validé',
      REJETER: 'Document rejeté',
      REJET: 'Document rejeté',
      TRANSMISSION: 'Transmission du document',
      MODIFICATION: 'Document modifié',
    };

    return {
      id: entry?.historiqueId,
      action:
          actionLabels[actionId] ||
          entry?.action ||
          'Action sur le document',
      date: entry?.dateAction,
      user: entry?.utilisateurId
          ? `Utilisateur #${entry.utilisateurId}`
          : '',
      details: entry?.details || '',
    };
  }

  return {
    id: entry?.transmissionId,
    action: 'Transmission du dossier',
    date: entry?.dateTransmission,
    user:
        entry?.utilisateur ||
        (entry?.utilisateurId
            ? `Utilisateur #${entry.utilisateurId}`
            : ''),
    details: entry?.commentaire || entry?.details || '',
    fromDepartment:
        entry?.departementSource ||
        (entry?.departementSourceId
            ? getDepartmentName(entry.departementSourceId)
            : ''),
    toDepartment:
        entry?.departementDestination ||
        (entry?.departementDestinationId
            ? getDepartmentName(entry.departementDestinationId)
            : ''),
  };
};

const DossierDetailsPage = () => {
  const { id } = useParams();
  const navigate = useNavigate();

  const {
    user,
    canSign,
    canAddJustificatif,
    getActionsForDossier,
  } = useAuth();

  const { showSuccess, showError } = useToast();

  const [dossier, setDossier] = useState(null);
  const [documents, setDocuments] = useState([]);
  const [history, setHistory] = useState([]);

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [pageError, setPageError] = useState('');

  // Justificatif PDF.
  const [selectedFile, setSelectedFile] = useState(null);
  const [uploading, setUploading] = useState(false);

  // Signature JPEG.
  const [decisionSignature, setDecisionSignature] = useState(null);
  const [decisionSignatureUploaded, setDecisionSignatureUploaded] =
      useState(false);
  const [signatureUploading, setSignatureUploading] = useState(false);
  const [decisionSignaturePreviewUrl, setDecisionSignaturePreviewUrl] =
      useState('');
  const [takingCharge, setTakingCharge] = useState(false);

  // Transmission indépendante : Réception uniquement.
  const [transmitting, setTransmitting] = useState(false);
  const [transmissionTarget, setTransmissionTarget] = useState('');
  // Réception : validation en cours (signature demandée avant transmission).
  const [receptionValidating, setReceptionValidating] = useState(false);

  // Décision métier.
  const [selectedAction, setSelectedAction] = useState('');
  const [targetDepartment, setTargetDepartment] = useState('');
  const [justification, setJustification] = useState('');
  const [processingAction, setProcessingAction] = useState(false);

  useEffect(() => {
    if (!decisionSignature) {
      setDecisionSignaturePreviewUrl('');
      return undefined;
    }

    const previewUrl = window.URL.createObjectURL(decisionSignature);
    setDecisionSignaturePreviewUrl(previewUrl);

    return () => window.URL.revokeObjectURL(previewUrl);
  }, [decisionSignature]);

  const isReception = isReceptionUser(user);
  const isAdmin = isAdminUser(user);
  const isServicesGeneraux = isServicesGenerauxUser(user);

  const isFinanceSm =
      Number(user?.roleId) === 4 &&
      getUserDepartmentId(user) === 6 &&
      String(user?.fonctionFinance || '').trim().toUpperCase() === 'PAYMENT_OFFICER';

  const loadDossier = useCallback(async (isRefresh = false) => {
    try {
      if (isRefresh) {
        setRefreshing(true);
      } else {
        setLoading(true);
      }

      setPageError('');

      if (!user) {
        throw new Error('Utilisateur non authentifié.');
      }

      const result = await dossierService.getDossierById(id, user);

      if (!result) {
        throw new Error('Dossier introuvable.');
      }

      setDossier(result);

      const documentResponse =
          await documentService.getDocumentsByDossier(
              result.dossierId ?? id
          );

      const backendDocuments = getArray(documentResponse);

      const enrichedDocuments = await Promise.all(
          backendDocuments.map(async (document) => {
            const currentDocumentId = getDocumentId(document);

            if (!currentDocumentId) {
              return {
                ...document,
                attachments: [],
                attachmentLoadStatus: 'error',
                attachmentLoadMessage:
                    'Identifiant du document manquant.',
              };
            }

            try {
              const attachmentsResponse =
                  await documentService.getAttachments(currentDocumentId);

              // Afficher les PDF et les signatures JPEG.
              const attachments = getArray(attachmentsResponse).filter(
                  (attachment) => {
                    const mime = getAttachmentMime(attachment);

                    const name = getAttachmentName(attachment)
                        .trim()
                        .toLowerCase();

                    return (
                        mime === 'application/pdf' ||
                        mime === 'image/jpeg' ||
                        name.endsWith('.pdf') ||
                        name.endsWith('.jpg') ||
                        name.endsWith('.jpeg')
                    );
                  }
              );

              return {
                ...document,
                attachments,
                attachmentLoadStatus: 'loaded',
              };
            } catch (error) {
              const status = error?.response?.status;

              const attachmentLoadMessage =
                  status === 401
                      ? 'Session expirée : reconnectez-vous pour consulter les pièces jointes.'
                      : status === 403
                          ? 'Votre profil ne peut pas consulter les pièces jointes de ce document.'
                          : status === 404
                              ? 'Le document ou sa liste de pièces jointes est introuvable.'
                              : 'Impossible de charger les pièces jointes. Réessayez ou contactez le support.';

              return {
                ...document,
                attachments: [],
                attachmentLoadStatus: 'error',
                attachmentLoadMessage,
              };
            }
          })
      );

      setDocuments(enrichedDocuments);

      if (!isAdmin) {
        const firstDocumentId = getDocumentId(enrichedDocuments[0]);
        const historyRequests = [];

        if (firstDocumentId) {
          historyRequests.push(
              workflowService
                  .getDocumentHistory(firstDocumentId)
                  .then((response) =>
                      getArray(response).map((entry) =>
                          normalizeHistoryEntry(entry, 'document')
                      )
                  )
          );
        }

        historyRequests.push(
            workflowService
                .getDossierTransmissionHistory(result.dossierId ?? id)
                .then((response) =>
                    getArray(response).map((entry) =>
                        normalizeHistoryEntry(entry, 'transmission')
                    )
                )
        );

        const historyResults = await Promise.allSettled(historyRequests);

        const combinedHistory = historyResults
            .filter((item) => item.status === 'fulfilled')
            .flatMap((item) => item.value);

        combinedHistory.sort(
            (a, b) =>
                new Date(a.date || 0).getTime() -
                new Date(b.date || 0).getTime()
        );

        setHistory(combinedHistory);
      } else {
        setHistory([]);
      }
    } catch (error) {
      setPageError(getErrorMessage(error));
      setDossier(null);
      setDocuments([]);
      setHistory([]);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [id, user, isAdmin]);

  useEffect(() => {
    loadDossier();
  }, [loadDossier]);

  const currentDocument = documents[0] ?? null;

  const dossierId =
      dossier?.dossierId ??
      dossier?.id ??
      id;

  const documentId = getDocumentId(currentDocument);

  const currentDepartmentId =
      dossier?.departementActuelId ??
      currentDocument?.departementActuelId;

  const currentStatusId =
      currentDocument?.statutId ??
      dossier?.statutId ??
      dossier?.statut;

  const dossierStatus = getStatusLabel(
      currentStatusId,
      currentDepartmentId
  );

  const documentIsArchived =
      Number(currentDocument?.archive) === 1 ||
      String(dossier?.archive || '').toUpperCase() === 'O' ||
      Number(currentStatusId) === 28;

  const department =
      dossier?.nomDepartementActuel ||
      dossier?.departementActuel?.nomDepartement ||
      getDepartmentName(currentDepartmentId);

  // Actions proposées par les permissions existantes.
  const availableActions = useMemo(() => {
    if (
        !dossier ||
        documentIsArchived ||
        isReception ||
        isAdmin ||
        typeof getActionsForDossier !== 'function'
    ) {
      return [];
    }

    const decisionContext = {
      ...dossier,
      document: currentDocument ?? dossier.document,
      statutId: currentDocument?.statutId ?? dossier.statutId,
      departementActuelId:
          dossier.departementActuelId ??
          currentDocument?.departementActuelId,
    };

    const actions = getActionsForDossier(decisionContext);

    if (!Array.isArray(actions)) return [];

    return actions.filter((action) =>
        ['VALIDATE', 'VALIDER', 'REJECT', 'REJETER', 'ARCHIVER'].includes(
            getActionId(action)
        )
    );
  }, [
    dossier,
    currentDocument,
    documentIsArchived,
    isReception,
    isAdmin,
    getActionsForDossier,
  ]);

  const validationAction = availableActions.find((action) =>
      ['VALIDATE', 'VALIDER'].includes(getActionId(action))
  );

  const rejectionAction = availableActions.find((action) =>
      ['REJECT', 'REJETER'].includes(getActionId(action))
  );

  const archiveAction = availableActions.find((action) =>
      getActionId(action) === 'ARCHIVER'
  );

  const validationSelected =
      ['VALIDATE', 'VALIDER'].includes(selectedAction);

  const archiveSelected = selectedAction === 'ARCHIVER';

  const rejectionSelected =
      ['REJECT', 'REJETER'].includes(selectedAction);

  const canUploadPdfJustificatif =
      !documentIsArchived &&
      !isReception &&
      !isAdmin &&
      isServicesGeneraux &&
      (
          typeof canAddJustificatif !== 'function' ||
          canAddJustificatif(dossier)
      );

  const canUploadJpegSignature =
      !documentIsArchived &&
      !isReception &&
      !isAdmin &&
      typeof canSign === 'function' &&
      canSign(dossier);

  // Transmission indépendante réservée à la Réception.
  const canReceptionTransmit =
      isReception &&
      !isAdmin &&
      !documentIsArchived &&
      Number(currentDepartmentId) === 15;

  const canTransmitDossier = canReceptionTransmit;

  const requiresJustification =
      ['REJECT', 'REJETER'].includes(selectedAction);

  // Services généraux choisit la destination dans la validation.
  const requiresValidationDestination =
      selectedAction &&
      ['VALIDATE', 'VALIDER'].includes(selectedAction) &&
      isServicesGeneraux;

  const destinationOptions = useMemo(() => {
    if (!requiresValidationDestination) return [];

    return VALIDATION_DESTINATIONS.filter(
        (departmentItem) =>
            departmentItem.id !== Number(currentDepartmentId)
    );
  }, [
    requiresValidationDestination,
    currentDepartmentId,
  ]);

  // La transmission indépendante ne propose que les destinations Réception.
  const transmissionOptions = canReceptionTransmit
      ? RECEPTION_DESTINATIONS
      : [];

  const requiresDestination = requiresValidationDestination;

  const selectDecision = (action) => {
    const actionId = getActionId(action);

    const wasValidation =
        ['VALIDATE', 'VALIDER'].includes(selectedAction);

    const isValidation =
        ['VALIDATE', 'VALIDER'].includes(actionId);

    if (selectedAction && wasValidation !== isValidation) {
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);
    }

    if (selectedAction && actionId !== selectedAction) {
      setJustification('');
      setTargetDepartment('');
    }

    setSelectedAction(actionId);
  };

  // Sélection du justificatif PDF.
  const handleFileChange = (event) => {
    const file = event.target.files?.[0];

    if (!file) {
      setSelectedFile(null);
      return;
    }

    const isPdf =
        file.type === 'application/pdf' ||
        file.name.toLowerCase().endsWith('.pdf');

    if (!isPdf) {
      showError('Le justificatif doit être un fichier PDF.');
      event.target.value = '';
      setSelectedFile(null);
      return;
    }

    if (file.size > 15 * 1024 * 1024) {
      showError('La taille du fichier ne doit pas dépasser 15 Mo.');
      event.target.value = '';
      setSelectedFile(null);
      return;
    }

    setSelectedFile(file);
  };

  // Upload indépendant du justificatif PDF.
  const handleUpload = async (event) => {
    event.preventDefault();

    if (!dossier || !selectedFile || uploading) return;

    if (!documentId) {
      showError(
          'Aucun document métier n’est associé à ce dossier.'
      );
      return;
    }

    if (!canUploadPdfJustificatif) {
      showError(
          'Tu ne disposes pas de la permission pour ajouter un justificatif.'
      );
      return;
    }

    try {
      setUploading(true);

      await documentService.uploadDocument(
          dossierId,
          'JUSTIFICATIF',
          selectedFile,
          user
      );

      showSuccess('Justificatif ajouté avec succès.');

      setSelectedFile(null);

      const input = window.document.getElementById(
          'dossier-document-file'
      );

      if (input) input.value = '';

      await loadDossier(true);
    } catch (error) {
      showError(getErrorMessage(error));
    } finally {
      setUploading(false);
    }
  };

  // Sélection de signature JPEG.
  const handleSignatureChange = (event) => {
    const file = event.target.files?.[0];

    if (!file) {
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);
      return;
    }

    const fileName = file.name.toLowerCase();
    const isJpegExtension = /\.(jpg|jpeg)$/i.test(fileName);

    const isJpegMime =
        !file.type ||
        file.type.toLowerCase() === 'image/jpeg';

    if (!isJpegExtension || !isJpegMime) {
      showError(
          'La signature doit être une image JPEG (.jpg ou .jpeg).'
      );

      event.target.value = '';
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);
      return;
    }

    if (file.size === 0) {
      showError('Le fichier sélectionné est vide.');
      event.target.value = '';
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);
      return;
    }

    // Limite de 5 Mo pour la signature JPEG.
    if (file.size > 5 * 1024 * 1024) {
      showError('La taille de la signature ne doit pas dépasser 5 Mo.');
      event.target.value = '';
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);
      return;
    }

    setDecisionSignature(file);
    setDecisionSignatureUploaded(false);
  };

  // Upload de signature : indépendant de l'ajout de document.
  const handleSignatureUpload = async () => {
    if (
        !dossier ||
        !decisionSignature ||
        signatureUploading ||
        !(canUploadJpegSignature || canReceptionTransmit)
    ) {
      return;
    }

    if (!documentId) {
      showError(
          'Aucun document métier n’est associé à ce dossier.'
      );
      return;
    }

    try {
      setSignatureUploading(true);

      await documentService.uploadDocument(
          dossierId,
          'SIGNATURE',
          decisionSignature,
          user
      );

      setDecisionSignatureUploaded(true);

      showSuccess('Signature envoyée avec succès.');

      await loadDossier(true);
    } catch (error) {
      setDecisionSignatureUploaded(false);
      showError(getErrorMessage(error));
    } finally {
      setSignatureUploading(false);
    }
  };

  // Transmission initiale : Réception uniquement.
  const handleTransmission = async (event) => {
    event.preventDefault();

    if (!canTransmitDossier || transmitting) return;

    if (!transmissionTarget) {
      showError(
          'Veuillez choisir un département destinataire.'
      );
      return;
    }

    if (!decisionSignatureUploaded || !decisionSignature) {
      showError(
          'Envoyez une signature JPEG avant de confirmer la transmission.'
      );
      return;
    }

    const destinationName = transmissionOptions.find(
        (item) => item.id === Number(transmissionTarget)
    )?.name || 'le département sélectionné';

    if (
        !window.confirm(
            `Confirmer la validation avec votre signature et transmettre ce dossier à ${destinationName} ?`
        )
    ) {
      return;
    }

    try {
      setTransmitting(true);

      await workflowService.executeTransition(
          dossierId,
          {
            actionId: 'TRANSMIT',
            targetDepartment: Number(transmissionTarget),
          },
          user
      );

      showSuccess('Dossier transmis avec succès.');

      setTransmissionTarget('');
      setReceptionValidating(false);
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);

      navigate('/dossiers');
    } catch (error) {
      showError(getErrorMessage(error));
    } finally {
      setTransmitting(false);
    }
  };

  // Réception : annuler avant confirmation, sans transmettre.
  const handleReceptionCancel = () => {
    if (transmitting || signatureUploading) return;

    setReceptionValidating(false);
    setTransmissionTarget('');
    setDecisionSignature(null);
    setDecisionSignatureUploaded(false);

    const input = window.document.getElementById('decision-signature-file');
    if (input) input.value = '';
  };

  // Validation ou rejet.
  const handleDecision = async (event) => {
    event.preventDefault();

    if (!selectedAction || !dossier || processingAction) {
      return;
    }

    if (isReception || isAdmin) {
      showError(
          'Tu ne disposes pas de l’autorisation pour effectuer cette action.'
      );
      return;
    }

    if (!documentId) {
      showError('Aucun document associé à ce dossier.');
      return;
    }

    if (requiresJustification && !justification.trim()) {
      showError(
          'Une justification est obligatoire pour le rejet.'
      );
      return;
    }

    if (requiresDestination && !targetDepartment) {
      showError(
          'Veuillez choisir un département destinataire.'
      );
      return;
    }

    const action = ['VALIDATE', 'VALIDER'].includes(selectedAction)
        ? 'VALIDER'
        : selectedAction === 'ARCHIVER'
            ? 'ARCHIVER'
            : 'REJETER';

    if (
        action === 'VALIDER' &&
        (!decisionSignatureUploaded || !decisionSignature)
    ) {
      showError(
          'Envoyez une signature JPEG avant de confirmer la validation.'
      );
      return;
    }

    const confirmationMessage =
        action === 'ARCHIVER'
            ? 'Confirmer l’archivage définitif de cette facture ?'
            : action === 'VALIDER'
                ? isFinanceSm
                    ? 'Confirmer la validation finale de cette facture avec votre signature ? L’archivage se fera ensuite séparément.'
                    : 'Confirmer la validation du document avec cette signature ?'
                : 'Confirmer le rejet du document avec cette justification ?';

    if (!window.confirm(confirmationMessage)) return;

    try {
      setProcessingAction(true);

      await dossierService.submitDecision(
          dossierId,
          documentId,
          action,
          {
            justification: justification.trim(),
            destinationDepartementId: targetDepartment
                ? Number(targetDepartment)
                : null,
          },
          null,
          action === 'VALIDER' &&
          decisionSignatureUploaded &&
          Boolean(decisionSignature)
      );

      showSuccess(
          action === 'ARCHIVER'
              ? 'Facture archivée avec succès.'
              : action === 'VALIDER' && isFinanceSm
                  ? 'Validation finale enregistrée. Vous pouvez maintenant archiver la facture.'
                  : action === 'VALIDER'
                      ? 'Document validé avec succès.'
                      : 'Document rejeté avec succès.'
      );

      setSelectedAction('');
      setTargetDepartment('');
      setJustification('');
      setDecisionSignature(null);
      setDecisionSignatureUploaded(false);

      await loadDossier(true);
    } catch (error) {
      showError(getErrorMessage(error));
    } finally {
      setProcessingAction(false);
    }
  };

  // Téléchargement d'une pièce jointe.
  const handleDownload = async (document, attachment) => {
    const currentDocumentId = getDocumentId(document);
    const pieceJointeId = getAttachmentId(attachment);

    if (!currentDocumentId || !pieceJointeId) {
      showError(
          'Identifiant de la pièce jointe introuvable.'
      );
      return;
    }

    try {
      const response =
          await documentService.downloadAttachment(
              currentDocumentId,
              pieceJointeId
          );

      const mime = getAttachmentMime(attachment) ||
          'application/octet-stream';

      const blob =
          response?.data instanceof Blob
              ? response.data
              : response instanceof Blob
                  ? response
                  : new Blob(
                      [response?.data ?? response],
                      { type: mime }
                  );

      const url = window.URL.createObjectURL(blob);
      const link = window.document.createElement('a');

      link.href = url;
      link.download = getAttachmentName(attachment);

      window.document.body.appendChild(link);
      link.click();
      link.remove();

      window.setTimeout(
          () => window.URL.revokeObjectURL(url),
          1000
      );
    } catch (error) {
      showError(
          getErrorMessage(error) ||
          'Impossible de télécharger ce document.'
      );
    }
  };

  // Consultation d'une pièce jointe PDF ou JPEG.
  const handleViewAttachment = async (document, attachment) => {
    const currentDocumentId = getDocumentId(document);
    const pieceJointeId = getAttachmentId(attachment);

    if (!currentDocumentId || !pieceJointeId) {
      showError(
          'Identifiant de la pièce jointe introuvable.'
      );
      return;
    }

    const previewWindow = window.open('about:blank', '_blank');

    if (!previewWindow) {
      showError(
          'Autorisez les fenêtres contextuelles pour afficher la pièce jointe.'
      );
      return;
    }

    try {
      const response =
          await documentService.downloadAttachment(
              currentDocumentId,
              pieceJointeId
          );

      const mime = getAttachmentMime(attachment) ||
          'application/octet-stream';

      const blob =
          response?.data instanceof Blob
              ? response.data
              : response instanceof Blob
                  ? response
                  : new Blob(
                      [response?.data ?? response],
                      { type: mime }
                  );

      const url = window.URL.createObjectURL(blob);

      previewWindow.opener = null;
      previewWindow.location.href = url;

      window.setTimeout(
          () => window.URL.revokeObjectURL(url),
          60_000
      );
    } catch (error) {
      previewWindow.close();

      showError(
          getErrorMessage(error) ||
          'Impossible d’ouvrir cette pièce jointe.'
      );
    }
  };

  const currentUserId = Number(user?.utilisateurId ?? user?.id ?? 0);
  const lockOwnerId = Number(currentDocument?.priseEnChargePar ?? 0);
  const lockDate = currentDocument?.datePriseEnCharge ?? null;
  const isLockedBySomeoneElse = Boolean(
      lockOwnerId && currentUserId && lockOwnerId !== currentUserId
  );
  const isLockedByMe = Boolean(
      lockOwnerId && currentUserId && lockOwnerId === currentUserId
  );

  const handleTakeCharge = async () => {
    try {
      setTakingCharge(true);
      await workflowService.prendreEnCharge(dossierId);
      showSuccess('Facture prise en charge avec succès.');
      await loadDossier(true);
    } catch (error) {
      showError(getErrorMessage(error));
    } finally {
      setTakingCharge(false);
    }
  };

  const handleReleaseCharge = async () => {
    try {
      setTakingCharge(true);
      await workflowService.libererPriseEnCharge(dossierId);
      showSuccess('Prise en charge libérée.');
      await loadDossier(true);
    } catch (error) {
      showError(getErrorMessage(error));
    } finally {
      setTakingCharge(false);
    }
  };

  if (loading) {
    return (
        <div className="flex min-h-[300px] items-center justify-center">
          <RefreshCw className="mr-3 h-5 w-5 animate-spin text-red-600" />

          <span className="text-sm text-gray-600">
          Chargement du dossier...
        </span>
        </div>
    );
  }

  if (pageError || !dossier) {
    return (
        <div className="mx-auto max-w-3xl p-6">
          <div className="rounded-xl border border-red-200 bg-red-50 p-5">
            <div className="flex items-center gap-3 text-red-700">
              <AlertCircle size={22} />

              <p className="font-medium">
                {pageError || 'Dossier introuvable.'}
              </p>
            </div>

            <div className="mt-5 flex flex-wrap gap-3">
              <Button onClick={() => navigate('/dossiers')}>
                Retour aux dossiers
              </Button>

              <Button
                  variant="outline"
                  onClick={() => loadDossier()}
              >
                Réessayer
              </Button>
            </div>
          </div>
        </div>
    );
  }

  const dossierReference =
      dossier.nomDossier ||
      dossier.reference ||
      dossier.dossierRef ||
      `Dossier #${dossierId}`;

  const supplier =
      currentDocument?.fournisseur ||
      'Non renseigné';

  const invoiceNumber =
      currentDocument?.numeroFacture ||
      'Non renseigné';

  const invoiceDate = currentDocument?.dateFacture;

  const description =
      dossier.description ||
      currentDocument?.objet ||
      'Aucune description';

  const amount = currentDocument?.montant;

  return (
      <div className="dossier-detail-page">

        {/* En-tête */}
        <div className="detail-page-header">
          <div className="flex items-center gap-3">
            <button
                type="button"
                onClick={() => navigate('/dossiers')}
                className="rounded-lg border border-gray-200 p-2 text-gray-600 transition hover:bg-gray-50"
                aria-label="Retour aux dossiers"
            >
              <ArrowLeft size={19} />
            </button>

            <div>
              <p className="detail-breadcrumb">
                Dossiers / Détails
              </p>

              <h1 className="detail-page-title">
                Fiche détail du dossier
              </h1>

              <div className="detail-identity">
              <span className="detail-reference">
                {dossierReference}
              </span>

                <DossierStatusBadge
                    status={currentStatusId}
                    labelOverride={dossierStatus}
                />
              </div>
            </div>
          </div>

          <div className="detail-header-actions">
            <button
                type="button"
                className="detail-profile-link"
                onClick={() => navigate('/profil')}
            >
              <User size={17} />
              {user?.name || user?.email || 'Mon profil'}
            </button>

            <button
                type="button"
                onClick={() => loadDossier(true)}
                disabled={refreshing}
                className="inline-flex items-center gap-2 rounded-lg border border-gray-200 px-4 py-2 text-sm font-medium text-gray-700 transition hover:bg-gray-50 disabled:opacity-50"
            >
              <RefreshCw
                  size={16}
                  className={refreshing ? 'animate-spin' : ''}
              />
              Actualiser
            </button>
          </div>
        </div>

        {/* Informations et documents */}
        <div className="dossier-processing-grid">
          <div className="dossier-processing-documents">

            {/* Informations du dossier */}
            <Card className="detail-section dossier-summary-card">
              <CardHeader>
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <h2 className="text-lg font-semibold text-gray-900">
                    Informations du dossier
                  </h2>

                  <DossierStatusBadge
                      status={currentStatusId}
                      labelOverride={dossierStatus}
                  />
                </div>
              </CardHeader>

              <CardBody>
                <div className="detail-info-grid">
                  <InfoItem
                      icon={<FileText size={18} />}
                      label="Référence du dossier"
                      value={dossierReference}
                  />

                  <InfoItem
                      icon={<FileText size={18} />}
                      label="Numéro de facture"
                      value={invoiceNumber}
                  />

                  <InfoItem
                      icon={<Building2 size={18} />}
                      label="Fournisseur"
                      value={supplier}
                  />

                  <InfoItem
                      icon={<Calendar size={18} />}
                      label="Date de facture"
                      value={formatDate(invoiceDate)}
                  />

                  <InfoItem
                      icon={<Banknote size={18} />}
                      label="Montant"
                      value={formatAmount(
                          amount,
                          currentDocument?.devise || 'TND'
                      )}
                  />

                  <InfoItem
                      icon={<Building2 size={18} />}
                      label="Département actuel"
                      value={department}
                  />

                  <InfoItem
                      icon={<Calendar size={18} />}
                      label="Date de réception (Réception)"
                      value={formatDateTime(currentDocument?.dateArrivee || dossier.dateCreation)}
                  />

                  <InfoItem
                      icon={<Clock size={18} />}
                      label="Réception dans le département actuel"
                      value={formatDateTime(currentDocument?.dateEntreeDepartement || dossier.dateEntreeDepartement || dossier.dateCreation)}
                  />
                </div>

                <div className="detail-description">
                  <p className="detail-description-label">
                    Description
                  </p>

                  <p className="detail-description-value">
                    {description}
                  </p>
                </div>

                {Number(currentDocument?.statutId) === 25 && (
                    <div
                        style={{
                          marginTop: '14px',
                          padding: '12px 16px',
                          borderRadius: '8px',
                          border: '1px solid #FDBA74',
                          backgroundColor: '#FFF7ED',
                          color: '#9A3412',
                          fontSize: '0.875rem',
                        }}
                    >
                      <p style={{ margin: 0, fontWeight: 700 }}>
                        Dossier retourné pour correction
                      </p>
                      <p style={{ margin: '4px 0 0' }}>
                        {dossier.derniereActionDetails ||
                            history.find((h) => String(h.action || '').toUpperCase().includes('REJET'))?.details ||
                            'Consultez l’historique ci-dessous pour connaître le motif du rejet.'}
                      </p>
                    </div>
                )}
              </CardBody>
            </Card>

            {/* Consultation des documents */}
            <Card className="detail-section dossier-attachments-card">
              <CardHeader>
                <div>
                  <h2 className="text-lg font-semibold text-gray-900">
                    Documents du dossier
                  </h2>

                  <p className="mt-1 text-sm text-gray-500">
                    Consultez ou téléchargez les documents accessibles dans votre département.
                  </p>
                </div>
              </CardHeader>

              <CardBody>
                {documents.length === 0 ? (
                    <div className="rounded-lg border border-dashed border-gray-200 px-5 py-10 text-center">
                      <FileText
                          className="mx-auto mb-3 text-gray-300"
                          size={32}
                      />

                      <p className="text-sm text-gray-500">
                        Aucun document accessible pour ce dossier.
                      </p>
                    </div>
                ) : (
                    <div className="space-y-5">
                      {documents.map((document, index) => {
                        const attachments = document.attachments || [];

                        return (
                            <div
                                key={getDocumentId(document) ?? index}
                                className="rounded-xl border border-gray-100 p-4"
                            >
                              <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
                                <div>
                                  <p className="text-sm font-semibold text-gray-800">
                                    {document.referenceDocument ||
                                        document.objet ||
                                        `Document #${getDocumentId(document)}`}
                                  </p>

                                  <p className="mt-1 text-xs text-gray-500">
                                    {document.typeDocument || 'Document'}
                                  </p>
                                </div>

                                <DossierStatusBadge
                                    status={document.statutId}
                                    labelOverride={getStatusLabel(
                                        document.statutId,
                                        document.departementActuelId
                                    )}
                                />
                              </div>

                              <p className="detail-document-meta">
                                {document.dateCreation || document.dateAjout
                                    ? `Ajouté le ${formatDateTime(
                                        document.dateCreation || document.dateAjout
                                    )}`
                                    : ''}
                              </p>

                              {document.attachmentLoadStatus === 'error' ? (
                                  <div
                                      role="status"
                                      className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900"
                                  >
                                    <p className="font-medium">
                                      Pièces jointes indisponibles
                                    </p>

                                    <p className="mt-1">
                                      {document.attachmentLoadMessage}
                                    </p>
                                  </div>
                              ) : attachments.length === 0 ? (
                                  <p className="rounded-lg bg-gray-50 p-3 text-sm text-gray-500">
                                    Aucune pièce jointe PDF ou JPEG n’est associée à ce document.
                                  </p>
                              ) : (
                                  <div className="space-y-2">
                                    {attachments.map((attachment, attachmentIndex) => (
                                        <div
                                            key={
                                                getAttachmentId(attachment) ??
                                                attachmentIndex
                                            }
                                            className="flex flex-wrap items-center justify-between gap-3 rounded-lg bg-gray-50 p-3"
                                        >
                                          <div className="flex min-w-0 items-center gap-3">
                                            <div className="rounded-lg bg-red-50 p-2 text-red-600">
                                              <FileText size={18} />
                                            </div>

                                            <div className="min-w-0">
                                              <p className="truncate text-sm font-medium text-gray-800">
                                                {getAttachmentName(attachment)}
                                              </p>

                                              <p className="mt-1 text-xs text-gray-500">
                                                {[
                                                  getAttachmentMime(attachment) ||
                                                  'Type inconnu',
                                                  attachment.tailleOctets
                                                      ? `${(
                                                          attachment.tailleOctets / 1024
                                                      ).toFixed(1)} Ko`
                                                      : null,
                                                  attachment.dateAjout
                                                      ? formatDateTime(attachment.dateAjout)
                                                      : null,
                                                ]
                                                    .filter(Boolean)
                                                    .join(' · ')}
                                              </p>
                                            </div>
                                          </div>

                                          <div className="attachment-actions">
                                            <button
                                                type="button"
                                                onClick={() =>
                                                    handleViewAttachment(document, attachment)
                                                }
                                                className="attachment-action-btn attachment-view-btn"
                                                aria-label={`Voir ${getAttachmentName(attachment)}`}
                                            >
                                              <Eye size={15} />
                                              <span>Voir</span>
                                            </button>

                                            <button
                                                type="button"
                                                onClick={() =>
                                                    handleDownload(document, attachment)
                                                }
                                                className="attachment-action-btn attachment-download-btn"
                                                aria-label={`Télécharger ${getAttachmentName(attachment)}`}
                                            >
                                              <Download size={15} />
                                              <span>Télécharger</span>
                                            </button>
                                          </div>
                                        </div>
                                    ))}
                                  </div>
                              )}
                            </div>
                        );
                      })}
                    </div>
                )}
              </CardBody>
            </Card>
          </div>

        </div>

        {/* Transmission indépendante : Réception uniquement */}
        {canTransmitDossier && (
            <Card className="detail-section">
              <CardHeader className="transmission-panel-heading">
                <div>
                  <div className="mx-auto mb-2 flex h-10 w-10 items-center justify-center rounded-full bg-blue-50 text-blue-700">
                    <Send size={19} />
                  </div>

                  <h2 className="text-lg font-semibold text-gray-900">
                    Transmettre le dossier
                  </h2>

                  <p className="mt-1 text-sm text-gray-500">
                    Choisir le département qui prendra en charge le dossier.
                  </p>
                </div>
              </CardHeader>

              <CardBody>
                <form onSubmit={handleTransmission} className="space-y-4">
                  <div>
                    <label
                        htmlFor="reception-destination"
                        className="mb-2 block text-sm font-medium text-gray-700"
                    >
                      Département destinataire
                    </label>

                    <select
                        id="reception-destination"
                        value={transmissionTarget}
                        onChange={(event) =>
                            setTransmissionTarget(event.target.value)
                        }
                        required
                        disabled={receptionValidating || transmitting}
                        className="w-full rounded-lg border border-gray-200 px-3 py-2.5 text-sm outline-none focus:border-red-400 focus:ring-2 focus:ring-red-100"
                    >
                      <option value="">
                        Choisir un département
                      </option>

                      {transmissionOptions.map((departmentItem) => (
                          <option
                              key={departmentItem.id}
                              value={departmentItem.id}
                          >
                            {departmentItem.name}
                          </option>
                      ))}
                    </select>
                  </div>

                  {transmissionTarget && (
                      <p className="rounded-lg border border-blue-100 bg-blue-50 px-3 py-2 text-sm text-blue-900">
                        Le dossier sera transmis à{' '}
                        <strong>
                          {transmissionOptions.find(
                              (item) =>
                                  item.id === Number(transmissionTarget)
                          )?.name}
                        </strong>.
                      </p>
                  )}

                  {!receptionValidating && (
                      <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '0.5rem' }}>
                        <button
                            type="button"
                            onClick={() => setReceptionValidating(true)}
                            disabled={
                                !transmissionTarget ||
                                !transmissionOptions.length ||
                                transmitting
                            }
                            className="btn btn-primary"
                        >
                          <CheckCircle size={16} />
                          <span>Valider</span>
                        </button>
                      </div>
                  )}

                  {/* Signature après sélection de Valider */}
                  {receptionValidating && (
                      <div className="decision-conditional-field">
                        <h3 className="mb-2 font-semibold text-gray-900">
                          Signature obligatoire
                        </h3>

                        {decisionSignatureUploaded && decisionSignature ? (
                            <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3">
                              <div className="flex flex-wrap items-center gap-3">
                                {decisionSignaturePreviewUrl && (
                                    <img
                                        src={decisionSignaturePreviewUrl}
                                        alt="Aperçu de la signature"
                                        className="h-14 w-24 rounded border border-emerald-200 bg-white object-contain"
                                    />
                                )}

                                <div className="min-w-0 flex-1">
                                  <p className="text-sm font-semibold text-emerald-900">
                                    Signature enregistrée
                                  </p>

                                  <p className="mt-1 truncate text-xs text-emerald-800">
                                    {decisionSignature.name}
                                  </p>
                                </div>
                              </div>

                              <button
                                  type="button"
                                  onClick={() => {
                                    setDecisionSignature(null);
                                    setDecisionSignatureUploaded(false);

                                    const input = window.document.getElementById(
                                        'decision-signature-file'
                                    );

                                    if (input) input.value = '';
                                  }}
                                  disabled={transmitting}
                                  className="mt-3 text-sm font-medium text-red-700 hover:text-red-800"
                              >
                                Remplacer la signature
                              </button>
                            </div>
                        ) : (
                            <div className="space-y-3">
                              <div>
                                <label
                                    htmlFor="decision-signature-file"
                                    className="mb-2 block text-sm font-medium text-gray-700"
                                >
                                  Importer votre signature JPEG
                                </label>

                                <input
                                    id="decision-signature-file"
                                    type="file"
                                    accept=".jpg,.jpeg,image/jpeg"
                                    onChange={handleSignatureChange}
                                    className="block w-full rounded-lg border border-gray-200 p-2.5 text-sm text-gray-600 file:mr-4 file:rounded-md file:border-0 file:bg-red-50 file:px-4 file:py-2 file:text-sm file:font-medium file:text-red-700 hover:file:bg-red-100"
                                />

                                <p className="mt-1 text-xs text-gray-400">
                                  Format JPEG uniquement · Taille maximale : 5 Mo.
                                </p>
                              </div>

                              {decisionSignature && (
                                  <div className="flex flex-wrap items-center gap-3 rounded-lg border border-gray-200 bg-gray-50 p-3">
                                    {decisionSignaturePreviewUrl && (
                                        <img
                                            src={decisionSignaturePreviewUrl}
                                            alt="Aperçu de la signature sélectionnée"
                                            className="h-12 w-20 rounded border border-gray-200 bg-white object-contain"
                                        />
                                    )}

                                    <div className="min-w-0 flex-1">
                                      <p className="truncate text-sm font-medium text-gray-800">
                                        {decisionSignature.name}
                                      </p>

                                      <p className="text-xs text-gray-500">
                                        {(decisionSignature.size / 1024).toFixed(1)} Ko
                                      </p>
                                    </div>
                                  </div>
                              )}

                              <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '0.75rem' }}>
                                <button
                                    type="button"
                                    onClick={handleSignatureUpload}
                                    disabled={
                                        !decisionSignature ||
                                        signatureUploading
                                    }
                                    className="btn btn-primary"
                                    style={{ backgroundColor: '#1D4ED8', borderColor: '#1D4ED8' }}
                                >
                                  {signatureUploading ? (
                                      <RefreshCw
                                          size={16}
                                          className="animate-spin"
                                      />
                                  ) : (
                                      <UploadCloud size={16} />
                                  )}

                                  <span>
                                    {signatureUploading
                                        ? 'Envoi de la signature...'
                                        : 'Envoyer la signature'}
                                  </span>
                                </button>
                              </div>
                            </div>
                        )}
                      </div>
                  )}

                  {receptionValidating && (
                      <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'flex-end', gap: '0.75rem', marginTop: '1rem' }}>
                        <button
                            type="button"
                            onClick={handleReceptionCancel}
                            disabled={transmitting || signatureUploading}
                            className="btn btn-secondary"
                        >
                          <XCircle size={16} />
                          <span>Annuler</span>
                        </button>

                        <button
                            type="submit"
                            disabled={
                                !transmissionTarget ||
                                !transmissionOptions.length ||
                                !decisionSignatureUploaded ||
                                !decisionSignature ||
                                transmitting
                            }
                            className="btn btn-primary"
                        >
                          {transmitting ? (
                              <RefreshCw size={16} className="animate-spin" />
                          ) : (
                              <Send size={16} />
                          )}

                          <span>
                            {transmitting
                                ? 'Transmission...'
                                : 'Confirmer et transmettre'}
                          </span>
                        </button>
                      </div>
                  )}
                </form>
              </CardBody>
            </Card>
        )}

        {/* Prise de décision */}
        {!isReception && !isAdmin && availableActions.length > 0 && (
            <Card className="detail-section decision-panel">
              <CardHeader className="decision-panel-heading">
                <div>
                  <div className="mx-auto mb-2 flex h-10 w-10 items-center justify-center rounded-full bg-blue-50 text-blue-700">
                    <Shield size={20} />
                  </div>

                  <h2 className="text-center text-lg font-semibold text-gray-900">
                    Prise de décision
                  </h2>

                  <p className="mt-1 text-center text-sm text-gray-500">
                    Après vérification du dossier, choisissez une décision.
                  </p>

                  {isFinanceSm && (
                      <p className="mt-2 text-center text-sm font-medium text-emerald-800">
                        La validation finale et l’archivage sont deux étapes distinctes du Responsable paiement.
                      </p>
                  )}
                </div>
              </CardHeader>

              <CardBody>
                {/* Verrouillage / Prise en charge exclusive */}
                <div
                    style={{
                      marginBottom: '18px',
                      padding: '14px 16px',
                      borderRadius: '10px',
                      border: '1px solid #E5E7EB',
                      backgroundColor: '#F9FAFB',
                      display: 'flex',
                      flexWrap: 'wrap',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: '12px',
                    }}
                >
                  <div style={{ fontSize: '14px' }}>
                    {lockOwnerId ? (
                        <div>
                          <p style={{ margin: 0, fontWeight: 700, color: '#B45309' }}>
                            Statut : PRIS EN CHARGE
                          </p>
                          <p style={{ margin: '4px 0 0', color: '#374151' }}>
                            Pris en charge par{' '}
                            <strong>
                              {currentDocument?.nomPriseEnChargePar ||
                                  dossier?.nomPriseEnChargePar ||
                                  `Employé #${lockOwnerId}`}
                            </strong>
                            {isLockedByMe ? ' (Vous)' : ' — Consultation uniquement'}
                            {lockDate ? ` — le ${formatDateTime(lockDate)}` : ''}
                          </p>
                        </div>
                    ) : (
                        <p style={{ margin: 0, fontWeight: 500, color: '#374151' }}>
                          Dossier disponible pour prise en charge dans votre département. Cliquez sur « Prendre en charge » pour le traiter.
                        </p>
                    )}
                  </div>

                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '10px' }}>
                    {!lockOwnerId && (
                        <button
                            type="button"
                            onClick={handleTakeCharge}
                            disabled={takingCharge || processingAction}
                            style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: '8px',
                              padding: '10px 18px',
                              borderRadius: '8px',
                              border: 'none',
                              backgroundColor: '#D3122A',
                              color: '#FFFFFF',
                              fontSize: '14px',
                              fontWeight: 600,
                              cursor: takingCharge || processingAction ? 'not-allowed' : 'pointer',
                              opacity: takingCharge || processingAction ? 0.6 : 1,
                            }}
                        >
                          <Shield size={16} />
                          {takingCharge ? 'Prise en charge...' : 'Prendre en charge'}
                        </button>
                    )}
                    {isLockedByMe && (
                        <button
                            type="button"
                            onClick={handleReleaseCharge}
                            disabled={takingCharge || processingAction}
                            style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: '8px',
                              padding: '10px 18px',
                              borderRadius: '8px',
                              border: '1px solid #D1D5DB',
                              backgroundColor: '#FFFFFF',
                              color: '#374151',
                              fontSize: '14px',
                              fontWeight: 600,
                              cursor: takingCharge || processingAction ? 'not-allowed' : 'pointer',
                              opacity: takingCharge || processingAction ? 0.6 : 1,
                            }}
                        >
                          Libérer la facture
                        </button>
                    )}
                  </div>
                </div>

                {/* Bouton Ajouter un document (Services généraux uniquement, après prise en charge) */}
                {isLockedByMe && isServicesGeneraux && (
                    <div style={{ marginBottom: '18px' }}>
                      <input
                          id="dossier-document-file"
                          type="file"
                          accept=".pdf,application/pdf"
                          onChange={handleFileChange}
                          style={{ display: 'none' }}
                      />
                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '12px', alignItems: 'center' }}>
                        <button
                            type="button"
                            onClick={() => {
                              const input = window.document.getElementById('dossier-document-file');
                              if (input) input.click();
                            }}
                            style={{
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: '8px',
                              padding: '11px 20px',
                              borderRadius: '8px',
                              border: 'none',
                              backgroundColor: '#0F172A',
                              color: '#FFFFFF',
                              fontSize: '14px',
                              fontWeight: 600,
                              cursor: 'pointer',
                              boxShadow: '0 1px 2px rgba(0, 0, 0, 0.08)',
                            }}
                        >
                          <FileText size={17} />
                          Ajouter un document
                        </button>

                        {selectedFile && (
                            <div
                                style={{
                                  display: 'inline-flex',
                                  alignItems: 'center',
                                  gap: '10px',
                                  padding: '8px 12px',
                                  borderRadius: '8px',
                                  border: '1px solid #CBD5E1',
                                  backgroundColor: '#F8FAFC',
                                  fontSize: '13px',
                                  color: '#1E293B',
                                }}
                            >
                              <span>{selectedFile.name}</span>
                              <button
                                  type="button"
                                  onClick={handleUpload}
                                  disabled={uploading}
                                  style={{
                                    padding: '6px 12px',
                                    borderRadius: '6px',
                                    border: 'none',
                                    backgroundColor: '#D3122A',
                                    color: '#FFFFFF',
                                    fontSize: '13px',
                                    fontWeight: 600,
                                    cursor: uploading ? 'not-allowed' : 'pointer',
                                  }}
                              >
                                {uploading ? 'Envoi...' : 'Envoyer le document'}
                              </button>
                            </div>
                        )}
                      </div>
                    </div>
                )}

                {isLockedByMe && (
                <form onSubmit={handleDecision} className="space-y-5">

                  {/* Choix de décision */}
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    {validationAction && (
                        <button
                            type="button"
                            aria-pressed={validationSelected}
                            onClick={() => selectDecision(validationAction)}
                            disabled={processingAction}
                            className={`decision-choice decision-choice-validate ${
                                validationSelected ? 'is-selected' : ''
                            }`}
                        >
                          <CheckCircle size={19} />
                          Valider
                        </button>
                    )}

                    {archiveAction && (
                        <button
                            type="button"
                            aria-pressed={archiveSelected}
                            onClick={() => selectDecision(archiveAction)}
                            disabled={processingAction}
                            className={`decision-choice decision-choice-validate ${
                                archiveSelected ? 'is-selected' : ''
                            }`}
                        >
                          <Shield size={19} />
                          Archiver
                        </button>
                    )}

                    {rejectionAction && (
                        <button
                            type="button"
                            aria-pressed={rejectionSelected}
                            onClick={() => selectDecision(rejectionAction)}
                            disabled={processingAction}
                            className={`decision-choice decision-choice-reject ${
                                rejectionSelected ? 'is-selected' : ''
                            }`}
                        >
                          <XCircle size={19} />
                          Rejeter
                        </button>
                    )}
                  </div>

                  {/* Signature après sélection de Valider */}
                  {validationSelected && (
                      <div className="decision-conditional-field">
                        <h3 className="mb-2 font-semibold text-gray-900">
                          Signature obligatoire
                        </h3>

                        {!canUploadJpegSignature ? (
                            <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">
                              Votre profil ne dispose pas de l'autorisation nécessaire pour importer une signature.
                            </div>
                        ) : (
                            <>
                              {decisionSignatureUploaded && decisionSignature ? (
                                  <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3">
                                    <div className="flex flex-wrap items-center gap-3">
                                      {decisionSignaturePreviewUrl && (
                                          <img
                                              src={decisionSignaturePreviewUrl}
                                              alt="Aperçu de la signature"
                                              className="h-14 w-24 rounded border border-emerald-200 bg-white object-contain"
                                          />
                                      )}

                                      <div className="min-w-0 flex-1">
                                        <p className="text-sm font-semibold text-emerald-900">
                                          Signature enregistrée
                                        </p>

                                        <p className="mt-1 truncate text-xs text-emerald-800">
                                          {decisionSignature.name}
                                        </p>
                                      </div>
                                    </div>

                                    <button
                                        type="button"
                                        onClick={() => {
                                          setDecisionSignature(null);
                                          setDecisionSignatureUploaded(false);

                                          const input = window.document.getElementById(
                                              'decision-signature-file'
                                          );

                                          if (input) input.value = '';
                                        }}
                                        className="mt-3 text-sm font-medium text-red-700 hover:text-red-800"
                                    >
                                      Remplacer la signature
                                    </button>
                                  </div>
                              ) : (
                                  <div className="space-y-3">
                                    <div>
                                      <label
                                          htmlFor="decision-signature-file"
                                          className="mb-2 block text-sm font-medium text-gray-700"
                                      >
                                        Importer votre signature JPEG
                                      </label>

                                      <input
                                          id="decision-signature-file"
                                          type="file"
                                          accept=".jpg,.jpeg,image/jpeg"
                                          onChange={handleSignatureChange}
                                          className="block w-full rounded-lg border border-gray-200 p-2.5 text-sm text-gray-600 file:mr-4 file:rounded-md file:border-0 file:bg-red-50 file:px-4 file:py-2 file:text-sm file:font-medium file:text-red-700 hover:file:bg-red-100"
                                      />

                                      <p className="mt-1 text-xs text-gray-400">
                                        Format JPEG uniquement · Taille maximale : 5 Mo.
                                      </p>
                                    </div>

                                    {decisionSignature && (
                                        <div className="flex flex-wrap items-center gap-3 rounded-lg border border-gray-200 bg-gray-50 p-3">
                                          {decisionSignaturePreviewUrl && (
                                              <img
                                                  src={decisionSignaturePreviewUrl}
                                                  alt="Aperçu de la signature sélectionnée"
                                                  className="h-12 w-20 rounded border border-gray-200 bg-white object-contain"
                                              />
                                          )}

                                          <div className="min-w-0 flex-1">
                                            <p className="truncate text-sm font-medium text-gray-800">
                                              {decisionSignature.name}
                                            </p>

                                            <p className="text-xs text-gray-500">
                                              {(decisionSignature.size / 1024).toFixed(1)} Ko
                                            </p>
                                          </div>

                                          <button
                                              type="button"
                                              onClick={() => {
                                                setDecisionSignature(null);
                                                setDecisionSignatureUploaded(false);

                                                const input =
                                                    window.document.getElementById(
                                                        'decision-signature-file'
                                                    );

                                                if (input) input.value = '';
                                              }}
                                              className="rounded p-1 text-gray-400 hover:bg-gray-200 hover:text-gray-700"
                                              aria-label="Retirer la signature"
                                          >
                                            <XCircle size={18} />
                                          </button>
                                        </div>
                                    )}

                                    <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '10px' }}>
                                      <button
                                          type="button"
                                          onClick={handleSignatureUpload}
                                          disabled={
                                              !decisionSignature ||
                                              signatureUploading
                                          }
                                          style={{
                                            display: 'inline-flex',
                                            alignItems: 'center',
                                            gap: '8px',
                                            padding: '10px 18px',
                                            borderRadius: '8px',
                                            border: 'none',
                                            backgroundColor: '#1D4ED8',
                                            color: '#FFFFFF',
                                            fontSize: '14px',
                                            fontWeight: 600,
                                            cursor: !decisionSignature || signatureUploading ? 'not-allowed' : 'pointer',
                                            opacity: !decisionSignature || signatureUploading ? 0.55 : 1,
                                          }}
                                      >
                                        {signatureUploading ? (
                                            <RefreshCw
                                                size={16}
                                                className="animate-spin"
                                            />
                                        ) : (
                                            <UploadCloud size={16} />
                                        )}

                                        {signatureUploading
                                            ? 'Envoi de la signature...'
                                            : 'Envoyer la signature'}
                                      </button>
                                    </div>
                                  </div>
                              )}
                            </>
                        )}
                      </div>
                  )}

                  {/* Destination : uniquement si Services généraux valide */}
                  {requiresDestination && (
                      <div className="rounded-lg border border-blue-200 bg-blue-50/60 p-4">
                        <label
                            htmlFor="decision-destination"
                            className="mb-2 block text-base font-semibold text-gray-900"
                        >
                          Département suivant autorisé
                        </label>

                        <select
                            id="decision-destination"
                            value={targetDepartment}
                            onChange={(event) =>
                                setTargetDepartment(event.target.value)
                            }
                            required
                            className="w-full rounded-lg border-2 border-blue-200 bg-white px-4 py-3 text-base font-medium text-gray-800 outline-none focus:border-[#D3122A] focus:ring-2 focus:ring-red-100"
                        >
                          <option value="">
                            Choisir un département
                          </option>

                          {destinationOptions.map((item) => (
                              <option key={item.id} value={item.id}>
                                {item.name}
                              </option>
                          ))}
                        </select>
                      </div>
                  )}

                  {/* Justification obligatoire en cas de rejet */}
                  {rejectionSelected && (
                      <div
                          style={{
                            borderRadius: '10px',
                            border: '1px solid #FECACA',
                            backgroundColor: '#FEF2F2',
                            padding: '16px',
                          }}
                      >
                        <label
                            htmlFor="workflow-justification"
                            style={{
                              display: 'block',
                              marginBottom: '10px',
                              fontSize: '15px',
                              fontWeight: 600,
                              color: '#111827',
                            }}
                        >
                          Justification obligatoire du rejet
                        </label>

                        <textarea
                            id="workflow-justification"
                            rows={5}
                            value={justification}
                            onChange={(event) =>
                                setJustification(event.target.value)
                            }
                            required
                            placeholder="Préciser le motif du rejet..."
                            style={{
                              display: 'block',
                              width: '100%',
                              minHeight: '130px',
                              padding: '12px 14px',
                              borderRadius: '8px',
                              border: '2px solid #FCA5A5',
                              backgroundColor: '#FFFFFF',
                              fontSize: '15px',
                              lineHeight: '1.5',
                              color: '#1F2937',
                              boxSizing: 'border-box',
                              outline: 'none',
                            }}
                        />
                      </div>
                  )}

                  {/* Actions */}
                  <div className="decision-form-actions">
                    <button
                        type="button"
                        onClick={() => {
                          setSelectedAction('');
                          setDecisionSignature(null);
                          setDecisionSignatureUploaded(false);
                          setJustification('');
                          setTargetDepartment('');

                          const input = window.document.getElementById(
                              'decision-signature-file'
                          );

                          if (input) input.value = '';
                        }}
                        disabled={processingAction || signatureUploading}
                        className="decision-cancel-button"
                    >
                      Annuler
                    </button>

                    <button
                        type="submit"
                        disabled={
                            !selectedAction ||
                            processingAction ||
                            signatureUploading ||
                            (
                                validationSelected &&
                                (!decisionSignatureUploaded || !decisionSignature)
                            ) ||
                            (
                                requiresJustification &&
                                !justification.trim()
                            ) ||
                            (
                                requiresDestination &&
                                !targetDepartment
                            )
                        }
                        className={`decision-confirm-button ${
                            rejectionSelected ? 'is-reject' : ''
                        }`}
                    >
                      {processingAction ? (
                          <RefreshCw size={16} className="animate-spin" />
                      ) : rejectionSelected ? (
                          <XCircle size={17} />
                      ) : isFinanceSm ? (
                          <Shield size={17} />
                      ) : (
                          <CheckCircle size={17} />
                      )}

                      {processingAction
                          ? 'Enregistrement...'
                          : rejectionSelected
                              ? 'Confirmer le rejet'
                              : archiveSelected
                                  ? 'Confirmer l’archivage'
                                  : isFinanceSm
                                      ? 'Confirmer la validation finale'
                                      : 'Confirmer la validation'}
                    </button>
                  </div>
                </form>
                )}
              </CardBody>
            </Card>
        )}

        {/* Historique */}
        {!isAdmin && (
            <Card className="detail-section">
              <CardHeader>
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-semibold text-gray-900">
                      Historique du dossier
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                      Opérations accessibles à votre département.
                    </p>
                  </div>

                  <Clock size={21} className="text-gray-400" />
                </div>
              </CardHeader>

              <CardBody>
                {history.length === 0 ? (
                    <div className="py-8 text-center text-sm text-gray-500">
                      Aucun événement accessible dans l'historique.
                    </div>
                ) : (
                    <div className="space-y-5">
                      {history.map((entry, index) => (
                          <div
                              key={entry.id ?? index}
                              className="relative flex gap-4"
                          >
                            <div className="relative flex flex-col items-center">
                              <div className="z-10 rounded-full bg-red-50 p-2 text-red-600">
                                <CheckCircle size={17} />
                              </div>

                              {index < history.length - 1 && (
                                  <div className="absolute top-10 h-full w-px bg-gray-200" />
                              )}
                            </div>

                            <div className="min-w-0 flex-1 pb-3">
                              <div className="flex flex-wrap items-start justify-between gap-2">
                                <p className="text-sm font-semibold text-gray-800">
                                  {String(entry.action || 'Événement').replaceAll('_', ' ')}
                                </p>

                                <span className="text-xs text-gray-400">
                          {formatDateTime(entry.date)}
                        </span>
                              </div>

                              {entry.user && (
                                  <div className="mt-1 flex items-center gap-1 text-xs text-gray-500">
                                    <User size={13} />
                                    {entry.user}
                                  </div>
                              )}

                              {(entry.fromDepartment || entry.toDepartment) && (
                                  <div className="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-xs text-gray-500">
                                    {entry.fromDepartment && (
                                        <span>
                              Départ : {entry.fromDepartment}
                            </span>
                                    )}

                                    {entry.toDepartment && (
                                        <span>
                              Destination : {entry.toDepartment}
                            </span>
                                    )}
                                  </div>
                              )}

                              {entry.details && (
                                  <p className="mt-2 whitespace-pre-wrap text-sm leading-5 text-gray-600">
                                    {entry.details}
                                  </p>
                              )}
                            </div>
                          </div>
                      ))}
                    </div>
                )}
              </CardBody>
            </Card>
        )}

        {/* Informations de restriction */}
        {(isReception || isAdmin) && (
            <div className="flex items-start gap-3 rounded-xl border border-gray-200 bg-gray-50 p-4">
              <AlertCircle
                  size={19}
                  className="mt-0.5 shrink-0 text-gray-500"
              />

              <div>
                <p className="text-sm font-medium text-gray-800">
                  {isReception
                      ? 'Accès Réception'
                      : 'Accès Administrateur'}
                </p>

                <p className="mt-1 text-sm text-gray-600">
                  {isReception
                      ? 'La Réception peut consulter ses dossiers encore affectés à son département et les transmettre vers un département autorisé. Elle ne peut pas consulter l’historique interne ni prendre de décision métier.'
                      : 'L’administrateur gère les comptes, les rôles et les départements. Il ne prend pas de décisions métier sur les dossiers.'}
                </p>
              </div>
            </div>
        )}
      </div>
  );
};

const InfoItem = ({ icon, label, value }) => (
    <div className="detail-info-item">
      <div className="detail-info-icon">
        {icon}
      </div>

      <div className="min-w-0">
        <p className="detail-info-label">
          {label}
        </p>

        <p className="detail-info-value">
          {value || 'Non renseigné'}
        </p>
      </div>
    </div>
);

export default DossierDetailsPage;
