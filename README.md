# Assurance et sinistres

Projet « SOA et Services Web », ESSTHS, 3ème année LI, 2026-2027.

L'application suit un sinistre de bout en bout : l'assuré le **déclare**, un expert l'**expertise**, l'assurance l'**indemnise**. De nouveaux microservices REST cohabitent avec un ancien système de paiement SOAP dont le contrat (WSDL) ne change plus.

Le rapport du projet est dans [docs/RAPPORT.md](docs/RAPPORT.md).

## Installation

Il faut seulement [Docker](https://docs.docker.com/get-docker/) avec Docker Compose, environ 4 Go de mémoire libre et une connexion internet pour le premier lancement.

```bash
git clone https://github.com/caveman01011/projet-soa.git
cd projet-soa
docker compose up -d --build --wait
```

Le premier lancement télécharge WildFly et les dépendances, il prend donc plusieurs minutes. Ensuite, ouvrir <http://localhost:8080>.

| Compte de démonstration | Email | Mot de passe |
| --- | --- | --- |
| Gestionnaire | `gestionnaire@assurance.tn` | `Gestion123!` |
| Expert | `expert@assurance.tn` | `Expert123!` |
| Assuré, avec un contrat | `assure@assurance.tn` | `Assure123!` |

```bash
docker compose logs -f sinistre-service   # suivre un service
docker compose down                       # arrêter
docker compose down -v                    # arrêter et effacer les données
```

Les valeurs par défaut (secret JWT, mots de passe) conviennent à une démonstration. Pour les changer, copier `.env.example` en `.env` avant le premier lancement.

## URL des services

La passerelle <http://localhost:8080> donne accès à toutes les API REST. Chaque service est aussi joignable directement :

| Service | Type | Adresse directe |
| --- | --- | --- |
| client-service | REST | <http://localhost:8081/api> |
| contrat-service | REST | <http://localhost:8082/api> |
| sinistre-service | REST | <http://localhost:8083/api> |
| expertise-service | REST | <http://localhost:8084/api> |
| indemnisation-service | SOAP | <http://localhost:8085/indemnisation?wsdl> |
| notification-service | Consommateur d'événements | <http://localhost:8086/api/notifications> |

Chaque service REST répond aussi sur `/api/health`.

### Opérations REST

Toutes demandent un en-tête `Authorization: Bearer <jeton>`, sauf l'inscription et la connexion.

| Méthode et chemin | Rôle | Effet |
| --- | --- | --- |
| `POST /api/auth/register` | public | Créer un compte assuré |
| `POST /api/auth/login` | public | Obtenir un JWT |
| `GET /api/clients?role=`, `POST /api/clients` | gestionnaire | Lister, créer un compte avec un rôle |
| `GET`, `PUT`, `DELETE /api/clients/{id}` | soi-même, gestionnaire | Lire, modifier, supprimer |
| `GET /api/contrats?clientId=` | assuré, gestionnaire | Lister (un assuré ne voit que les siens) |
| `GET /api/contrats/{id}` | assuré, gestionnaire | Lire |
| `POST /api/contrats`, `PUT`, `DELETE /api/contrats/{id}` | gestionnaire | Créer, modifier, supprimer |
| `POST /api/contrats/{id}/reservations` | système | Réserver le plafond |
| `PUT`, `DELETE /api/contrats/{id}/reservations/{ref}` | système | Confirmer, libérer |
| `POST /api/sinistres` | assuré | Déclarer |
| `GET /api/sinistres?statut=&page=&taille=` | assuré, gestionnaire | Lister par page |
| `GET`, `PUT`, `DELETE /api/sinistres/{id}` | assuré, gestionnaire | Lire, modifier, supprimer |
| `POST /api/sinistres/{id}/expertise` | gestionnaire | Désigner un expert |
| `POST /api/sinistres/{id}/indemnisation` | gestionnaire | Payer (lance la saga) |
| `GET /api/sinistres/{id}/indemnisation` | gestionnaire | Journal de la saga |
| `POST /api/sinistres/{id}/rejet` | gestionnaire | Rejeter avec un motif |
| `GET /api/experts`, `POST /api/experts` | gestionnaire | Lister, enregistrer un expert |
| `GET /api/missions?sinistreId=`, `GET /api/missions/{id}` | expert, gestionnaire | Consulter les missions |
| `PUT /api/missions/{id}/rapport` | expert désigné | Déposer le rapport |
| `DELETE /api/missions/{id}` | gestionnaire | Annuler une mission |
| `GET /api/notifications` | assuré, gestionnaire | Lire les emails simulés |

« Système » désigne les appels entre services : aucun compte utilisateur n'a ce rôle.

### Codes HTTP

| Code | Sens |
| --- | --- |
| 200 | Succès |
| 201 | Ressource créée |
| 400 | Données ou JSON invalides |
| 401 | Jeton absent, invalide ou expiré, ou mauvais mot de passe |
| 403 | Rôle insuffisant, ou ressource d'un autre utilisateur |
| 404 | Ressource introuvable |
| 409 | Opération interdite dans l'état actuel (déjà payé, email déjà pris...) |
| 500 | Panne interne, ou service distant qui ne répond pas |

Toutes les erreurs ont la même forme :

```json
{"code": "CONTRAT_INTROUVABLE", "message": "Contrat 42 introuvable", "status": 404}
```

## Exemples

Se connecter et garder le jeton :

```bash
JETON=$(curl -s http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"assure@assurance.tn","motDePasse":"Assure123!"}' \
  | sed 's/.*"token":"\([^"]*\)".*/\1/')
```

Déclarer un sinistre :

```bash
curl -i http://localhost:8080/api/sinistres \
  -H "Authorization: Bearer $JETON" -H 'Content-Type: application/json' \
  -d '{"contratId":1,"type":"ACCIDENT","dateSurvenance":"2026-12-20","description":"Choc arrière","ribBeneficiaire":"12345678901234567890"}'
```

Interroger le système SOAP :

```bash
curl http://localhost:8085/indemnisation -H 'Content-Type: text/xml' -d '
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:v1="http://banque.assurance.tn/indemnisation/v1">
  <soapenv:Body>
    <v1:consulterStatut><v1:reference>SIN-1-1</v1:reference></v1:consulterStatut>
  </soapenv:Body>
</soapenv:Envelope>'
```

Si ce virement n'existe pas encore, la réponse est une faute `VirementInconnuFault` : c'est normal.

## Tests

**Postman.** Importer [postman/assurance.postman_collection.json](postman/assurance.postman_collection.json), puis « Run collection ». Les requêtes s'enchaînent dans l'ordre et vérifient leurs réponses. En ligne de commande :

```bash
npx newman run postman/assurance.postman_collection.json
```

**Tests unitaires** (JDK 21 et Maven) : `mvn test`. Ils couvrent les échecs de la saga, la couverture du contrat et le JWT.

## Provoquer les pannes en démonstration

| Cas | Comment | Résultat attendu |
| --- | --- | --- |
| Garantie absente | Déclarer un VOL avec le contrat de démonstration | 201, statut REJETE |
| Réservation en panne | `PUT /api/simulation` avec `{"echecReserver": true}` | INDEMNISATION_ECHOUEE, aucun virement |
| Virement refusé | RIB qui commence par `000` | INDEMNISATION_ECHOUEE, plafond libéré |
| Banque trop lente | RIB qui commence par `888` | INDEMNISE : la saga vérifie le statut au lieu de payer deux fois |
| Confirmation en panne | `PUT /api/simulation` avec `{"echecConfirmer": true}` | INDEMNISATION_ECHOUEE, virement annulé, plafond libéré |
| Quittance en panne | RIB qui commence par `999` | INDEMNISE, quittance `A_TRAITER_MANUELLEMENT` |
| Double paiement | Relancer l'indemnisation d'un sinistre payé | 409 |
| Service arrêté | `docker compose stop contrat-service`, puis déclarer | 500, code SERVICE_INDISPONIBLE |
| Serveur coupé pendant le paiement | RIB `888...`, puis `docker compose kill sinistre-service` et `docker compose start sinistre-service` | La saga reprend seule en moins d'une minute environ après le redémarrage |

`PUT /api/simulation` demande le rôle gestionnaire. Envoyer `{}` coupe les pannes. Les variables `SIMULER_ECHEC_...` de `.env.example` font la même chose au démarrage.

## Organisation du code

```
commun/                  JWT, format des erreurs et /health, partagés par les services REST
client-service/          et les cinq autres services, tous organisés ainsi :
  model/                   entités JPA
  service/                 règles métier et transactions
  resource/                RestRouter, ressources REST et objets JSON
  META-INF/persistence.xml
gateway/                 nginx et la page web
docker/                  image WildFly, source de données, création des bases
postman/                 collection exportée
docs/                    rapport
```

À lire en premier : [SagaIndemnisation.java](sinistre-service/src/main/java/tn/assurance/sinistre/service/SagaIndemnisation.java) pour le paiement et [indemnisation.wsdl](indemnisation-service/src/main/webapp/WEB-INF/wsdl/indemnisation.wsdl) pour le contrat SOAP.
