# MAWDY – Guide de démarrage avec Docker sous Windows

## Prérequis

1. **Docker Desktop** installé et démarré sous Windows.
2. **Oracle Database XE** installé et démarré localement sur Windows (`OracleServiceXE` et `OracleOraDB21Home1TNSListener` en cours d'exécution sur le port `1521`, service `XEPDB1`, schéma `MAWDY`).

## Configuration initiale

1. À la racine du projet (`projet_mawdy`), copiez `.env.example` vers `.env` :
   ```powershell
   Copy-Item .env.example .env
   ```
2. Ouvrez `.env` et renseignez le mot de passe Oracle réel dans `SPRING_DATASOURCE_PASSWORD` (le fichier `.env` est ignoré par Git).

## Démarrer l'application

```powershell
docker compose up -d --build
```

- Frontend (React + Nginx) : `http://localhost:3000`
- Backend (Spring Boot) : `http://localhost:8080`
- Base de données : Oracle XE locale via `host.docker.internal:1521/XEPDB1`

## Vérifier l'état et les logs

```powershell
docker compose ps
docker compose logs -f backend
docker compose logs -f frontend
```

## Arrêter l'application

```powershell
docker compose down
```

*(Les pièces jointes uploadées sont conservées dans le volume Docker `mawdy_uploads` et vos données Oracle restent intactes sur votre PC Windows.)*
