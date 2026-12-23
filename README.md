# MAWDY — Plateforme de Gestion Électronique des Factures & Dossiers

Application web full-stack de gestion électronique des factures et de suivi de workflow multi-départements (Réception, Services généraux, Juridique, Opérations, Remorquage, IT, RH, Commerce, Finance Controller, Responsable paiement et Administration).

---

## Fonctionnalités principales

- **Authentification & Contrôle d'accès par rôles (RBAC)** : Réception, Employé, Responsable de service, Finance (`CONTROLLER` / `PAYMENT_OFFICER`) et Administrateur.
- **Création et numérisation de dossiers** : dépôt des factures PDF (validation de format et taille jusqu'à 15 Mo) et des pièces justificatives.
- **Workflow de validation multi-services** : prise en charge exclusive (verrouillage), signature électronique JPEG obligatoire avant validation, rejet avec justification et retour au service précédent, validation financière en deux étapes et archivage final.
- **Suivi des dossiers & tableaux de bord métier** : dossiers à traiter, dossiers transmis, factures traitées, statistiques financières par devise.
- **Journal d'audit & Historique centralisé** : traçabilité complète de toutes les actions métier (création, modification, prise en charge, transmission, validation, rejet/retour, ajout de signature/pièce jointe, archivage) avec recherche multi-critères, filtres (action, utilisateur, service, période) et pagination.
- **Administration** : gestion des utilisateurs, rôles, fonctions Finance et départements.

---

## Technologies utilisées

- **Backend** : Java 21, Spring Boot 4, Spring Security, Spring Data JPA / Hibernate, Maven
- **Frontend** : React 18, Vite 6, React Router 6, Axios, Lucide Icons, Recharts
- **Base de données** : Oracle Database XE (`XEPDB1`)
- **Conteneurisation** : Docker, Docker Compose, Nginx 1.27

---

## Architecture générale

```text
[ Navigateur ]
      │
      ▼
[ Frontend React / Nginx (:3000) ]  ──(/api/*)──►  [ Backend Spring Boot (:8080) ]
                                                              │
                                                              ▼ (JDBC / host.docker.internal:1521)
                                                   [ Oracle Database XE (XEPDB1) ]
```

---

## Structure du projet

```text
projet_mawdy/
├── mawdy-backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   └── mawdy-backend/           # Projet Maven Spring Boot 4 (Java 21)
│       ├── pom.xml
│       └── src/
├── mawdy-frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── .dockerignore
│   ├── package.json
│   └── src/
├── docker-compose.yml
├── .env.example
├── .gitignore
├── DOCKER_WINDOWS.md
└── README.md
```

---

## Prérequis

- **Java 21** (JDK) & Maven (ou `./mvnw` / `mvnw.cmd`)
- **Node.js 20+** & npm
- **Oracle Database XE** (service `XEPDB1` sur le port `1521`)
- **Docker Desktop** (optionnel, pour l'exécution conteneurisée)

---

## Configuration et variables d'environnement

Copiez `.env.example` vers `.env` à la racine du projet et renseignez vos propres paramètres locaux (ne commitez jamais `.env`) :

```bash
cp .env.example .env
```

| Variable | Description | Valeur par défaut / Exemple |
| :--- | :--- | :--- |
| `SPRING_DATASOURCE_URL` | URL JDBC Oracle | `jdbc:oracle:thin:@//localhost:1521/XEPDB1` (local) ou `host.docker.internal:1521/XEPDB1` (Docker) |
| `SPRING_DATASOURCE_USERNAME` | Utilisateur / schéma Oracle | `YOUR_ORACLE_USERNAME` |
| `SPRING_DATASOURCE_PASSWORD` | Mot de passe Oracle | `YOUR_ORACLE_PASSWORD` |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | Origines CORS autorisées (séparées par virgule) | `http://localhost:*,http://127.0.0.1:*` |
| `MAWDY_UPLOAD_DIR` | Répertoire de stockage des PDF et signatures | `./mawdy-uploads` |
| `FRONTEND_PORT` | Port exposé du frontend Docker | `3000` |
| `BACKEND_PORT` | Port exposé du backend Docker | `8080` |

---

## Configuration de la base de données Oracle

1. Démarrez votre instance Oracle Database XE (`XEPDB1`) sur le port `1521`.
2. Assurez-vous que le schéma applicatif existe avec les tables métier (`DOSSIER`, `DOCUMENT`, `PIECE_JOINTE`, `HISTORIQUE_DOCUMENT`, `HISTORIQUE_TRANSMISSION`, `UTILISATEUR`, `DEPARTEMENT`, `ROLE`, `STATUT_DOCUMENT`).
3. Si vous migrez un schéma existant sans les colonnes de parcours, exécutez `mawdy-backend/mawdy-backend/migration_parcours.sql`.

---

## Lancement en local (sans Docker)

### 1. Backend (Spring Boot)

```powershell
cd mawdy-backend\mawdy-backend
$env:SPRING_DATASOURCE_URL="jdbc:oracle:thin:@//localhost:1521/XEPDB1"
$env:SPRING_DATASOURCE_USERNAME="YOUR_ORACLE_USERNAME"
$env:SPRING_DATASOURCE_PASSWORD="YOUR_ORACLE_PASSWORD"
.\mvnw.cmd spring-boot:run
```

Pour exécuter les tests :

```powershell
.\mvnw.cmd test
```

### 2. Frontend (React + Vite)

```powershell
cd mawdy-frontend
npm install
npm run dev
```

L'interface est accessible sur `http://localhost:3000` (les requêtes `/api` sont proxyfiées vers `http://localhost:8080`).

---

## Lancement avec Docker

Consultez [DOCKER_WINDOWS.md](./DOCKER_WINDOWS.md) pour le guide détaillé sous Windows.

```powershell
Copy-Item .env.example .env
# Renseigner vos identifiants Oracle dans .env
docker compose up -d --build
```

Arrêt :

```powershell
docker compose down
```

---

## Captures d'écran

> *Ajoutez vos captures d'écran dans `docs/screenshots/` et référencez-les ci-dessous.*

- **Tableau de bord métier** : `![Dashboard](docs/screenshots/dashboard.png)`
- **Détail d'une facture & workflow** : `![Dossier Details](docs/screenshots/dossier-details.png)`
- **Journal d'audit & Historique** : `![History](docs/screenshots/history.png)`
