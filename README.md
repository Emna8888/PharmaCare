
# PharmaCare
### Une plateforme Android connectée pour la gestion des traitements et la coordination avec les pharmacies

PharmaCare est une application Android développée en **Kotlin**, conçue pour simplifier la gestion des traitements médicaux et améliorer la communication entre les patients et les pharmaciens.

L'application regroupe la planification des traitements, les rappels de prise de médicaments, le suivi quotidien des traitements, la gestion des stocks pharmaceutiques et les demandes adressées aux pharmacies au sein d'une seule plateforme connectée.

Reposant sur deux rôles complémentaires, PharmaCare propose des interfaces dédiées aux patients et aux pharmaciens, soutenues par les services cloud Firebase et un système de persistance locale.

---

## Table des matières

- [Présentation du projet](#présentation-du-projet)
- [Fonctionnalités principales](#fonctionnalités-principales)
- [1. Module Patient](#1-module-patient)
- [2. Module Pharmacien](#2-module-pharmacien)
- [Architecture technique](#architecture-technique)
- [Technologies utilisées](#technologies-utilisées)
- [Gestion des données](#gestion-des-données)
- [Fiabilité et intégrité des données](#fiabilité-et-intégrité-des-données)
- [Expérience utilisateur](#expérience-utilisateur)
- [Installation et configuration](#installation-et-configuration)
- [Compilation et exécution](#compilation-et-exécution)
- [Démonstration de l'application](#démonstration-de-lapplication)
- [Validation et tests](#validation-et-tests)

---

## Présentation du projet

La gestion des traitements médicaux et la coordination avec les pharmacies impliquent souvent plusieurs tâches indépendantes. Les patients doivent suivre leurs traitements et leurs prises de médicaments, tandis que les pharmaciens ont besoin d'un système organisé pour gérer la disponibilité des médicaments et traiter les demandes reçues.

PharmaCare répond à ces besoins à travers une application mobile unifiée.

La plateforme repose sur trois objectifs principaux :

- **Suivi des traitements :** aider les patients à organiser leurs traitements, suivre leur progression et recevoir des rappels au moment approprié.
- **Gestion pharmaceutique :** permettre aux pharmaciens de gérer les informations de leur pharmacie, leurs stocks de médicaments et les demandes des patients.
- **Gestion centralisée des données :** synchroniser les données de l'application avec Firebase tout en prenant en charge leur persistance locale.

Plutôt que de proposer deux applications indépendantes, PharmaCare connecte les deux profils grâce à des données partagées et des workflows coordonnés.

## Fonctionnalités principales

| Domaine | Fonctionnalités implémentées |
|---|---|
| Authentification | Inscription et connexion des patients et des pharmaciens |
| Gestion des rôles | Interfaces dédiées aux patients et aux pharmaciens |
| Gestion des traitements | Ajout et gestion des traitements avec des horaires configurables |
| Planification des prises | Génération des prises programmées à partir des paramètres du traitement |
| Notifications | Rappels de prise des médicaments |
| Tableau de bord patient | Progression des traitements, quantité restante, prises quotidiennes et compte à rebours avant la prochaine prise |
| Profils des pharmacies | Gestion des informations propres à chaque pharmacie |
| Gestion des stocks | Ajout et gestion des médicaments et de leurs quantités disponibles |
| Demandes aux pharmacies | Envoi, réception, filtrage et mise à jour des demandes des patients |
| Persistance cloud | Intégration de Firebase Authentication et Cloud Firestore |
| Persistance locale | Intégration de la base de données Room et suivi de l'état de synchronisation |

---

## 1. Module Patient

L'interface patient est centrée sur l'organisation des traitements, le suivi quotidien des prises et l'interaction avec les pharmacies.

### 1.1 Tableau de bord patient

Le tableau de bord présente une vue d'ensemble du suivi des traitements grâce à plusieurs indicateurs :

- **Prochaine prise :** affiche le temps restant avant la prochaine prise programmée.
- **Progression des traitements :** présente un aperçu de l'avancement des traitements en cours.
- **Prises effectuées aujourd'hui :** suit le nombre de prises marquées comme effectuées durant la journée.
- **Médicaments restants :** affiche la quantité restante de médicaments.

Ces indicateurs permettent aux patients de consulter rapidement leur situation sans devoir parcourir plusieurs écrans.

### 1.2 Gestion des traitements

Les patients peuvent ajouter des traitements à travers un formulaire dédié contenant les informations suivantes :

- Nom du médicament
- Dosage par prise
- Fréquence en heures
- Durée du traitement en jours
- Quantité initiale de comprimés

Après l'enregistrement d'un traitement, l'application génère automatiquement le calendrier correspondant aux prises prévues.

Les patients peuvent consulter leurs traitements, examiner les prises programmées et mettre à jour leur statut.

### 1.3 Rappels de prise des médicaments

PharmaCare intègre le système de notifications Android afin de rappeler aux patients les prises de médicaments programmées.

Le système de rappels est connecté à la fonctionnalité de planification des traitements et permet aux patients de recevoir des notifications concernant leurs prochaines prises.

### 1.4 Suivi des prises et gestion des quantités

Les patients peuvent marquer les prises programmées comme effectuées.

L'application met alors à jour le statut de la prise et ajuste la quantité restante de médicaments en conséquence.

Les opérations transactionnelles au niveau du Repository permettent d'éviter les mises à jour en double et garantissent qu'une même prise ne soit pas comptabilisée plusieurs fois.

### 1.5 Profil patient

Les patients peuvent consulter et modifier leurs informations personnelles depuis un écran dédié.

Les informations du profil sont sauvegardées et restent disponibles lorsque l'utilisateur accède de nouveau à l'application.

### 1.6 Demandes aux pharmacies

Les patients peuvent interagir avec les pharmacies à travers une interface dédiée aux demandes.

Ils peuvent :

- Consulter les pharmacies disponibles.
- Sélectionner une pharmacie.
- Soumettre une demande.
- Consulter l'historique de leurs demandes.
- Suivre l'évolution du statut de leurs demandes.

Chaque demande est associée à la pharmacie sélectionnée afin de permettre au pharmacien concerné de la consulter et de la traiter.

---

## 2. Module Pharmacien

L'interface pharmacien propose des fonctionnalités dédiées à l'administration de la pharmacie et à la gestion des demandes des patients.

### 2.1 Gestion du profil de la pharmacie

Les pharmaciens peuvent consulter et gérer les informations de leur pharmacie depuis un écran dédié.

Chaque fiche de pharmacie est associée au compte du pharmacien correspondant.

### 2.2 Gestion du stock de médicaments

PharmaCare propose une interface de gestion des stocks permettant aux pharmaciens de :

- Ajouter des médicaments à leur stock.
- Renseigner les noms et les catégories des médicaments.
- Définir les quantités disponibles.
- Définir les prix des médicaments.
- Consulter et gérer leur inventaire.

Les informations du stock sont associées à la pharmacie du pharmacien concerné et ne sont pas partagées indistinctement entre les différents comptes.

### 2.3 Boîte de réception des demandes

Les pharmaciens reçoivent les demandes des patients à travers une boîte de réception dédiée.

Cette interface propose :

- La récupération des demandes propres à chaque pharmacie.
- L'accès à l'historique des demandes.
- Le filtrage selon le statut des demandes.
- La gestion des statuts.
- L'affichage des informations de compte à rebours liées aux demandes.

Cette fonctionnalité établit un workflow connecté entre le patient qui soumet une demande et le pharmacien chargé de la traiter.

### 2.4 Cycle de traitement des demandes

L'application relie directement l'interface de soumission des demandes des patients à la boîte de réception des pharmaciens.

Lorsqu'un patient soumet une demande, celle-ci est associée à la pharmacie sélectionnée. Le pharmacien correspondant peut ensuite la récupérer et la gérer. Les changements de statut sont répercutés à travers la couche de gestion des données de l'application.

---

## Architecture technique

PharmaCare adopte une architecture basée sur le **Repository Pattern**, qui sépare les interfaces utilisateur, les opérations de l'application et les mécanismes de persistance des données.

### Vue d'ensemble de l'architecture

```mermaid
flowchart TD
    A["Application Android - Kotlin"] --> B["Interface Patient"]
    A --> C["Interface Pharmacien"]

    B --> D["Couche Repository"]
    C --> D

    D --> E["Repositories Firebase"]
    D --> F["Repositories locaux Room"]
    D --> G["Fake Repositories"]

    E --> H["Firebase Authentication"]
    E --> I["Cloud Firestore"]

    F --> J["Base de données Room"]
    G --> K["Données simulées de l'application"]
```

### Principaux composants architecturaux

**Couche Présentation (Presentation Layer)**

Contient les Activities Android et les interfaces utilisateur correspondant aux workflows des patients et des pharmaciens.

**Couche Repository (Repository Layer)**

Fournit une abstraction commune pour accéder aux données de l'application. Elle sépare les opérations métier de leur implémentation technique au niveau de la persistance.

**Couche Firebase (Firebase Data Layer)**

Gère l'authentification et les opérations sur les données cloud à travers les repositories Firebase.

**Couche locale (Local Data Layer)**

Utilise Room pour assurer la persistance locale et le suivi de l'état de synchronisation des données.

**Couche de données simulées (Fake Data Layer)**

Fournit des repositories et des données simulées pour le développement et les tests, sans imposer que chaque workflow dépende des services cloud en temps réel.

---

## Technologies utilisées

| Technologie | Utilisation |
|---|---|
| Kotlin | Langage principal de développement |
| Android SDK | Développement de l'application Android native |
| Android Studio | Environnement de développement |
| Firebase Authentication | Authentification des utilisateurs |
| Cloud Firestore | Persistance des données dans le cloud |
| Room | Persistance dans une base de données locale |
| Kotlin Coroutines | Gestion des opérations asynchrones |
| Kotlin Flow | Observation réactive des données de l'application |
| Android Notifications | Rappels de prise des médicaments |
| Gradle | Automatisation de la compilation et gestion des dépendances |
| Git et GitHub | Gestion de versions et développement collaboratif |

---

## Gestion des données

PharmaCare gère plusieurs entités interconnectées.

| Entité | Responsabilité |
|---|---|
| Users | Informations des utilisateurs liées à l'authentification et aux rôles |
| Patients | Informations des profils patients |
| Pharmacies | Informations des pharmacies associées aux pharmaciens |
| Medicines | Enregistrements des médicaments dans les stocks |
| Treatments | Informations relatives aux traitements des patients |
| Doses | Enregistrements individuels des prises programmées |
| Requests | Demandes échangées entre les patients et les pharmacies |

### Intégration Firebase

Firebase fournit l'infrastructure d'authentification cloud et de persistance des données de l'application.

Les données cloud sont organisées autour des principales entités de l'application, permettant aux workflows des patients et des pharmaciens de fonctionner à partir d'informations partagées.

Les principales collections de données comprennent :

- `users`
- `patients`
- `pharmacies`
- `medicines`
- `treatments`
- `requests`

Les prises programmées sont également enregistrées dans des sous-collections associées aux traitements.

### Persistance locale

L'application intègre également Room comme couche de persistance locale.

Des états de synchronisation tels que `PENDING` et `SYNCED` permettent de suivre la synchronisation des données locales.

L'abstraction Repository permet à l'application d'utiliser différentes sources de données tout en maintenant la couche de présentation indépendante de leur implémentation.

---

## Fiabilité et intégrité des données

Au-delà de l'implémentation des principales fonctionnalités, PharmaCare intègre plusieurs mécanismes destinés à préserver la cohérence des données de l'application.

### Mises à jour atomiques des prises

Le fait de marquer une prise comme effectuée implique des mises à jour coordonnées de l'enregistrement de la prise et de la quantité restante dans le traitement correspondant.

Les transactions Firestore permettent de traiter ces opérations de manière coordonnée.

### Prévention des actions en double

Une prise est vérifiée avant d'être marquée comme effectuée. Une prise déjà traitée ne peut pas déclencher une nouvelle diminution de la quantité de médicaments.

### Routage des demandes par pharmacie

Chaque demande est associée à un identifiant de pharmacie.

La boîte de réception du pharmacien récupère uniquement les demandes correspondant à sa pharmacie, évitant ainsi le mélange des demandes appartenant à différentes pharmacies.

### Observation réactive des données

Kotlin Flow et les écouteurs Firestore Snapshot permettent aux écrans concernés d'observer les changements des données de l'application.

### Validation des saisies

Les formulaires de traitement vérifient les informations saisies avant de procéder à l'enregistrement du traitement et des prises programmées.

---

## Expérience utilisateur

L'application propose des interfaces distinctes pour les patients et les pharmaciens, tout en conservant une identité visuelle cohérente.

L'interface comprend :

- Des contenus et des libellés en français.
- Une navigation adaptée à chaque rôle utilisateur.
- Une cohérence des couleurs, de la typographie et du style des composants.
- Des cartes d'information structurées.
- Des indicateurs visuels et des statuts de demandes lisibles.
- Des écrans et formulaires défilants.
- Des retours clairs à travers les notifications et les messages de l'application.

Le design visuel repose sur une palette cohérente dominée par le vert, avec des arrière-plans clairs, des cartes blanches et une hiérarchie visuelle lisible.

---

## Installation et configuration

### Prérequis

- Android Studio
- Android SDK
- JDK compatible avec la configuration Gradle du projet
- Un projet Firebase

### Configuration Firebase

1. Créer ou sélectionner un projet Firebase.
2. Enregistrer l'application Android dans Firebase en utilisant l'identifiant de package configuré dans le projet.
3. Télécharger le fichier de configuration `google-services.json`.
4. Placer ce fichier dans le répertoire `app/` de l'application.
5. Activer la méthode de connexion requise dans Firebase Authentication.
6. Créer et configurer une base de données Cloud Firestore.
7. Vérifier que le projet Firebase dispose des autorisations et des règles de sécurité nécessaires.

**Important :** Ne jamais publier de clés privées, de clés de comptes de service ou d'autres fichiers de configuration sensibles dans un dépôt public.

---

## Compilation et exécution

Cloner le dépôt :

```bash
git clone https://github.com/Emna8888/PharmaCare.git
```

Accéder au répertoire du projet :

```bash
cd PharmaCare
```

Compiler l'application :

```bash
./gradlew assembleDebug
```

Compiler le code Kotlin de l'application :

```bash
./gradlew :app:compileDebugKotlin
```

Ouvrir le projet dans Android Studio, attendre la fin de la synchronisation Gradle, puis lancer l'application sur un émulateur Android ou un appareil compatible.

---

## Démonstration de l'application

L'application peut être présentée à travers deux parcours utilisateurs complémentaires.

### Parcours Patient

1. S'inscrire ou se connecter en tant que patient.
2. Explorer le tableau de bord et ses différents indicateurs.
3. Ajouter un traitement et configurer son calendrier.
4. Consulter les prises générées.
5. Recevoir un rappel de prise de médicament.
6. Marquer une prise programmée comme effectuée.
7. Explorer l'interface des demandes aux pharmacies.
8. Soumettre une demande et suivre son statut.

### Parcours Pharmacien

1. S'inscrire ou se connecter en tant que pharmacien.
2. Accéder au profil de la pharmacie.
3. Ajouter des médicaments au stock.
4. Consulter la boîte de réception des demandes.
5. Filtrer les demandes reçues.
6. Gérer les statuts des demandes.

Ces deux parcours démontrent comment les patients et les pharmaciens interagissent à travers une même application et une infrastructure de données connectée.

---

## Validation et tests

L'application a fait l'objet de vérifications de compilation et de tests fonctionnels manuels.

Le processus de validation a couvert :

- La compilation de l'application.
- L'authentification des patients et l'accès au tableau de bord.
- La modification et la persistance du profil patient.
- La création des traitements et la planification des prises.
- La réception des notifications de rappel.
- Le suivi des prises et la mise à jour des quantités restantes.
- La soumission des demandes aux pharmacies et la consultation de leur historique.
- L'accès aux comptes pharmaciens.
- La gestion du profil de la pharmacie et de son stock.
- La boîte de réception des demandes et la gestion de leurs statuts.

Les principaux workflows des patients et des pharmaciens ont été exécutés et vérifiés dans l'application en fonctionnement.

---

## Périmètre du projet

PharmaCare regroupe plusieurs aspects essentiels du développement d'applications mobiles :

- Gestion des workflows selon les rôles utilisateurs.
- Développement d'interfaces Android natives.
- Intégration de l'authentification et des bases de données cloud.
- Persistance des données dans une base locale.
- Accès aux données à travers le Repository Pattern.
- Observation réactive des données.
- Notifications programmées.
- Mises à jour transactionnelles des données.
- Communication entre les différents profils et gestion des demandes.
- Tests fonctionnels et cohérence des interfaces.

Le résultat est une application connectée de gestion des traitements et des pharmacies, associant des fonctionnalités concrètes à une architecture Android et Firebase structurée.

---

**PharmaCare — Connecter les patients, leurs traitements et les pharmacies au sein d'une seule plateforme mobile.**
