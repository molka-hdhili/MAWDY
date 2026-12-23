import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, RefreshCw, Eye, AlertCircle, History, ArrowRight } from 'lucide-react';
import workflowService from '../../services/workflowService';
import Button from '../../components/common/Button';
import Pagination from '../../components/common/Pagination';
import { formatDateTime } from '../../utils/formatters';

const ACTION_BADGE_STYLES = {
  CREATION: { bg: '#EFF6FF', color: '#1D4ED8' },
  MODIFICATION: { bg: '#F5F3FF', color: '#6D28D9' },
  PRISE_EN_CHARGE: { bg: '#FEF3C7', color: '#B45309' },
  LIBERATION: { bg: '#F3F4F6', color: '#4B5563' },
  TRANSMISSION: { bg: '#ECFEFF', color: '#0E7490' },
  VALIDER: { bg: '#ECFDF5', color: '#047857' },
  VALIDATION: { bg: '#ECFDF5', color: '#047857' },
  REJETER: { bg: '#FEF2F2', color: '#B91C1C' },
  REJET: { bg: '#FEF2F2', color: '#B91C1C' },
  AJOUT_SIGNATURE: { bg: '#EEF2FF', color: '#4338CA' },
  AJOUT_DOCUMENT: { bg: '#F0F9FF', color: '#0369A1' },
  PAIEMENT: { bg: '#F0FDF4', color: '#15803D' },
  ARCHIVAGE: { bg: '#F1F5F9', color: '#334155' },
};

const INITIAL_FILTERS = {
  search: '',
  action: 'ALL',
  utilisateurId: 'ALL',
  serviceId: 'ALL',
  dateFrom: '',
  dateTo: '',
  page: 1,
  size: 20,
};

export const HistoryPage = () => {
  const navigate = useNavigate();

  const [historyData, setHistoryData] = useState({
    items: [],
    total: 0,
    page: 1,
    size: 20,
    totalPages: 1,
    availableUsers: [],
    availableServices: [],
    availableActions: [],
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState(INITIAL_FILTERS);

  const fetchHistory = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await workflowService.getGlobalHistory(filters);
      setHistoryData({
        items: Array.isArray(data?.items) ? data.items : [],
        total: Number(data?.total ?? 0),
        page: Number(data?.page ?? filters.page),
        size: Number(data?.size ?? filters.size),
        totalPages: Number(data?.totalPages ?? 1),
        availableUsers: Array.isArray(data?.availableUsers) ? data.availableUsers : [],
        availableServices: Array.isArray(data?.availableServices) ? data.availableServices : [],
        availableActions: Array.isArray(data?.availableActions) ? data.availableActions : [],
      });
    } catch (err) {
      console.error('Erreur chargement historique:', err);
      setError(
        err?.userMessage ||
          err?.message ||
          "Impossible de charger l'historique depuis le serveur."
      );
      setHistoryData((prev) => ({ ...prev, items: [], total: 0, totalPages: 1 }));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    fetchHistory();
  }, [fetchHistory]);

  const handleFilterChange = (key, value) => {
    setFilters((prev) => ({
      ...prev,
      [key]: value,
      page: 1,
    }));
  };

  const handleResetFilters = () => {
    setFilters(INITIAL_FILTERS);
  };

  return (
    <div>
      <div className="page-header-row">
        <div>
          <h2
            style={{
              fontSize: '1.25rem',
              fontWeight: 700,
              color: 'var(--color-text-main)',
              display: 'flex',
              alignItems: 'center',
              gap: '0.5rem',
            }}
          >
            <History size={20} style={{ color: 'var(--color-primary)' }} />
            Journal d'Audit &amp; Historique des Activités
          </h2>
          <p style={{ color: 'var(--color-text-muted)', fontSize: '0.85rem' }}>
            Suivi chronologique complet des opérations effectuées sur les factures et dossiers ({historyData.total} activité{historyData.total > 1 ? 's' : ''}).
          </p>
        </div>

        <Button variant="secondary" icon={RefreshCw} onClick={fetchHistory} disabled={loading}>
          Actualiser
        </Button>
      </div>

      {/* Barre de Filtres */}
      <div className="filter-bar-card">
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))',
            gap: '0.85rem',
            alignItems: 'end',
          }}
        >
          <div className="form-group" style={{ marginBottom: 0, gridColumn: 'span 2' }}>
            <label className="form-label">Recherche</label>
            <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
              <Search
                size={16}
                style={{ position: 'absolute', left: '10px', color: 'var(--color-text-muted)' }}
              />
              <input
                type="text"
                className="form-control"
                style={{ paddingLeft: '2.25rem' }}
                placeholder="Utilisateur, n° facture, dossier, action..."
                value={filters.search}
                onChange={(e) => handleFilterChange('search', e.target.value)}
              />
            </div>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Type d'action</label>
            <select
              className="form-control"
              value={filters.action}
              onChange={(e) => handleFilterChange('action', e.target.value)}
            >
              <option value="ALL">Toutes les actions</option>
              {historyData.availableActions.map((act) => (
                <option key={act.code} value={act.code}>
                  {act.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Utilisateur</label>
            <select
              className="form-control"
              value={filters.utilisateurId}
              onChange={(e) => handleFilterChange('utilisateurId', e.target.value)}
            >
              <option value="ALL">Tous les utilisateurs</option>
              {historyData.availableUsers.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Service</label>
            <select
              className="form-control"
              value={filters.serviceId}
              onChange={(e) => handleFilterChange('serviceId', e.target.value)}
            >
              <option value="ALL">Tous les services</option>
              {historyData.availableServices.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Du</label>
            <input
              type="date"
              className="form-control"
              value={filters.dateFrom}
              onChange={(e) => handleFilterChange('dateFrom', e.target.value)}
            />
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Au</label>
            <input
              type="date"
              className="form-control"
              value={filters.dateTo}
              onChange={(e) => handleFilterChange('dateTo', e.target.value)}
            />
          </div>

          <div>
            <Button
              variant="secondary"
              onClick={handleResetFilters}
              style={{ width: '100%', height: '38px' }}
            >
              Réinitialiser
            </Button>
          </div>
        </div>
      </div>

      {error && (
        <div
          role="alert"
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.6rem',
            padding: '0.9rem 1rem',
            marginBottom: '1rem',
            borderRadius: 'var(--radius-sm)',
            backgroundColor: '#FEF2F2',
            color: '#B91C1C',
            border: '1px solid #FECACA',
          }}
        >
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {/* Table du Journal d'Audit */}
      <div className="table-container">
        {loading ? (
          <div style={{ padding: '3rem', textAlign: 'center', color: 'var(--color-text-muted)' }}>
            Chargement de l'historique depuis Oracle...
          </div>
        ) : historyData.items.length === 0 ? (
          <div style={{ padding: '3.5rem 2rem', textAlign: 'center' }}>
            <p style={{ fontWeight: 600, color: 'var(--color-text-main)' }}>
              Aucune activité trouvée dans l'historique.
            </p>
            <p style={{ fontSize: '0.85rem', color: 'var(--color-text-muted)', marginTop: '0.3rem' }}>
              Ajustez vos filtres ou effectuez une action sur une facture pour la voir apparaître ici.
            </p>
          </div>
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th>Date et heure</th>
                <th>Utilisateur</th>
                <th>Action</th>
                <th>Facture</th>
                <th>Service</th>
                <th>Détails</th>
              </tr>
            </thead>
            <tbody>
              {historyData.items.map((h, idx) => {
                const badgeStyle = ACTION_BADGE_STYLES[h.action] || {
                  bg: 'var(--color-bg-secondary)',
                  color: 'var(--color-text-main)',
                };

                return (
                  <tr key={h.id ?? `${h.sourceType}-${idx}`}>
                    <td style={{ color: 'var(--color-text-muted)', whiteSpace: 'nowrap', fontSize: '0.82rem' }}>
                      {formatDateTime(h.dateAction)}
                    </td>

                    <td>
                      <div style={{ fontWeight: 600, color: 'var(--color-text-main)' }}>
                        {h.utilisateurNom || 'Système'}
                      </div>
                      {h.utilisateurRole && (
                        <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                          {h.utilisateurRole}
                        </div>
                      )}
                    </td>

                    <td>
                      <span
                        style={{
                          display: 'inline-block',
                          padding: '0.22rem 0.55rem',
                          borderRadius: 'var(--radius-sm)',
                          backgroundColor: badgeStyle.bg,
                          color: badgeStyle.color,
                          fontWeight: 700,
                          fontSize: '0.76rem',
                        }}
                      >
                        {h.actionLabel || h.action}
                      </span>
                      {(h.ancienStatut || h.nouveauStatut) && (
                        <div
                          style={{
                            fontSize: '0.73rem',
                            color: 'var(--color-text-muted)',
                            marginTop: '0.25rem',
                            display: 'flex',
                            alignItems: 'center',
                            gap: '0.25rem',
                            flexWrap: 'wrap',
                          }}
                        >
                          <span>{h.ancienStatut || 'Initial'}</span>
                          <ArrowRight size={11} />
                          <span style={{ fontWeight: 600, color: 'var(--color-text-secondary)' }}>
                            {h.nouveauStatut || '-'}
                          </span>
                        </div>
                      )}
                    </td>

                    <td>
                      {h.dossierId ? (
                        <span
                          style={{
                            fontWeight: 700,
                            color: 'var(--color-primary)',
                            cursor: 'pointer',
                          }}
                          onClick={() => navigate(`/dossiers/${h.dossierId}`)}
                        >
                          {h.numeroFacture || h.nomDossier || `Dossier #${h.dossierId}`}
                        </span>
                      ) : (
                        <span style={{ fontWeight: 600 }}>
                          {h.numeroFacture || h.nomDossier || '-'}
                        </span>
                      )}
                      <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                        {[h.nomDossier, h.fournisseur].filter(Boolean).join(' • ') || '-'}
                      </div>
                    </td>

                    <td>
                      <div style={{ fontWeight: 600, fontSize: '0.82rem', color: 'var(--color-text-secondary)' }}>
                        {h.serviceNom || '-'}
                      </div>
                      {h.departementSource && h.departementDestination && (
                        <div
                          style={{
                            fontSize: '0.73rem',
                            color: 'var(--color-text-muted)',
                            display: 'flex',
                            alignItems: 'center',
                            gap: '0.25rem',
                            marginTop: '0.15rem',
                          }}
                        >
                          <span>{h.departementSource}</span>
                          <span>→</span>
                          <strong>{h.departementDestination}</strong>
                        </div>
                      )}
                    </td>

                    <td style={{ maxWidth: '320px' }}>
                      <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: '0.5rem' }}>
                        <div
                          style={{
                            fontSize: '0.8rem',
                            color: 'var(--color-text-secondary)',
                            whiteSpace: 'pre-wrap',
                            flex: 1,
                          }}
                        >
                          {h.details || '-'}
                        </div>
                        {h.dossierId && (
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => navigate(`/dossiers/${h.dossierId}`)}
                            title="Ouvrir le dossier"
                            style={{ flexShrink: 0 }}
                          >
                            <Eye size={13} />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>

      <Pagination
        currentPage={historyData.page}
        totalPages={historyData.totalPages}
        totalItems={historyData.total}
        pageSize={historyData.size}
        onPageChange={(newPage) => setFilters((prev) => ({ ...prev, page: newPage }))}
      />
    </div>
  );
};

export default HistoryPage;
