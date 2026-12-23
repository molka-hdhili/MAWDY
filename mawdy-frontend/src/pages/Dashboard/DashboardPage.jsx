import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';

import {
    FolderKanban,
    Clock,
    CheckCircle2,
    XCircle,
    PlusCircle,
    Building2,
    FileText,
    ArrowRight,
} from 'lucide-react';

import { useAuth } from '../../context/AuthContext';

import {
    isReception,
    isFinance,
    isAdmin,
} from '../../utils/permissions';

import dossierService from '../../services/dossierService';
import workflowService from '../../services/workflowService';
import apiClient from '../../services/api';

import Button from '../../components/common/Button';

import {
    Card,
    CardHeader,
    CardBody,
} from '../../components/common/Card';

import DossierStatusBadge from '../../components/dossiers/DossierStatusBadge';

import {
    formatCurrency,
    formatDate,
} from '../../utils/formatters';

/* ============================================================
   HELPERS
============================================================ */

const getDocument = (dossier) =>
    dossier?.document ?? dossier?.documents?.[0] ?? null;

const getStatus = (dossier) =>
    Number(
        getDocument(dossier)?.statutId ??
        dossier?.statutId ??
        dossier?.statut?.statutId ??
        dossier?.statut
    );

const normalizeFinanceFunction = (value) =>
    String(value ?? '')
        .trim()
        .toUpperCase();

const formatCurrencyGroups = (amountsByCurrency) => {
    if (!amountsByCurrency || typeof amountsByCurrency !== 'object') {
        return '—';
    }

    const entries = Object.entries(amountsByCurrency);

    if (!entries.length) return '—';

    return entries
        .map(([currency, amount]) =>
            currency === 'NON RENSEIGNÉE'
                ? `${formatCurrency(Number(amount) || 0)} (devise non renseignée)`
                : formatCurrency(Number(amount) || 0, currency)
        )
        .join(' · ');
};

const financeWorkflowStatusLabel = (document, dossier) => {
    if (
        Number(document?.statutId) === 23 &&
        Number(document?.departementActuelId) === 6
    ) {
        if (
            String(dossier?.statut ?? '').trim().toUpperCase() ===
            'EN_ATTENTE_ARCHIVAGE'
        ) {
            return 'Validée définitivement — En attente d’archivage par le Responsable paiement';
        }

        return 'Validé par Controller — En attente de décision du Responsable paiement';
    }

    return undefined;
};

/* ============================================================
   COMPOSANTS
============================================================ */

const DashboardHero = ({
    title,
    description,
    variant = 'default',
    action,
}) => (
    <section className={`dashboard-hero dashboard-hero--${variant}`}>
        <div className="dashboard-hero-content">
            <div className="dashboard-hero-heading">
                <span className="dashboard-hero-indicator" />
                <h2>{title}</h2>
            </div>

            {description && (
                <p className="dashboard-hero-description">
                    {description}
                </p>
            )}
        </div>

        {action && (
            <div className="dashboard-hero-action">
                {action}
            </div>
        )}
    </section>
);

const StatCard = ({
    label,
    value,
    icon: Icon,
    color = 'primary',
}) => (
    <div className={`stat-card stat-card--${color}`}>
        <div className="stat-icon-wrapper">
            <Icon size={21} strokeWidth={2} />
        </div>

        <div className="stat-info">
            <span className="stat-label">{label}</span>
            <span className="stat-value">{value ?? '—'}</span>
        </div>
    </div>
);

const EmptyState = ({ children }) => (
    <div className="dashboard-empty-state">
        <div className="dashboard-empty-icon">
            <FolderKanban size={24} />
        </div>
        <p>{children}</p>
    </div>
);

const DashboardTable = ({ children }) => (
    <div className="dashboard-table-container">
        <table className="data-table">
            {children}
        </table>
    </div>
);

const TableAction = ({ onClick, children = 'Consulter' }) => (
    <Button
        variant="secondary"
        size="sm"
        onClick={onClick}
    >
        {children}
        <ArrowRight size={14} />
    </Button>
);

/* ============================================================
   DASHBOARD PRINCIPAL
============================================================ */

export const DashboardPage = () => {
    const navigate = useNavigate();
    const { user } = useAuth();

    const [dossiers, setDossiers] = useState([]);
    const [loading, setLoading] = useState(true);
    const [financeStats, setFinanceStats] = useState(null);
    const [financeStatsError, setFinanceStatsError] = useState('');
    const [historySummary, setHistorySummary] = useState(null);

    const estReception = isReception(user);
    const estFinance = isFinance(user);
    const estAdmin = isAdmin(user);

    /* ========================================================
       CHARGEMENT DES DONNÉES
    ======================================================== */

    useEffect(() => {
        let active = true;

        const fetchData = async () => {
            if (!user) {
                setDossiers([]);
                setFinanceStats(null);
                setFinanceStatsError('');
                if (historySummaryResult.status === 'fulfilled') {
                setHistorySummary(historySummaryResult.value ?? null);
            } else {
                setHistorySummary(null);
            }

            setLoading(false);
                return;
            }

            setLoading(true);
            setFinanceStatsError('');

            const results = await Promise.allSettled([
                dossierService.getDossiers(user),

                isReception(user)
                    ? dossierService.getTransmittedByReception(user)
                    : Promise.resolve([]),

                isFinance(user)
                    ? apiClient.get('/finance/stats')
                    : Promise.resolve(null),

                !isReception(user) && !isAdmin(user)
                    ? workflowService.getHistorySummary()
                    : Promise.resolve(null),
            ]);

            if (!active) return;

            const dossiersResult = results[0];
            const transmittedResult = results[1];
            const statsResult = results[2];
            const historySummaryResult = results[3];

            const activeDossiers =
                dossiersResult.status === 'fulfilled' &&
                Array.isArray(dossiersResult.value)
                    ? dossiersResult.value
                    : [];

            const submittedDossiers =
                transmittedResult.status === 'fulfilled' &&
                Array.isArray(transmittedResult.value)
                    ? transmittedResult.value
                    : [];

            const uniqueDossiers = new Map();

            [...activeDossiers, ...submittedDossiers].forEach((dossier) => {
                const id = dossier.dossierId ?? dossier.id;

                if (id != null) {
                    uniqueDossiers.set(String(id), dossier);
                }
            });

            setDossiers([...uniqueDossiers.values()]);

            if (dossiersResult.status === 'rejected') {
                console.error(
                    'Erreur chargement dossiers:',
                    dossiersResult.reason
                );
            }

            if (
                isReception(user) &&
                transmittedResult.status === 'rejected'
            ) {
                console.error(
                    'Erreur chargement dossiers transmis:',
                    transmittedResult.reason
                );
            }

            if (isFinance(user)) {
                if (statsResult.status === 'fulfilled') {
                    setFinanceStats(
                        statsResult.value?.data ?? statsResult.value ?? null
                    );
                } else {
                    setFinanceStats(null);

                    setFinanceStatsError(
                        statsResult.reason?.userMessage ||
                        statsResult.reason?.message ||
                        'Impossible de récupérer les statistiques Finance.'
                    );

                    console.error(
                        'Erreur statistiques Finance:',
                        statsResult.reason
                    );
                }
            } else {
                setFinanceStats(null);
            }

            if (historySummaryResult.status === 'fulfilled') {
                setHistorySummary(historySummaryResult.value ?? null);
            } else {
                setHistorySummary(null);
            }

            setLoading(false);
        };

        fetchData();
        const timer = window.setInterval(fetchData, 15000);

        return () => {
            active = false;
            window.clearInterval(timer);
        };
    }, [user]);

    /* ============================================================
       1. DASHBOARD RÉCEPTION
    ============================================================ */

    if (estReception && !estAdmin) {
        const dossiersATraiter = dossiers.filter(
            (d) => d.typeRelation === 'AFFECTE'
        );

        const dossiersSoumis = dossiers.filter(
            (d) => d.typeRelation === 'TRANSMIS'
        );

        const dossiersFinalises = dossiersSoumis.filter((d) =>
            [27, 28].includes(getStatus(d))
        );

        const dossiersEnAttente = dossiersSoumis.filter(
            (d) => ![27, 28].includes(getStatus(d))
        );

        const dossiersReception = [
            ...dossiersATraiter,
            ...dossiersSoumis,
        ].sort(
            (a, b) =>
                new Date(b.dateCreation || 0) -
                new Date(a.dateCreation || 0)
        );

        return (
            <div className="dashboard-grid dashboard-grid--reception">

                <DashboardHero
                    variant="reception"
                    title={`Espace Réception – ${user?.name || ''}`}
                    description="Suivez les dossiers enregistrés et les dossiers transmis aux différents départements."
                    action={
                        <Button
                            variant="primary"
                            size="lg"
                            icon={PlusCircle}
                            onClick={() => navigate('/dossiers/nouveau')}
                        >
                            Créer un dossier
                        </Button>
                    }
                />

                <section className="stats-grid">
                    <StatCard
                        label="Dossiers soumis"
                        value={loading ? '...' : dossiersSoumis.length}
                        icon={FolderKanban}
                        color="primary"
                    />

                    <StatCard
                        label="En attente de traitement"
                        value={loading ? '...' : dossiersEnAttente.length}
                        icon={Clock}
                        color="warning"
                    />

                    <StatCard
                        label="Dossiers finalisés"
                        value={loading ? '...' : dossiersFinalises.length}
                        icon={CheckCircle2}
                        color="success"
                    />

                    <StatCard
                        label="Encore à la Réception"
                        value={loading ? '...' : dossiersATraiter.length}
                        icon={Clock}
                        color="info"
                    />
                </section>

                <Card>
                    <CardHeader
                        title="Mes dossiers récemment enregistrés"
                        action={
                            <Button
                                variant="secondary"
                                size="sm"
                                onClick={() => navigate('/dossiers')}
                            >
                                Voir tous mes dossiers
                            </Button>
                        }
                    />

                    <CardBody style={{ padding: 0 }}>
                        {loading ? (
                            <EmptyState>Chargement des dossiers...</EmptyState>
                        ) : dossiersReception.length === 0 ? (
                            <EmptyState>Aucun dossier à afficher.</EmptyState>
                        ) : (
                            <DashboardTable>
                                <thead>
                                    <tr>
                                        <th>Réf. Dossier</th>
                                        <th>Description</th>
                                        <th>Date de création</th>
                                        <th>Département actuel</th>
                                        <th>Relation</th>
                                        <th>Statut</th>
                                        <th className="table-action-column">Action</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {dossiersReception.slice(0, 6).map((d) => (
                                        <tr key={d.dossierId}>
                                            <td className="table-reference">
                                                {d.nomDossier || `Dossier #${d.dossierId}`}
                                            </td>

                                            <td className="table-description">
                                                {d.description || '-'}
                                            </td>

                                            <td className="table-muted">
                                                {formatDate(d.dateCreation)}
                                            </td>

                                            <td>
                                                {d.nomDepartementActuel || '-'}
                                            </td>

                                            <td>
                                                <span className={`dashboard-relation-badge ${
    d.typeRelation === 'TRANSMIS'
        ? 'is-submitted'
        : 'is-assigned'
}`}>
                                                    {d.typeRelation === 'TRANSMIS'
                                                        ? 'Soumis'
                                                        : 'À traiter'}
                                                </span>
                                            </td>

                                            <td>
                                                <DossierStatusBadge
                                                    statusId={
                                                        getDocument(d)?.statutId ??
                                                        d.statutId ??
                                                        d.statut
                                                    }
                                                />
                                            </td>

                                            <td className="table-action-column">
                                                <TableAction
                                                    onClick={() =>
                                                        navigate(`/dossiers/${d.dossierId}`)
                                                    }
                                                />
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </DashboardTable>
                        )}
                    </CardBody>
                </Card>
            </div>
        );
    }

    /* ============================================================
       2. DASHBOARD DÉPARTEMENT
    ============================================================ */

    if (!estFinance && !estAdmin) {
        const aValider = dossiers.filter((d) =>
            [22, 25].includes(getStatus(d))
        ).length;

        const valides = dossiers.filter(
            (d) => getStatus(d) === 23
        ).length;

        const rejetes = dossiers.filter(
            (d) => getStatus(d) === 24
        ).length;

        return (
            <div className="dashboard-grid dashboard-grid--department">

                <DashboardHero
                    variant="department"
                    title={`Espace Département – ${user?.department || ''} (${user?.name || ''})`}
                    description="Instruction des dossiers reçus : valider avec signature ou rejeter avec une justification."
                />

                <section className="stats-grid">
                    <StatCard
                        label="Dossiers à valider"
                        value={loading ? '...' : aValider}
                        icon={Clock}
                        color="warning"
                    />

                    <StatCard
                        label="Dossiers validés"
                        value={loading ? '...' : valides}
                        icon={CheckCircle2}
                        color="success"
                    />

                    <StatCard
                        label="Dossiers rejetés"
                        value={loading ? '...' : rejetes}
                        icon={XCircle}
                        color="danger"
                    />

                    <StatCard
                        label="Assignés au département"
                        value={loading ? '...' : dossiers.length}
                        icon={Building2}
                        color="info"
                    />

                    <StatCard
                        label="Activités récentes (7j)"
                        value={loading ? '...' : (historySummary?.recentActivities7d ?? 0)}
                        icon={FileText}
                        color="primary"
                    />
                </section>

                <Card>
                    <CardHeader
                        title={`Dossiers reçus à traiter (${dossiers.length})`}
                        action={
                            <Button
                                variant="secondary"
                                size="sm"
                                onClick={() => navigate('/historique')}
                            >
                                Consulter l'historique
                                <ArrowRight size={14} />
                            </Button>
                        }
                    />

                    <CardBody style={{ padding: 0 }}>
                        {loading ? (
                            <EmptyState>Chargement des dossiers...</EmptyState>
                        ) : dossiers.length === 0 ? (
                            <EmptyState>
                                Aucun dossier en attente pour votre département.
                            </EmptyState>
                        ) : (
                            <DashboardTable>
                                <thead>
                                    <tr>
                                        <th>Réf. Dossier</th>
                                        <th>N° Facture</th>
                                        <th>Fournisseur</th>
                                        <th>Montant TTC</th>
                                        <th>Date Réception</th>
                                        <th>Statut</th>
                                        <th className="table-action-column">Décision</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {dossiers.map((d) => {
                                        const document = getDocument(d);

                                        return (
                                            <tr key={d.dossierId}>
                                                <td className="table-reference">
                                                    {d.nomDossier || `Dossier #${d.dossierId}`}
                                                </td>

                                                <td className="table-monospace">
                                                    {document?.numeroFacture || '-'}
                                                </td>

                                                <td>
                                                    {document?.fournisseur || '-'}
                                                </td>

                                                <td className="table-amount">
                                                    {formatCurrency(
                                                        document?.montant,
                                                        document?.devise || 'TND'
                                                    )}
                                                </td>

                                                <td>
                                                    {formatDate(
                                                        document?.dateEntreeDepartement ||
                                                        d.dateCreation
                                                    )}
                                                </td>

                                                <td>
                                                    <DossierStatusBadge
                                                        statusId={getStatus(d)}
                                                    />
                                                </td>

                                                <td className="table-action-column">
                                                    <Button
                                                        variant="primary"
                                                        size="sm"
                                                        onClick={() =>
                                                            navigate(`/dossiers/${d.dossierId}`)
                                                        }
                                                    >
                                                        Traiter le dossier
                                                        <ArrowRight size={14} />
                                                    </Button>
                                                </td>
                                            </tr>
                                        );
                                    })}
                                </tbody>
                            </DashboardTable>
                        )}
                    </CardBody>
                </Card>
            </div>
        );
    }

    /* ============================================================
       3. DASHBOARD FINANCE
    ============================================================ */

    if (estFinance) {
        const fonctionFinance = normalizeFinanceFunction(
            financeStats?.fonctionFinance ??
            user?.fonctionFinance
        );

        const isController = fonctionFinance === 'CONTROLLER';
        const isPaymentOfficer =
            fonctionFinance === 'PAYMENT_OFFICER' || fonctionFinance === 'SM';

        const pendingStatus = isController
            ? 26
            : isPaymentOfficer
                ? 23
                : null;

        const pendingTitle = isController
            ? 'Factures en attente de vérification'
            : isPaymentOfficer
                ? 'Factures en attente de validation finale ou d’archivage'
                : 'Factures reçues au département Finance';

        const pendingInvoices = pendingStatus === null
            ? dossiers.filter((d) => Number(getDocument(d)?.archive ?? 0) !== 1)
            : dossiers.filter((d) =>
                getStatus(d) === pendingStatus &&
                Number(getDocument(d)?.archive ?? 0) !== 1
            );

        const countPending = financeStats?.countPending;
        const countValidated = financeStats?.countValidated;
        const countArchived = financeStats?.countArchived;
        const countRejected = financeStats?.countRejected;

        const countProcessed = financeStats
            ? Number(countValidated || 0) + Number(countRejected || 0)
            : null;

        const metric = (label, value, Icon, color = 'primary') => (
            <StatCard
                key={label}
                label={label}
                value={value}
                icon={Icon}
                color={color}
            />
        );

        return (
            <div className="dashboard-grid dashboard-grid--finance">

                <DashboardHero
                    variant="finance"
                    title={`Espace Finance ${
    isController
        ? 'Controller'
        : isPaymentOfficer
            ? 'Responsable paiement'
            : ''
} – ${user?.name || ''}`}
                    description={
                        isController
                            ? 'Vérification des factures transmises et suivi des décisions Controller.'
                            : isPaymentOfficer
                                ? 'Validation finale, archivage et suivi des décisions du Responsable paiement.'
                                : 'La fonction Finance de ce compte n’est pas définie.'
                    }
                />

                <section className="stats-grid">
                    {isController && (
                        <>
                            {metric(
                                'En attente de vérification',
                                loading ? '...' : countPending,
                                Clock,
                                'warning'
                            )}

                            {metric(
                                'Validées par le Controller',
                                countValidated,
                                CheckCircle2,
                                'success'
                            )}

                            {metric(
                                'Rejets du Controller (historique)',
                                countRejected,
                                XCircle,
                                'danger'
                            )}

                            {metric(
                                'Traitées (validations + rejets)',
                                countProcessed,
                                FileText,
                                'info'
                            )}
                        </>
                    )}

                    {isPaymentOfficer && (
                        <>
                            {metric(
                                'Dossiers à traiter',
                                loading ? '...' : countPending,
                                Clock,
                                'warning'
                            )}

                            {metric(
                                'Montant à traiter',
                                formatCurrencyGroups(
                                    financeStats?.amountsPendingByCurrency
                                ),
                                FileText,
                                'primary'
                            )}

                            {metric(
                                'Dossiers archivés',
                                countArchived,
                                Building2,
                                'success'
                            )}

                            {metric(
                                'Montant archivé',
                                formatCurrencyGroups(
                                    financeStats?.amountsArchivedByCurrency
                                ),
                                CheckCircle2,
                                'success'
                            )}

                            {metric(
                                'Rejets du Responsable paiement (historique)',
                                countRejected,
                                XCircle,
                                'danger'
                            )}
                        </>
                    )}
                </section>

                {financeStatsError && (
                    <div
                        role="alert"
                        className="dashboard-alert dashboard-alert--error"
                    >
                        <XCircle size={18} />
                        <span>
                            Impossible de charger les statistiques Finance : {financeStatsError}
                        </span>
                    </div>
                )}

                <Card>
                    <CardHeader
                        title={pendingTitle}
                        action={
                            <Button
                                variant="secondary"
                                size="sm"
                                onClick={() => navigate('/historique')}
                            >
                                Consulter l'historique ({historySummary?.recentActivities7d ?? 0} activités / 7j)
                                <ArrowRight size={14} />
                            </Button>
                        }
                    />

                    <CardBody style={{ padding: 0 }}>
                        {loading ? (
                            <EmptyState>Chargement des factures...</EmptyState>
                        ) : (
                            <DashboardTable>
                                <thead>
                                    <tr>
                                        <th>Réf. Dossier</th>
                                        <th>N° Facture</th>
                                        <th>Fournisseur</th>
                                        <th>Montant TTC</th>
                                        <th>Date Arrivée</th>
                                        <th>Statut</th>
                                        <th className="table-action-column">Action</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {pendingInvoices.map((d) => {
                                        const document = getDocument(d);

                                        return (
                                            <tr key={d.dossierId}>
                                                <td className="table-reference">
                                                    {d.nomDossier || `Dossier #${d.dossierId}`}
                                                </td>

                                                <td className="table-monospace">
                                                    {document?.numeroFacture || '-'}
                                                </td>

                                                <td>
                                                    {document?.fournisseur || '-'}
                                                </td>

                                                <td className="table-amount">
                                                    {formatCurrency(
                                                        document?.montant,
                                                        document?.devise || 'TND'
                                                    )}
                                                </td>

                                                <td>
                                                    {formatDate(
                                                        document?.dateArrivee ||
                                                        d.dateCreation
                                                    )}
                                                </td>

                                                <td>
                                                    <DossierStatusBadge
                                                        statusId={getStatus(d)}
                                                        labelOverride={financeWorkflowStatusLabel(document, d)}
                                                    />
                                                </td>

                                                <td className="table-action-column">
                                                    <TableAction
                                                        onClick={() =>
                                                            navigate(`/dossiers/${d.dossierId}`)
                                                        }
                                                    />
                                                </td>
                                            </tr>
                                        );
                                    })}

                                    {pendingInvoices.length === 0 && (
                                        <tr>
                                            <td
                                                colSpan={7}
                                                className="dashboard-table-empty"
                                            >
                                                {financeStatsError && pendingStatus !== null
                                                    ? 'Liste indisponible.'
                                                    : 'Aucune facture en attente.'}
                                            </td>
                                        </tr>
                                    )}
                                </tbody>
                            </DashboardTable>
                        )}
                    </CardBody>
                </Card>
            </div>
        );
    }

    /* ============================================================
       4. DASHBOARD ADMINISTRATION
    ============================================================ */

    return (
        <div className="dashboard-grid dashboard-grid--admin">

            <DashboardHero
                variant="admin"
                title={`Administration Globale MAWDY – ${user?.name || ''}`}
                description="Gestion des comptes, des rôles et des départements."
            />

            <section className="stats-grid">
                <StatCard
                    label="Accès administration"
                    value="Actif"
                    icon={Building2}
                    color="primary"
                />
            </section>
        </div>
    );
};

export default DashboardPage;