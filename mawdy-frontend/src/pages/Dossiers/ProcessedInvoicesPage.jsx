import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckSquare, Eye, RefreshCw, Search } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import dossierService from '../../services/dossierService';
import DossierStatusBadge from '../../components/dossiers/DossierStatusBadge';
import Button from '../../components/common/Button';
import { formatCurrency, formatDateTime } from '../../utils/formatters';

const ACTION_CONFIG = {
  CREATION: { label: 'Création', bg: '#EFF6FF', color: '#1D4ED8' },
  TRANSMISSION: { label: 'Transmission', bg: '#ECFEFF', color: '#0E7490' },
  VALIDER: { label: 'Validation', bg: '#ECFDF5', color: '#047857' },
  REJETER: { label: 'Rejet / Retour', bg: '#FEF2F2', color: '#B91C1C' },
  ARCHIVAGE: { label: 'Archivage', bg: '#F1F5F9', color: '#334155' },
};

const ProcessedInvoicesPage = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState({
    search: '',
    action: 'ALL',
    dateFrom: '',
    dateTo: '',
  });

  const fetchProcessed = useCallback(async (silent = false) => {
    if (!user) return;
    if (!silent) setLoading(true);
    try {
      const data = await dossierService.getProcessedInvoices(user);
      setItems(Array.isArray(data) ? data : []);
      setError('');
    } catch (e) {
      setError(e.message || 'Impossible de charger vos factures traitées.');
    } finally {
      if (!silent) setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    fetchProcessed();
    const timer = window.setInterval(() => fetchProcessed(true), 15000);
    return () => window.clearInterval(timer);
  }, [fetchProcessed]);

  const filtered = useMemo(() => {
    const q = filters.search.trim().toLowerCase();
    return items.filter((item) => {
      if (q) {
        const matchesQuery = [
          item.nomDossier,
          item.numeroFacture,
          item.fournisseur,
          item.departementTraitement,
          item.departementDestinataire,
        ].some((v) => String(v || '').toLowerCase().includes(q));
        if (!matchesQuery) return false;
      }

      if (filters.action !== 'ALL' && String(item.action) !== filters.action) {
        return false;
      }

      if (filters.dateFrom && item.dateTraitement) {
        if (new Date(item.dateTraitement) < new Date(filters.dateFrom)) return false;
      }
      if (filters.dateTo && item.dateTraitement) {
        const end = new Date(filters.dateTo);
        end.setHours(23, 59, 59, 999);
        if (new Date(item.dateTraitement) > end) return false;
      }

      return true;
    });
  }, [items, filters]);

  return (
    <section>
      <div className="page-header-row">
        <div>
          <h2 style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--color-text-main)', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <CheckSquare size={20} style={{ color: 'var(--color-primary)' }} />
            Factures traitées
          </h2>
          <p style={{ color: 'var(--color-text-muted)', fontSize: '0.85rem' }}>
            Historique personnel de toutes les factures et dossiers sur lesquels vous êtes intervenu.
          </p>
        </div>

        <Button
          variant="secondary"
          icon={RefreshCw}
          onClick={() => fetchProcessed()}
          disabled={loading}
        >
          Actualiser
        </Button>
      </div>

      <div className="filter-bar-card">
        <div style={{ display: 'grid', gridTemplateColumns: '2fr 1.3fr 1fr 1fr auto', gap: '0.75rem', alignItems: 'end' }}>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Recherche</label>
            <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
              <Search size={16} style={{ position: 'absolute', left: '10px', color: 'var(--color-text-muted)' }} />
              <input
                type="text"
                className="form-control"
                style={{ paddingLeft: '2.2rem' }}
                value={filters.search}
                onChange={(e) => setFilters((p) => ({ ...p, search: e.target.value }))}
                placeholder="Réf. dossier, N° facture, fournisseur..."
              />
            </div>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Action effectuée</label>
            <select
              className="form-control"
              value={filters.action}
              onChange={(e) => setFilters((p) => ({ ...p, action: e.target.value }))}
            >
              <option value="ALL">Toutes les actions</option>
              <option value="VALIDER">Validation</option>
              <option value="REJETER">Rejet / Retour</option>
              <option value="TRANSMISSION">Transmission</option>
              <option value="ARCHIVAGE">Archivage</option>
              <option value="CREATION">Création</option>
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Du</label>
            <input
              type="date"
              className="form-control"
              value={filters.dateFrom}
              onChange={(e) => setFilters((p) => ({ ...p, dateFrom: e.target.value }))}
            />
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Au</label>
            <input
              type="date"
              className="form-control"
              value={filters.dateTo}
              onChange={(e) => setFilters((p) => ({ ...p, dateTo: e.target.value }))}
            />
          </div>

          <Button
            variant="secondary"
            onClick={() => setFilters({ search: '', action: 'ALL', dateFrom: '', dateTo: '' })}
            style={{ height: '38px' }}
          >
            Réinitialiser
          </Button>
        </div>
      </div>

      {error && (
        <div role="alert" style={{ padding: '0.85rem 1rem', marginBottom: '1rem', borderRadius: 'var(--radius-sm)', backgroundColor: 'var(--color-danger-bg)', color: 'var(--color-danger)' }}>
          {error}
        </div>
      )}

      <div className="table-container">
        {loading ? (
          <div style={{ padding: '3rem', textAlign: 'center', color: 'var(--color-text-muted)' }}>
            Chargement de votre historique de traitement...
          </div>
        ) : filtered.length === 0 ? (
          <div style={{ padding: '3rem', textAlign: 'center', color: 'var(--color-text-muted)' }}>
            Aucune facture traitée trouvée.
          </div>
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th>Réf. Dossier</th>
                <th>Facture & Fournisseur</th>
                <th>Prise en charge</th>
                <th>Date de traitement</th>
                <th>Dépt. traitement</th>
                <th>Action effectuée</th>
                <th>État résultant</th>
                <th>Dépt. destinataire</th>
                <th style={{ textAlign: 'right' }}>Détails</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((item) => {
                const actionCfg = ACTION_CONFIG[item.action] || { label: item.action, bg: '#F3F4F6', color: '#374151' };
                return (
                  <tr key={item.historiqueId}>
                    <td>
                      <span
                        style={{ fontWeight: 700, color: 'var(--color-primary)', cursor: 'pointer' }}
                        onClick={() => navigate(`/dossiers/${item.dossierId}`)}
                      >
                        {item.nomDossier || `Dossier #${item.dossierId}`}
                      </span>
                    </td>
                    <td>
                      <div style={{ fontWeight: 600, color: 'var(--color-text-main)' }}>
                        {item.numeroFacture || '—'}
                      </div>
                      <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                        {item.fournisseur || '—'} {item.montant != null ? `• ${formatCurrency(item.montant, item.devise || 'TND')}` : ''}
                      </div>
                    </td>
                    <td style={{ whiteSpace: 'nowrap', fontSize: '0.8rem', color: 'var(--color-text-secondary)' }}>
                      {item.datePriseEnCharge ? formatDateTime(item.datePriseEnCharge) : '—'}
                    </td>
                    <td style={{ whiteSpace: 'nowrap', fontSize: '0.8rem', color: 'var(--color-text-secondary)' }}>
                      {item.dateTraitement ? formatDateTime(item.dateTraitement) : '—'}
                    </td>
                    <td style={{ fontSize: '0.82rem', fontWeight: 500 }}>
                      {item.departementTraitement || '—'}
                    </td>
                    <td>
                      <span
                        style={{
                          display: 'inline-block',
                          padding: '0.2rem 0.55rem',
                          borderRadius: 'var(--radius-sm)',
                          backgroundColor: actionCfg.bg,
                          color: actionCfg.color,
                          fontSize: '0.775rem',
                          fontWeight: 700,
                        }}
                      >
                        {actionCfg.label}
                      </span>
                    </td>
                    <td>
                      <DossierStatusBadge status={item.statutResultantId ?? item.statutResultant} />
                    </td>
                    <td style={{ fontSize: '0.82rem', color: 'var(--color-text-secondary)' }}>
                      {item.departementDestinataire || '—'}
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => navigate(`/dossiers/${item.dossierId}`)}
                      >
                        <Eye size={14} />
                        <span>Consulter</span>
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
};

export default ProcessedInvoicesPage;
