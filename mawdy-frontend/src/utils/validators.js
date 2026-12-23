/*
 * MAWDY - Validateurs de Formulaires et Contrôles de Cohérence
 */

import {
  DOCUMENT_CATEGORY_CONFIG,
} from './constants';

// =====================================================
// VALIDATION DU FORMULAIRE DOSSIER
// =====================================================

export const validateDossierForm = (formData, file) => {
  const errors = {};

  if (!formData.dossierRef || !formData.dossierRef.trim()) {
    errors.dossierRef = 'La référence du dossier est obligatoire.';
  } else if (!/^DOS-\d{4}-\d+$/i.test(formData.dossierRef.trim())) {
    errors.dossierRef =
        'Format attendu : DOS-AAAA-XXXX (ex: DOS-2026-1042).';
  }

  if (!formData.invoiceNumber || !formData.invoiceNumber.trim()) {
    errors.invoiceNumber = 'Le numéro de facture est obligatoire.';
  }

  if (!formData.supplier || !formData.supplier.trim()) {
    errors.supplier = 'Le nom du fournisseur est obligatoire.';
  }

  if (formData.invoiceDate) {
    const invDate = new Date(formData.invoiceDate);
    const today = new Date();

    today.setHours(23, 59, 59, 999);

    if (invDate > today) {
      errors.invoiceDate = 'La date de facture ne peut pas être future.';
    }
  }

  if (
      formData.amount === undefined ||
      formData.amount === null ||
      formData.amount === ''
  ) {
    errors.amount = 'Le montant TTC est obligatoire.';
  } else if (
      isNaN(Number(formData.amount)) ||
      Number(formData.amount) <= 0
  ) {
    errors.amount = 'Le montant doit être un nombre strictement positif.';
  }

  if (!formData.description || !formData.description.trim()) {
    errors.description =
        "L'objet ou la description de la facture est obligatoire.";
  } else if (formData.description.trim().length < 5) {
    errors.description =
        'La description doit comporter au moins 5 caractères.';
  }

  // Chaque dossier a exactement UNE facture PDF à la création.
  if (!file) {
    errors.file =
        'Le fichier PDF de la facture originale est strictement obligatoire.';
  } else {
    const isPdf =
        file.type === 'application/pdf' ||
        file.name.toLowerCase().endsWith('.pdf');

    if (!isPdf) {
      errors.file =
          'La facture doit impérativement être un fichier au format PDF.';
    } else if (file.size > 10 * 1024 * 1024) {
      errors.file =
          'La taille maximale autorisée pour la facture est de 10 Mo.';
    }
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
};

// =====================================================
// VALIDATION DES DOCUMENTS JOINTS
// =====================================================

export const validateDocumentUpload = (file, categoryKey) => {
  if (!file) {
    return {
      isValid: false,
      error: 'Veuillez sélectionner un fichier.',
    };
  }

  const category = DOCUMENT_CATEGORY_CONFIG[categoryKey];

  if (!category) {
    return {
      isValid: false,
      error: 'Catégorie de document non reconnue.',
    };
  }

  const fileName = file.name.toLowerCase();
  const lastDotIndex = fileName.lastIndexOf('.');

  const extension =
      lastDotIndex >= 0 ? fileName.substring(lastDotIndex) : '';

  // Vérification de l'extension.
  if (!category.allowedExtensions.includes(extension)) {
    return {
      isValid: false,
      error: `Format incorrect pour ${category.label}. Extensions autorisées : ${category.allowedExtensions.join(', ')}.`,
    };
  }

  // Vérification MIME.
  // Certains navigateurs ou systèmes peuvent fournir un type vide.
  // Dans ce cas, l'extension reste vérifiée.
  if (
      file.type &&
      !category.allowedMimeTypes.includes(file.type.toLowerCase())
  ) {
    return {
      isValid: false,
      error: `Type de fichier invalide pour ${category.label}. Type attendu : ${category.allowedMimeTypes.join(', ')}.`,
    };
  }

  // Vérification de la taille.
  const maxSizeBytes = category.maxSizeMB * 1024 * 1024;

  if (file.size > maxSizeBytes) {
    return {
      isValid: false,
      error: `Fichier trop volumineux. La limite pour ${category.label} est de ${category.maxSizeMB} Mo.`,
    };
  }

  return {
    isValid: true,
    error: null,
  };
};