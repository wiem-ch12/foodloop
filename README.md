# FoodLoop — plateforme de redistribution des surplus alimentaires

Mini-projet *Architecture SOA et services web* (LSI3, FSS 2026-2027) : XML/XSD/XPath, service **SOAP** (Jakarta XML Web Services + JAXB),
service **REST** (Jersey/JAX-RS) connecté à **MySQL**, interface **web**.

```
foodloop/
├── pom.xml                 # parent Maven (3 modules)
├── database/               # schema.sql + seed.sql (jeu de données fictif)
├── xml/                    # A1 : XML, XSD, XPath (JAXP) -> samples/, xsd/, XmlDemo.java
├── service-soap/           # A3 : service SOAP + JAXB + client proxy + tests JUnit + exemples SoapUI
├── backend-rest/           # B1/B2 : API REST + persistance JDBC + interface web (src/main/resources/web)
└── README.md
```

## Architecture

```
Navigateur (HTML/JS) --HTTP/JSON--> API REST (Jersey/Grizzly :8080) --JDBC--> MySQL
                                          |
                                          +--SOAP/XML (proxy généré depuis le WSDL)--> Service SOAP (:8081)
```
- Couches du backend REST : `model` (records) → `dao` (SQL) → `service` (règles métier, transactions) → `api` (ressources JAX-RS).
- Le service SOAP est **sans état et indépendant** : il encapsule la règle « une demande est-elle valide ? » (`validateRequest`)
  et le calcul d'urgence (`evaluateUrgency`). Le backend REST l'appelle à chaque soumission de demande.

## Prérequis
JDK 17+ (testé conceptuellement sur 17/21), Maven 3.9+, MySQL 8 (ou mode démo H2 sans installation).

## Installation et lancement

```bash
# 1. Base de données MySQL
mysql -u root -p < database/schema.sql
mysql -u root -p foodloop < database/seed.sql

# 2. Compilation (depuis la racine)
mvn clean install

# 3. Service SOAP (terminal 1)         WSDL : http://localhost:8081/foodloop/validation?wsdl
cd service-soap && mvn exec:java

# 4. API REST + interface web (terminal 2)  -> http://localhost:8080/
cd backend-rest
export DB_URL="jdbc:mysql://localhost:3306/foodloop?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USER=root DB_PASS=votre_mot_de_passe
mvn exec:java
```
**Mode démo sans MySQL** (base H2 en mémoire, schéma + données chargés automatiquement) :
```bash
cd backend-rest
DB_URL="jdbc:h2:mem:foodloop;MODE=MySQL;DB_CLOSE_DELAY=-1" DB_USER=sa DB_INIT=true mvn exec:java
```
Variables : `HTTP_PORT` (8080), `SOAP_PORT` (8081), `SOAP_WSDL`, `DB_URL`, `DB_USER`, `DB_PASS`, `DB_INIT`.

Comptes de démo (mot de passe `password123`) : `primeur@foodloop.tn` (commerçant), `boulanger@foodloop.tn` (commerçant),
`espoir@foodloop.tn` (association validée), `entraide@foodloop.tn` (association NON validée), `admin@foodloop.tn`.

## A1 — XML, XSD, XPath
```bash
cd xml && mvn exec:java        # valide offre.xml / offres.xml / resume-redistribution.xml, rejette offre-invalide.xml, lance 8 requêtes XPath
```

## A3 — Cycle de vie du service SOAP
| Étape | Où |
|---|---|
| Exposition (`@WebService`, `@WebMethod`, `@WebParam`) | `FoodRequestValidation.java` (SEI), `FoodRequestValidationImpl.java` |
| Publication + WSDL/XSD | `SoapServer.java` → `?wsdl` et `?xsd=1` |
| Consommation (proxy) | `ValidationClient.java` (`mvn exec:java -Dexec.mainClass=com.foodloop.soap.ValidationClient`) ou `wsimport http://localhost:8081/foodloop/validation?wsdl` |
| Tests / SOAP Fault | SoapUI avec `service-soap/samples/soap-request-*.xml` ; tests JUnit : `mvn test` |
| JAXB | `RequestInfo`, `ValidationResult`, `UrgencyResult` ; démo `JaxbDemo.java` |

## B1/B2 — API REST (JSON, jeton `Authorization: Bearer <token>`)
| Verbe | URI | Rôle / codes |
|---|---|---|
| POST | /api/auth/register · /api/auth/login | 201 / 200 · 400, 401, 409 |
| GET | /api/categories | liste |
| GET | /api/offers?category=&q=&mine= | catalogue (offres disponibles, non expirées) |
| GET/POST/PUT/DELETE | /api/offers[/{id}] | CRUD offre (commerçant propriétaire) · 201+Location, 204, 400, 403, 404, 409 |
| GET | /api/offers/{id}/urgency | appelle le SOAP `evaluateUrgency` |
| POST | /api/offers/{id}/requests | demande (association) → validation SOAP · 201, 422 (refus métier), 503 (SOAP indisponible) |
| GET | /api/offers/{id}/requests · /api/requests · /api/requests/{id} | consultation |
| PATCH | /api/requests/{id}/status `{"status":"ACCEPTED|REJECTED|CANCELLED"}` | transaction + verrou `SELECT … FOR UPDATE` |
| POST | /api/requests/{id}/confirm-pickup | commerçant : ACCEPTED→COLLECTED ; association : COLLECTED→COMPLETED |
| GET | /api/dashboard/summary · /api/notifications | indicateurs / notifications |
| GET/PATCH | /api/admin/users · /api/admin/associations/{id}/verification | administration |

Exemple :
```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"espoir@foodloop.tn","password":"password123"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')
curl -s localhost:8080/api/offers -H "Authorization: Bearer $TOKEN"
curl -s -X POST localhost:8080/api/offers/1/requests -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"quantityRequested":5,"message":"Merci"}'
```

## Règles métier implémentées
Quantité > 0 et ≤ stock · date limite future · association validée · seul le propriétaire modifie/supprime son offre ·
acceptation = réservation du stock dans une transaction (pas de sur-réservation) · historique de tous les changements de statut ·
offres expirées masquées automatiquement.

## Correspondance avec la grille d'évaluation
A1 `xml/` · A2 architecture en couches + 2 styles de services (SOAP métier / REST ressources) · A3 `service-soap/` ·
B1-B2 `backend-rest/` · B3 `backend-rest/src/main/resources/web/index.html` · B4 vidéo : à réaliser par l'équipe 
B5 sujet FoodLoop · B6 à rédiger dans le rapport (voir ci-dessous).

### Pistes pour le rapport (B6)
- **Application répartie** : navigateur, API REST, service SOAP et MySQL sont des composants indépendants qui communiquent par réseau.
- **Contrat** : le WSDL (SOAP) décrit opérations et types ; côté REST, le contrat = URI + verbes + JSON (documenté ci-dessus).
- **Proxy / skeleton** : `Service.getPort(...)` côté client = proxy (stub) ; `FoodRequestValidationImpl` publié par `Endpoint` = skeleton côté serveur.
- **Ressource REST** : offre, demande, notification ; identifiée par URI, manipulée par GET/POST/PUT/PATCH/DELETE.
- **RMI / CORBA** : liés à Java (RMI) ou à un ORB et IDL (CORBA), protocoles binaires ; SOAP/REST reposent sur HTTP + XML/JSON, donc interopérables entre langages et traversent les pare-feux.
- **Pourquoi SOAP ici ?** Règle métier à contrat strict et typé (WSDL/XSD, SOAP Fault). **Pourquoi REST ?** CRUD de ressources, léger, JSON pour l'interface web.

## Limites connues
Mots de passe hachés en SHA-256 salé statiquement (utiliser BCrypt en production) · jetons en mémoire · connexion JDBC sans pool (ajouter HikariCP) ·
FoodLoop ne certifie pas la sécurité sanitaire des aliments.
