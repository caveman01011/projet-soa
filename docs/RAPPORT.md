# Rapport : Assurance et sinistres

École Supérieure des Sciences et de la Technologie de Hammam Sousse, 3ème année LI, 2026-2027
Projet : SOA et Services Web

Équipe : **à compléter**

## 1. Sujet et fonctionnalités

Le sujet choisi est « Assurance et sinistres : déclaration d'un sinistre, expertise, indemnisation ». L'assurance possède un ancien système de paiement SOAP, dont le contrat ne change plus. Le reste de l'application est découpé en microservices.

| Utilisateur | Fonctionnalités |
| --- | --- |
| Assuré | S'inscrire, consulter ses contrats, déclarer un sinistre, suivre son statut, lire ses emails |
| Gestionnaire | Créer les contrats, désigner un expert, lancer l'indemnisation, rejeter un sinistre |
| Expert | Consulter ses missions, déposer un rapport avec le montant des dégâts |

Règles principales :

- Un sinistre est couvert si le contrat est actif, si la date est dans sa période et si la garantie existe. Sinon il est enregistré au statut REJETE, avec la raison.
- Montant versé = min(dégâts estimés − franchise, plafond restant). Avec 4 200 TND de dégâts et 300 TND de franchise, l'assuré reçoit 3 900 TND. S'il ne reste que 3 500 TND de plafond, il reçoit 3 500 TND.
- Si les dégâts ne dépassent pas la franchise, le sinistre est rejeté.
- À partir de la troisième déclaration du même type en 90 jours, le sinistre est signalé au gestionnaire.

```mermaid
stateDiagram-v2
    [*] --> DECLARE
    [*] --> REJETE : non couvert
    DECLARE --> EN_EXPERTISE : expert désigné
    DECLARE --> REJETE
    EN_EXPERTISE --> INDEMNISATION_EN_COURS : paiement lancé
    EN_EXPERTISE --> REJETE : refus ou franchise
    INDEMNISATION_EN_COURS --> INDEMNISE
    INDEMNISATION_EN_COURS --> INDEMNISATION_ECHOUEE : étape échouée et défaite
    INDEMNISATION_ECHOUEE --> INDEMNISATION_EN_COURS : relance
    INDEMNISE --> [*]
    REJETE --> [*]
```

## 2. Services

| Service | Type | Rôle |
| --- | --- | --- |
| client-service | REST | Inscription, connexion, émission du JWT, rôles |
| contrat-service | REST | Contrats et garanties ; réserver, confirmer, libérer le plafond |
| sinistre-service | REST | Déclaration et suivi ; orchestration de la saga ; publication des événements |
| expertise-service | REST | Experts, missions et rapports |
| indemnisation-service | SOAP | Système hérité simulé : ordonnerVirement, annulerVirement, consulterStatut, genererQuittance ; fautes BeneficiaireInvalideFault, FondsInsuffisantsFault, VirementInconnuFault |
| notification-service | Consommateur d'événements | Emails simulés, enregistrés et journalisés |

Une passerelle nginx sert la page web et donne une adresse unique aux API REST.

**Pourquoi SOAP pour le paiement ?** Le système de paiement existe déjà, et son WSDL décrit précisément les opérations et les fautes. On s'y adapte au lieu de le réécrire. Une seule classe, `BanqueAdapter`, connaît SOAP ; le reste de sinistre-service l'ignore.

## 3. Bases de données

Chaque service a sa base PostgreSQL et son propre utilisateur, qui n'a pas le droit de se connecter aux autres bases. Les services ne partagent que des identifiants.

| Service | Base | Tables |
| --- | --- | --- |
| client-service | client_db | Utilisateur |
| contrat-service | contrat_db | Contrat, Garantie, Reservation |
| sinistre-service | sinistre_db | Sinistre, saga_etape, EvenementSortant |
| expertise-service | expertise_db | Expert, Mission |
| indemnisation-service | indemnisation_db | Virement, Quittance |
| notification-service | notification_db | Notification |

## 4. Architecture

```mermaid
flowchart TB
    web[Page web ou Postman] -->|HTTP JSON| gw[Passerelle nginx]
    gw --> client[client-service]
    gw --> contrat[contrat-service]
    gw --> sinistre[sinistre-service]
    gw --> expertise[expertise-service]
    gw --> notif[notification-service]
    sinistre -->|REST| contrat
    sinistre -->|REST| expertise
    sinistre -->|SOAP| banque
    sinistre -->|SinistreIndemnise| mq[[RabbitMQ]]
    mq --> notif
    subgraph herite [Système hérité simulé]
        banque[indemnisation-service]
    end
    client --- d1[(client_db)]
    contrat --- d2[(contrat_db)]
    sinistre --- d3[(sinistre_db)]
    expertise --- d4[(expertise_db)]
    banque --- d5[(indemnisation_db)]
    notif --- d6[(notification_db)]
```

Chaque service suit les couches model / service / resource. Technologies : Java 21, Jakarta EE sur WildFly 42, JPA/Hibernate avec `persistence.xml`, PostgreSQL, RabbitMQ, Docker Compose.

**Sécurité.** client-service signe un JWT qui contient l'identifiant et le rôle. Chaque service REST le vérifie dans un filtre, sans appeler client-service. Les appels entre services utilisent un jeton d'une minute avec le rôle SYSTEME. Le service SOAP n'a pas d'authentification, comme beaucoup de systèmes internes anciens : il n'est publié que sur la machine locale, et la passerelle n'y donne pas accès.

## 5. Flux critique : l'indemnisation

Le paiement touche trois bases. Il n'existe pas de transaction commune, donc sinistre-service orchestre une **saga** : chaque étape est validée séparément et possède une action qui la défait.

```mermaid
sequenceDiagram
    actor G as Gestionnaire
    participant S as sinistre-service
    participant C as contrat-service
    participant B as indemnisation-service (SOAP)
    participant N as notification-service

    G->>S: POST /sinistres/{id}/indemnisation
    S->>S: statut INDEMNISATION_EN_COURS

    S->>C: 1. réserver le plafond
    alt échec
        S->>C: libérer (sans effet si rien n'est réservé)
        S-->>G: INDEMNISATION_ECHOUEE
    end

    S->>B: 2. ordonnerVirement
    alt faute SOAP : RIB ou fonds
        S->>C: libérer
        S-->>G: INDEMNISATION_ECHOUEE
    else délai dépassé
        S->>B: consulterStatut
        Note over S,B: EXECUTE : on continue. Sinon : annuler, libérer, échec.
    end

    S->>C: 3. confirmer le plafond
    alt échec
        S->>B: annulerVirement
        S->>C: libérer
        S-->>G: INDEMNISATION_ECHOUEE
    end

    S->>B: 4. genererQuittance (3 essais)
    Note over S,B: Échec : quittance signalée A_TRAITER_MANUELLEMENT, rien n'est défait.

    S->>S: 5. INDEMNISE et événement enregistré
    S-->>G: INDEMNISE
    S-)N: SinistreIndemnise (RabbitMQ)
    N->>N: email simulé
```

Ce qui rend la saga sûre :

- **Une référence par tentative** (`SIN-12-1`). La réservation et le virement l'utilisent comme clé, donc un appel répété ne paie pas deux fois.
- **Un délai dépassé n'est pas un échec.** L'argent est peut-être parti : on interroge la banque avant de décider.
- **Un journal.** La table `saga_etape` est écrite avant et après chaque appel, dans une transaction séparée.
- **Une reprise automatique.** Si le serveur s'arrête, une tâche retrouve les sagas silencieuses depuis 45 secondes et les rejoue avec la même référence.
- **L'ordre des annulations.** Le plafond n'est libéré qu'une fois le virement annulé.
- **Un événement jamais perdu.** Il est enregistré dans la même transaction que le statut INDEMNISE, puis envoyé dès que RabbitMQ répond. notification-service ignore un événement déjà reçu.

Limite connue : si la banque recevait l'ordre de virement après que la saga l'a cru perdu et annulé, le virement passerait quand même. Le WSDL figé ne permet pas d'annuler d'avance une référence inconnue ; il faudrait un rapprochement comptable.

## 6. Tests

| Test | Contenu |
| --- | --- |
| Collection Postman | Tous les codes HTTP sauf 500, les CRUD, le flux complet, les pannes de la saga, les quatre opérations SOAP et leurs fautes |
| Tests unitaires | Saga avec ses échecs, règles de couverture, JWT |
| Essais manuels | Service arrêté (500), serveur coupé pendant un paiement, RabbitMQ arrêté, lancements simultanés |

Le README explique comment provoquer chaque panne.

## 7. Répartition du travail

**À compléter avec les noms.** Proposition :

| Membre | Services | Autres éléments |
| --- | --- | --- |
| … | client-service, contrat-service | JWT, réservations |
| … | sinistre-service, expertise-service | Saga, diagramme de séquence |
| … | indemnisation-service, notification-service | WSDL, Docker, Postman |
