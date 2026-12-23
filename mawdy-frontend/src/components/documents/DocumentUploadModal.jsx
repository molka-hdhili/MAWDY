import React, { useState, useRef, useEffect } from 'react';

import {
  UploadCloud,
  CheckCircle,
  AlertCircle,
  X,
} from 'lucide-react';

import Modal from '../common/Modal';
import Button from '../common/Button';

import { DOCUMENT_CATEGORY_CONFIG } from '../../utils/constants';

import { useAuth } from '../../context/AuthContext';

import {
  canUploadJustificatif,
  canUploadSignature,
} from '../../utils/permissions';

import { validateDocumentUpload } from '../../utils/validators';

export const DocumentUploadModal = ({
                                      isOpen,
                                      onClose,
                                      dossier,
                                      onUploadSuccess,
                                    }) => {
  const { user } = useAuth();

  const fileInputRef = useRef(null);

  const [category, setCategory] = useState('JUSTIFICATIF');
  const [selectedFile, setSelectedFile] = useState(null);
  const [comment, setComment] = useState('');
  const [error, setError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  // Catégories autorisées pour l'utilisateur.
  const canJustif = canUploadJustificatif(user);
  const canSign = canUploadSignature(user, dossier);

  // Déterminer les catégories réellement disponibles.
  useEffect(() => {
    if (!isOpen) return;

    if (canJustif) {
      setCategory('JUSTIFICATIF');
    } else if (canSign) {
      setCategory('SIGNATURE');
    } else {
      setCategory('');
    }

    setSelectedFile(null);
    setComment('');
    setError(null);

    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  }, [isOpen, canJustif, canSign]);

  // Configuration correspondant à la catégorie sélectionnée.
  const currentCategoryConfig =
      DOCUMENT_CATEGORY_CONFIG[category];

  // Réinitialiser le champ fichier.
  const resetFileInput = () => {
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  // =====================================================
  // SELECTION DU FICHIER
  // =====================================================

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];

    if (!file) return;

    const validation = validateDocumentUpload(file, category);

    if (!validation.isValid) {
      setError(validation.error);
      setSelectedFile(null);
      resetFileInput();
      return;
    }

    setError(null);
    setSelectedFile(file);
  };

  // =====================================================
  // CHANGEMENT DE CATEGORIE
  // =====================================================

  const handleCategoryChange = (e) => {
    const newCategory = e.target.value;

    setCategory(newCategory);
    setSelectedFile(null);
    setError(null);

    resetFileInput();
  };

  // =====================================================
  // SUPPRESSION DU FICHIER SELECTIONNE
  // =====================================================

  const handleRemoveFile = () => {
    setSelectedFile(null);
    setError(null);
    resetFileInput();
  };

  // =====================================================
  // ENVOI DU DOCUMENT
  // =====================================================

  const handleSubmit = async (e) => {
    e?.preventDefault();

    if (!selectedFile) {
      setError('Veuillez sélectionner un fichier valide.');
      return;
    }

    // Vérification supplémentaire avant l'envoi.
    const validation = validateDocumentUpload(
        selectedFile,
        category
    );

    if (!validation.isValid) {
      setError(validation.error);
      setSelectedFile(null);
      resetFileInput();
      return;
    }

    setIsSubmitting(true);
    setError(null);

    try {
      await onUploadSuccess(category, selectedFile, comment);

      setSelectedFile(null);
      setComment('');
      setError(null);

      resetFileInput();

      onClose();
    } catch (err) {
      setError(
          err?.response?.data?.message ||
          err?.message ||
          "Une erreur est survenue lors de l'envoi du fichier."
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  // =====================================================
  // FERMETURE DU MODAL
  // =====================================================

  const handleClose = () => {
    if (isSubmitting) return;

    setSelectedFile(null);
    setComment('');
    setError(null);

    resetFileInput();

    onClose();
  };

  return (
      <Modal
          isOpen={isOpen}
          onClose={handleClose}
          title="Rattacher un document au dossier"
          icon={UploadCloud}
          footer={
            <>
              <Button
                  variant="secondary"
                  onClick={handleClose}
                  disabled={isSubmitting}
              >
                Annuler
              </Button>

              <Button
                  variant="primary"
                  onClick={handleSubmit}
                  loading={isSubmitting}
                  disabled={!selectedFile || isSubmitting}
              >
                Téléverser le document
              </Button>
            </>
          }
      >
        <form onSubmit={handleSubmit}>
          {/* Message d'erreur */}
          {error && (
              <div
                  style={{
                    padding: '0.75rem 1rem',
                    backgroundColor: 'var(--color-danger-bg)',
                    border: '1px solid var(--color-danger-border)',
                    borderRadius: 'var(--radius-sm)',
                    color: 'var(--color-danger)',
                    fontSize: '0.85rem',
                    display: 'flex',
                    alignItems: 'center',
                    gap: '0.5rem',
                    marginBottom: '1rem',
                  }}
              >
                <AlertCircle size={18} />
                <span>{error}</span>
              </div>
          )}

          {/* Sélection de la catégorie */}
          <div className="form-group">
            <label className="form-label required">
              Catégorie de document
            </label>

            <select
                className="form-control"
                value={category}
                onChange={handleCategoryChange}
                disabled={isSubmitting}
            >
              {canJustif && (
                  <option value="JUSTIFICATIF">
                    Pièce justificative (PDF - Services Généraux)
                  </option>
              )}

              {canSign && (
                  <option value="SIGNATURE">
                    Signature documentaire (JPEG - Service Responsable)
                  </option>
              )}

              {!canJustif && !canSign && (
                  <option value="" disabled>
                    Aucune catégorie autorisée pour votre profil
                  </option>
              )}
            </select>

            <span className="form-help">
            {category === 'SIGNATURE'
                ? 'Format requis : image JPG ou JPEG uniquement (maximum 5 Mo).'
                : 'Format requis : document PDF uniquement (maximum 10 Mo).'}
          </span>
          </div>

          {/* Zone de sélection du fichier */}
          <div className="form-group">
            <label className="form-label required">
              Fichier à téléverser
            </label>

            <input
                type="file"
                ref={fileInputRef}
                style={{ display: 'none' }}
                accept={currentCategoryConfig?.acceptMimeTypes || ''}
                onChange={handleFileChange}
                disabled={isSubmitting || !currentCategoryConfig}
            />

            {!selectedFile ? (
                <div
                    className={`file-dropzone ${error ? 'error' : ''}`}
                    onClick={() => {
                      if (!isSubmitting && currentCategoryConfig) {
                        fileInputRef.current?.click();
                      }
                    }}
                    role="button"
                    tabIndex={0}
                    onKeyDown={(e) => {
                      if (
                          (e.key === 'Enter' || e.key === ' ') &&
                          !isSubmitting &&
                          currentCategoryConfig
                      ) {
                        e.preventDefault();
                        fileInputRef.current?.click();
                      }
                    }}
                >
                  <UploadCloud
                      size={32}
                      style={{ color: 'var(--color-text-muted)' }}
                  />

                  <div
                      style={{
                        fontWeight: 600,
                        color: 'var(--color-text-main)',
                      }}
                  >
                    Cliquez pour choisir un fichier sur votre ordinateur
                  </div>

                  <div
                      style={{
                        fontSize: '0.75rem',
                        color: 'var(--color-text-muted)',
                      }}
                  >
                    {currentCategoryConfig
                        ? `${currentCategoryConfig.label} (${currentCategoryConfig.allowedExtensions.join(', ')})`
                        : 'Aucun format disponible'}
                  </div>
                </div>
            ) : (
                <div className="file-selected-box">
                  <div
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: '0.5rem',
                        minWidth: 0,
                      }}
                  >
                    <CheckCircle
                        size={18}
                        style={{ color: 'var(--color-emerald)' }}
                    />

                    <div style={{ minWidth: 0 }}>
                      <div
                          style={{
                            fontWeight: 600,
                            fontSize: '0.85rem',
                            overflowWrap: 'anywhere',
                          }}
                      >
                        {selectedFile.name}
                      </div>

                      <div
                          style={{
                            fontSize: '0.75rem',
                            color: 'var(--color-text-muted)',
                          }}
                      >
                        {(selectedFile.size / 1024).toFixed(1)} Ko
                      </div>
                    </div>
                  </div>

                  <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={handleRemoveFile}
                      disabled={isSubmitting}
                      aria-label="Retirer le fichier sélectionné"
                  >
                    <X size={14} />
                  </button>
                </div>
            )}
          </div>

          {/* Commentaire optionnel */}
          <div
              className="form-group"
              style={{ marginBottom: 0 }}
          >
            <label className="form-label">
              Commentaire ou observation
            </label>

            <textarea
                className="form-control"
                rows={3}
                placeholder="Ex : Document visé après vérification du bon de commande..."
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                disabled={isSubmitting}
            />
          </div>
        </form>
      </Modal>
  );
};

export default DocumentUploadModal;