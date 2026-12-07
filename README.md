# Suivi transport scolaire

Application web de suivi des trajets scolaires. Le dépôt est organisé en trois services : interface Angular, API Java/Spring Boot et base PostgreSQL.

## Démarrer

Prérequis : Docker avec Compose.

```sh
docker compose up --build
```

- Interface : http://localhost:4200
- API : http://localhost:8080/api/health
- PostgreSQL : localhost:5432

La carte de démonstration utilise OpenStreetMap et nécessite une connexion internet dans le navigateur.

## Parcours de démonstration

1. Dans **Espace direction**, créez un trajet en saisissant son nom et son type : ramassage vers l’école ou retour vers les maisons. Les trajets de démonstration Trajet 1 et Trajet 2 sont présents par défaut.
2. Cochez ou décochez les enfants à affecter et glissez leurs lignes pour changer l’ordre des arrêts. Cliquez sur **Enregistrer les enfants et l’ordre**. La direction peut aussi supprimer un trajet.
3. Ouvrez **Espace chauffeur**, sélectionnez un trajet et cliquez sur **Démarrer le trajet**. Un seul trajet peut être en cours à la fois. Son état passe à « en cours » et il devient visible uniquement aux familles de ses enfants. Le chauffeur peut le terminer après la simulation ; il ne peut pas modifier les enfants affectés.
4. Connectez-vous à **Famille X** ou **Famille Y**. La famille ne voit que ses trajets en cours, avec leur type, l’ordre de son arrêt et une estimation actualisée toutes les 2,5 secondes. Si aucun trajet n’est en cours, un message d’attente est affiché. Un deuxième onglet permet de déplacer le marqueur et de voir l’estimation changer.
5. Dans l’espace chauffeur, saisissez un incident ou un retard prévu. Le message apparaît aux familles concernées au prochain rafraîchissement ; chacune peut le retirer de son propre écran avec la croix.

Les comptes famille sont des profils de démonstration sans mot de passe. Les trajets et leur ordre d’enfants sont persistés dans PostgreSQL ; les deux trajets d’exemple sont créés automatiquement au premier démarrage. Les positions et messages de démonstration restent en mémoire. Une alerte visuelle d’approche apparaît à 4 minutes ou moins. L’estimation utilise une distance à vol d’oiseau et une vitesse simulée de 25 km/h ; ce n’est pas un calcul d’itinéraire routier.

## Structure

```text
frontend/  Angular : pages, composants et accès API
backend/   Spring Boot : API et domaines métier
```

Les mots de passe Compose sont réservés au développement local.
