📱 DolOrders — SAE S5.D.01

Application Android de gestion commerciale pour FOURNIREST

<p align="center"> <img src="https://raw.githubusercontent.com/V5lMG/DolOrders/main/banner.svg" alt="DolOrders banner" /> </p> <p align="center"> <img src="https://img.shields.io/github/languages/top/V5lMG/DolOrders?logo=java&logoColor=white" /> <img src="https://img.shields.io/badge/Android-Studio-3DDC84?logo=android&logoColor=white" /> <img src="https://img.shields.io/badge/status-en%20cours-orange" /> <img src="https://img.shields.io/github/contributors/V5lMG/DolOrders?color=blueviolet" /> <img src="https://img.shields.io/github/last-commit/V5lMG/DolOrders" /> </p>
📚 Table of Contents

Introduction

Features

Architecture

Installation

Usage

Project Structure

Roadmap

Team

Links

License

📖 Introduction

DolOrders est une application Android développée dans le cadre de la SAE S5.D.01.
Elle modernise la gestion commerciale de FOURNIREST en permettant aux commerciaux de saisir, consulter et synchroniser les données de leurs clients et de leurs commandes.

L'application supporte le mode connecté (API REST Dolibarr) et le mode déconnecté (stockage local), avec transmission différée vers Dolibarr au siège.

✨ Features
🧑‍💼 Client Management

Création et modification de clients

Suppression locale

Enregistrement hors-ligne + synchronisation ultérieure

Recherche multicritère

🛒 Order Management

Création de commandes détaillées

Association client / articles

Stockage local des commandes avant synchronisation

Envoi en mode "brouillon" vers Dolibarr

🔁 Offline Mode

Stockage local lorsque la connexion n’est pas disponible

Récupération automatique en file d'attente

💾 Sync Queue

Liste des données non envoyées

Synchronisation manuelle

⚙️ Settings

URL API Dolibarr

Clé API cryptée

Identifiant utilisateur

🏗 Architecture

DolOrders repose sur une architecture MVC simple et maîtrisable :

controller/      → activités Android (logique de contrôle)
model/           → entités métier (User, Client, Order) + Api
res/layout/      → vues XML
tests/           → tests unitaires et instrumentés


Technologies :

Android Studio (Java)

XML (layouts)

Dolibarr REST API

Stockage local prévu pour offline

⚙️ Installation
1. Cloner le dépôt
   git clone https://github.com/V5lMG/DolOrders.git
   cd DolOrders

2. Ouvrir le projet

Ouvrir dans Android Studio → le projet se configure automatiquement (Gradle Sync).

3. Configurer l’API Dolibarr dans l’app

URL du serveur

Clé API

Identifiant utilisateur

▶️ Usage

Lancer l’application via Android Studio

Se connecter via l’écran de login

Ajouter / consulter / modifier des clients

Créer des commandes

Accéder à la Data Queue pour synchroniser les données

📁 Project Structure
DolOrders/
├── controller/
│    ├── LoginActivity.java
│    ├── ClientFormActivity.java
│    ├── OrderFormActivity.java
│    └── DataQueueActivity.java
│
├── model/
│    ├── Api.java
│    ├── User.java
│    ├── Client.java
│    └── Order.java
│
├── res/
│    ├── layout/
│    ├── values/
│    └── drawable/
│
└── tests/

📅 Roadmap

Analyse du besoin FOURNIREST

Création des modules DolOrders et DolCustomers

Intégration API Dolibarr

Interface Android complète

Création/édition clients

Création/édition commandes

File de synchronisation offline

Tests unitaires

Documentation finale SAE

👥 Team
Name	Role	Contact
Rodrigo TABORDA	Backend Dolibarr / API	rodrigo.xaviertaborda@iut-rodez.fr

Valentin MUNIER-GENIE	Android / Architecture	valentin.munier-genie@iut-rodez.fr

Erwan THIERRY	Android / Tests	erwan.thierry@iut-rodez.fr
🔗 Links

GitHub Project (Kanban)
https://github.com/users/V5lMG/projects/5

Google Drive (documentation)
https://drive.google.com/drive/u/1/folders/1U6PCMJrhsLd6EV0IBw_8xa2UgfftIzFk

📄 License

Aucune licence — projet pédagogique SAE S5.D.01 (IUT de Rodez).