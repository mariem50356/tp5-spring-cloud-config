# TP5 — Configuration centralisée avec Spring Cloud Config

> Dépôt de configuration compagnon : https://github.com/mariem50356/tp5-config-repo

**Matière** : Architecture MicroServices — MPSRCC1, Faculté des Sciences de Sfax, 2026-2027
**Réalisé par** : Mariem Amri

## Exécution

**Prérequis** : JDK 17+ (21 recommandé), Maven 3.9+ (intégré à IntelliJ IDEA), Git.

> **Deux dépôts** : le dossier `calculatrice-config-repo/` est un **dépôt Git séparé** (livré à côté de ce projet). Initialisez-le
> (`git init -b main && git add . && git commit -m "feat: configuration initiale"`) avant de lancer `config-service`.

Variable d'environnement obligatoire pour `config-service` : `CONFIG_REPO_URI` (ex. `file:///C:/Users/vous/.../calculatrice-config-repo`, séparateurs `/`).

```bash
mvn clean package -DskipTests
java -jar eureka-service/target/eureka-service-0.0.1-SNAPSHOT.jar                         # 8761
java -jar config-service/target/config-service-0.0.1-SNAPSHOT.jar                         # 9999
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar                         # 8081
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar --server.port=8083      # 2e instance
java -jar historique-service/target/historique-service-0.0.1-SNAPSHOT.jar                 # 8082
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar                       # 8888
```

Profils : `--spring.profiles.active=dev` ou `prod` · Rafraîchissement : `POST /actuator/refresh` sur chaque instance.

## 1. Objectif

Au TP4, chaque microservice embarque son `application.properties` : réglages recopiés dans plusieurs fichiers, valeurs figées dans le `.jar`,
aucune distinction d'environnement, aucun historique. Ce TP ajoute un **serveur de configuration** (`config-service`, port 9999) qui lit un
**dépôt Git** (`calculatrice-config-repo`) et sert les propriétés aux microservices au démarrage.

## 2. Réalisation

### 2.1 Le dépôt Git de configuration

Dépôt séparé du projet (deux dépôts voisins, deux historiques indépendants) :

| Fichier | Portée |
|---|---|
| `application.properties` | tous les services : `eureka.instance.*`, `registry-fetch-interval`, `loadbalancer.cache.ttl`, `forward-headers-strategy`, `calculatrice.equipe` |
| `calcul-service.properties` | `calcul.max-operande`, `calcul.message` |
| `calcul-service-dev.properties` / `-prod.properties` | profils `dev` (limite 100) et `prod` (limite 1 000 000) |
| `historique-service.properties` (+ `-dev`, `-prod`) | `historique.max-operations`, `historique.message` |

Chaque modification est un **commit** (auteur, date, retour arrière possible).

### 2.2 `config-service`

Application Spring Boot avec `@EnableConfigServer` et la dépendance `spring-cloud-config-server`. Le dépôt est désigné par la variable d'environnement `CONFIG_REPO_URI` :

```properties
spring.cloud.config.server.git.uri=${CONFIG_REPO_URI}
```

L'API REST est `GET /{service}/{profil}` : par exemple `http://localhost:9999/calcul-service/default`. La réponse liste les sources de la plus spécifique à la plus générale
et le champ `version` (identifiant du commit servi).

### 2.3 Les clients

`calcul-service` et `historique-service` reçoivent `spring-cloud-starter-config` et `spring-boot-starter-actuator`. Leur fichier local ne garde que le nom, le port, l'adresse de l'annuaire et :

```properties
spring.config.import=optional:configserver:http://localhost:9999
management.endpoints.web.exposure.include=health,env,refresh
```

Ordre de priorité des sources (de la plus forte à la plus faible) : ligne de commande › `{service}-{profil}.properties` › `{service}.properties` ›
`application.properties` du dépôt › fichier local › valeurs par défaut de Spring.

Lecture des propriétés en Java :

- `calcul-service` : `@Value` dans un bean `@RefreshScope` (`ConfigController`, `CalculController`), limite `calcul.max-operande` appliquée aux opérandes ;
- `historique-service` : classe `@ConfigurationProperties(prefix = "historique")` (`HistoriqueParams`), limite `historique.max-operations` (`409 Conflict` si l'historique est plein).

### 2.4 Rafraîchissement à chaud

`POST /actuator/refresh` recharge la configuration d'une instance sans la redémarrer ; la réponse liste les propriétés modifiées (`config.client.version` change à chaque commit).
Les beans `@RefreshScope` sont recréés, les beans `@ConfigurationProperties` sont re-liés. Il faut **un refresh par instance**.

## 3. Tests

| Test | Résultat |
|---|---|
| `GET :9999/calcul-service/default` | `calcul.max-operande` = 2000, `version` = commit courant |
| Limite abaissée à 500, commit, `POST /actuator/refresh` | réponse : `config.client.version`, `calcul.message`, `calcul.max-operande` |
| `GET /calcul/somme?a=600&b=1` après refresh | `400` — « operande hors limite (max 500) » |
| Limite remise à 2000, commit, refresh | la même requête répond `601` |
| `GET :8888/historique-service/operations/config` | `maxOperations` = 50 |

![Configuration servie pour calcul-service](captures/02-config-calcul-service.png)
![Refresh de l'instance 8081](captures/09-refresh-8081.png)
![Refresh de l'instance 8083](captures/10-refresh-8083.png)
![Limite à 500 : requête refusée](captures/11-limite-500-refusee.png)
![Limite restaurée à 2000](captures/12-limite-2000-restauree.png)
![Configuration d'historique-service par la passerelle](captures/15-passerelle-historique-config.png)

> 📝 **Captures à ajouter** : `git log --oneline` du dépôt (au moins trois commits), `GET /calcul/config` avant et après le refresh,
> profils `dev` et `prod` (partie F), `GET /actuator/env/calcul.max-operande`, et l'expérience D.2 (démarrage sans `config-service`).

## 4. Réponses aux questions

**A.4.1 Pourquoi pas l'annuaire ?** Le client de configuration s'exécute pendant la préparation de l'environnement, avant la création des beans et avant le client Eureka :
l'adresse du serveur de configuration doit donc être connue d'avance (`spring.config.import`).

**A.4.2 Panne du serveur de configuration.** Les calculs continuent (la configuration est déjà en mémoire). Relancer `calcul-service` pendant la panne : il démarre sans les propriétés du dépôt
(`optional:`) et échoue à la création du bean (`Could not resolve placeholder 'calcul.max-operande'`).

**A.4.3 Refresh sur une seule instance.** L'instance rafraîchie renvoie la nouvelle valeur, l'autre l'ancienne : selon l'instance choisie par la passerelle, le client obtient des réponses
différentes pour la même requête (incohérence).

**B.1 Identifiants.** `calcul-service:8081` et `calcul-service:8083`. Le serveur ne remplace pas les `${...}` : chaque instance les résout avec **ses propres** valeurs locales de
`spring.application.name` et de `server.port`.

**C.1 Valeur retenue.** `100` (source `calcul-service-dev.properties`) : c'est la source la plus spécifique (service + profil), priorité 2 du tableau A.2.

**C.2 Service inconnu sans erreur.** Avantage : un service qui n'a pas de fichier reçoit quand même les propriétés communes. Inconvénient : un `spring.application.name` mal orthographié passe
inaperçu ; le service démarre avec une configuration incomplète et l'erreur n'apparaît que plus tard.

**D.1 `server.port` et `spring.application.name`.** Ils viennent du fichier local (ou de la ligne de commande), pas du serveur : la source indiquée est le `application.properties` du `.jar`.

**D.2 Arrêt de `config-service`.** Avec `optional:`, le démarrage continue puis échoue au premier `@Value` sans valeur ; sans `optional:`, il échoue tout de suite avec une erreur explicite
(*fail fast*), plus claire. Un microservice dépend de son serveur de configuration **pour démarrer**, pas pour fonctionner ensuite.
> 📝 À compléter avec les messages observés.

**D.3 Configuration lisible par tous via la passerelle.** Deux moyens : ne pas exposer `CONFIG-SERVICE` par la passerelle (exclure sa route) ou l'authentifier avec Spring Security ;
chiffrer les valeurs sensibles (`{cipher}`) ou utiliser Vault.

**E.1 Rien à recharger dans le serveur.** Il relit le dépôt à chaque requête et ne garde rien en mémoire : ce sont les clients qui conservent une copie de la configuration.

**E.2 Ce qui est relu après un refresh.**

| Cas | Relu ? |
|---|---|
| `@Value` dans un bean `@RefreshScope` | Oui (bean recréé) |
| `@Value` dans un bean ordinaire | Non |
| Attribut d'un bean `@ConfigurationProperties` | Oui (re-lié) |

Règle : pour une configuration modifiable à chaud, utiliser `@ConfigurationProperties` ou `@RefreshScope`.

**E.3 Modification non validée.** Le serveur lit les **commits** du dépôt : sans `git commit`, la nouvelle valeur n'apparaît pas et `version` ne change pas. Un dépôt distant (`https://...`)
se comporterait de la même façon (le serveur clone et met à jour les commits ; il faut en plus un `git push`).

**F.1 `calcul-service-prod.properties`.** `calculatrice.equipe` et `eureka.instance.*` viennent de `application.properties` du dépôt (propriétés communes) : inutile de les recopier.

**F.2 Battements Eureka par défaut en production.** Créer `application-prod.properties` dans le dépôt avec `eureka.instance.lease-renewal-interval-in-seconds=30`
(et `lease-expiration-duration-in-seconds=90`).

**Synthèse**

1. *Tableau A.3* : dépôt Git (B), serveur (C), clients et `@Value` / `@ConfigurationProperties` (D), refresh (E), profils (F).
2. *Démarrage d'`historique-service` en `dev`* : lit son fichier local → `GET :9999/historique-service/dev` → le serveur lit `historique-service-dev.properties`, `historique-service.properties`,
   `application.properties` → l'environnement donne `historique.max-operations=3` (fichier `-dev`) → inscription dans Eureka.
3. *Propriétés locales* : `spring.application.name` (c'est le `{nom}` demandé au serveur), `spring.config.import` (adresse du serveur, à connaître avant de lui parler) et `server.port` (propre à chaque instance).
4. *`optional:`* : avantage : démarrage possible sans serveur (développement) ; inconvénient : démarrage avec une configuration incomplète. En production : sans `optional:` (échec rapide).
5. *Spring Cloud Bus* : introduit un courtier de messages (RabbitMQ ou Kafka) ; `/actuator/busrefresh` remplace `/actuator/refresh` et rafraîchit toutes les instances en une requête.
6. *`@Value` + `@RefreshScope` / `@ConfigurationProperties`* : `@Value` est simple pour une propriété isolée mais demande `@RefreshScope` et une conversion à la main ;
   `@ConfigurationProperties` regroupe, convertit les types, et se re-lie tout seul au refresh : préférable pour un groupe de propriétés.
7. *Chiffrement* : valeurs `{cipher}...` produites par `/encrypt` (`/decrypt` pour le contrôle) ; la clé est détenue par le serveur de configuration, qui déchiffre avant d'envoyer la valeur (par défaut).
8. *Passerelle cliente* : ajouter `spring-cloud-starter-config`, `spring.config.import` dans `application.yml` et un fichier `gateway-service.properties` dans le dépôt ; on y gagne la configuration centralisée et le refresh.
   L'annuaire pourrait l'être aussi, car il n'a pas besoin de découverte pour joindre le serveur.
9. *Retour arrière* : `git revert` du commit fautif (un commit), puis `POST /actuator/refresh` sur chaque instance : aucune reconstruction ni redéploiement.
10. *Mode `native`* : on perd l'historique Git (auteur, date, retour arrière, audit) ; suffisant pour le développement local ou un petit environnement sans contrainte d'audit.
11. *Sans IntelliJ* : `mvn clean package` à la racine, puis `java -jar` dans l'ordre `eureka-service`, `config-service` (avec `CONFIG_REPO_URI`), `calcul-service` (8081, puis 8083 avec `--server.port=8083`),
    `historique-service`, `gateway-service` ; profils par `--spring.profiles.active=dev|prod`.
