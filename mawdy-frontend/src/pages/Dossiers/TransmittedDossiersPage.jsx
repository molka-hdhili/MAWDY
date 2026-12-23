import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Building2, Eye, RefreshCw, Search, Send } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import dossierService from '../../services/dossierService';
import DossierStatusBadge from '../../components/dossiers/DossierStatusBadge';
import Button from '../../components/common/Button';
import { DEPARTEMENTS, STATUS_CONFIG } from '../../utils/constants';
import { formatCurrency, formatDateTime } from '../../utils/formatters';

const ACTION_LABELS = {
  CREATION: 'Création',
  TRANSMISSION: 'Transmission',
  VALIDER: 'Validation',
  REJETER: 'Rejet / Retour',
  PRISE_EN_CHARGE: 'Prise en charge',
  LIBERATION: 'Libération',
  ARCHIVAGE: 'Archivage',
  AJOUT_DOCUMENT: 'Ajout pièce jointe',
  AJOUT_SIGNATURE: 'Signature',
};

const TransmittedDossiersPage = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState({
    search: '',
    department: 'ALL',
    status: 'ALL',
    dateFrom: '',
    dateTo: '',
  });

  const fetchTransmitted = useCallback(async (silent = false) => {
    if (!user) return;
    if (!silent) setLoading(true);
    try {
      const dossiers = await dossierService.getTransmittedDossiers(user);
      setRows(Array.isArray(dossiers) ? dossiers : []);
      setError('');
    } catch (e) {
      setError(e.message || 'Impossible de charger les dossiers transmis.');
    } finally {
      if (!silent) setLoading(false);
    }
  }, [user]);

  useEffect(() => {
    fetchTransmitted();
    const timer = window.setInterval(() => fetchTransmitted(true), 15000);
    return () => window.clearInterval(timer);
  }, [fetchTransmitted]);

  const filtered = useMemo(() => {
    const q = filters.search.trim().toLowerCase();
    return rows.filter((d) => {
      if (q) {
        const matchesQuery = [
          d.nomDossier,
          d.numeroFacture,
          d.fournisseur,
          d.departementActuel,
          d.departementEmetteur,
          d.dernierActeurNom,
        ].some((v) => String(v || '').toLowerCase().includes(q));
        if (!matchesQuery) return false;
      }

      if (
        filters.department !== 'ALL' &&
        String(d.departementActuelId) !== String(filters.department)
      ) {
        return false;
      }

      if (filters.status !== 'ALL') {
        const currentStatut = String(d.statutId ?? d.statut ?? '');
        if (currentStatut !== String(filters.status)) return false;
      }

      const refDate = d.dateEntreeDepartement || d.dateCreation;
      if (filters.dateFrom && refDate) {
        if (new Date(refDate) < new Date(filters.dateFrom)) return false;
      }
      if (filters.dateTo && refDate) {
        const end = new Date(filters.dateTo);
        end.setHours(23, 59, 59, 999);
        if (new Date(refDate) > end) return false;
      }

      return true;
    });
  }, [rows, filters]);

  return (
    <section>
      <div className="page-header-row">
        <div>
          <h2 style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--color-text-main)', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Send size={20} style={{ color: 'var(--color-primary)' }} />
            Dossiers transmis
          </h2>
          <p style={{ color: 'var(--color-text-muted)', fontSize: '0.85rem' }}>
            Suivi en temps réel des dossiers transmis par votre département : localisation actuelle, date de réception et dernière action.
          </p>
        </div>

        <Button
          variant="secondary"
          icon={RefreshCw}
          onClick={() => fetchTransmitted()}
          disabled={loading}
        >
          Actualiser
        </Button>
      </div>

      <div className="filter-bar-card">
        <div style={{ display: 'grid', gridTemplateColumns: '2fr 1.2fr 1.2fr 1fr 1fr auto', gap: '0.75rem', alignItems: 'end' }}>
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
            <label className="form-label">Département actuel</label>
            <select
              className="form-control"
              value={filters.department}
              onChange={(e) => setFilters((p) => ({ ...p, department: e.target.value }))}
            >
              <option value="ALL">Tous les départements</option>
              {DEPARTEMENTS.map((dept) => (
                <option key={dept.id} value={dept.id}>
                  {dept.nom}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Statut actuel</label>
            <select
              className="form-control"
              value={filters.status}
              onChange={(e) => setFilters((p) => ({ ...p, status: e.target.value }))}
            >
              <option value="ALL">Tous les statuts</option>
              {Object.entries(STATUS_CONFIG).map(([id, cfg]) => (
                <option key={id} value={id}>
                  {cfg.label}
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
            onClick={() => setFilters({ search: '', department: 'ALL', status: 'ALL', dateFrom: '', dateTo: '' })}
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
            Chargement des dossiers transmis...
          </div>
        ) : filtered.length === 0 ? (
          <div style={{ padding: '3rem', textAlign: 'center', color: 'var(--color-text-muted)' }}>
            Aucun dossier transmis ne correspond à vos critères.
          </div>
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th>Réf. Dossier</th>
                <th>Facture & Fournisseur</th>
                <th>Département émetteur</th>
                <th>Département actuel</th>
                <th>Réception dép. actuel</th>
                <th>État actuel</th>
                <th>Dernière action</th>
                <th>Employé</th>
                <th style={{ textAlign: 'right' }}>Détails</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((d) => (
                <tr key={d.dossierId}>
                  <td>
                    <span
                      style={{ fontWeight: 700, color: 'var(--color-primary)', cursor: 'pointer' }}
                      onClick={() => navigate(`/dossiers/${d.dossierId}`)}
                    >
                      {d.nomDossier || `Dossier #${d.dossierId}`}
                    </span>
                  </td>
                  <td>
                    <div style={{ fontWeight: 600, color: 'var(--color-text-main)' }}>
                      {d.numeroFacture || '—'}
                    </div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                      {d.fournisseur || '—'} {d.montant != null ? `• ${formatCurrency(d.montant, d.devise || 'TND')}` : ''}
                    </div>
                  </td>
                  <td>
                    <span style={{ fontSize: '0.82rem', color: 'var(--color-text-secondary)' }}>
                      {d.departementEmetteur || d.departementOrigine || '—'}
                    </span>
                  </td>
                  <td>
                    <span
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '0.35rem',
                        backgroundColor: 'var(--color-bg-secondary)',
                        padding: '0.2rem 0.55rem',
                        borderRadius: 'var(--radius-sm)',
                        fontSize: '0.775rem',
                        fontWeight: 600,
                      }}
                    >
                      <Building2 size={13} style={{ color: 'var(--color-primary)' }} />
                      {d.nomDepartementActuel || d.departementActuel || '—'}
                    </span>
                  </td>
                  <td style={{ whiteSpace: 'nowrap', fontSize: '0.82rem', color: 'var(--color-text-secondary)' }}>
                    {d.dateEntreeDepartement ? formatDateTime(d.dateEntreeDepartement) : '—'}
                  </td>
                  <td>
                    <DossierStatusBadge status={d.statutId ?? d.statut} />
                  </td>
                  <td>
                    <span style={{ fontSize: '0.82rem', fontWeight: 600 }}>
                      {ACTION_LABELS[d.derniereAction] || d.derniereAction || '—'}
                    </span>
                    {d.derniereActionDate && (
                      <div style={{ fontSize: '0.72rem', color: 'var(--color-text-muted)' }}>
                        {formatDateTime(d.derniereActionDate)}
                      </div>
                    )}
                  </td>
                  <td style={{ fontSize: '0.82rem', color: 'var(--color-text-secondary)' }}>
                    {d.dernierActeurNom || '—'}
                  </td>
                  <td style={{ textAlign: 'right' }}>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => navigate(`/dossiers/${d.dossierId}`)}
                    >
                      <Eye size={14} />
                      <span>Consulter</span>
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
};

export default TransmittedDossiersPage;
