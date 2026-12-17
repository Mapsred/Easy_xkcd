# Actions futures

## Recherche Reddit : le bouton « Open Reddit Thread » ne trouve jamais de fil

Reddit refuse les accès JSON anonymes (`/r/xkcd/search.json`, `about.json`, `api.reddit.com`)
avec un HTTP 403 « blocked by network security », quel que soit le User-Agent.
`old.reddit.com` redirige vers la page de connexion. L'app n'en plante plus :
`RedditSearchApi.findThread` renvoie `null` et l'app affiche « thread not found ».

Pistes :
- [ ] **Repli sur le navigateur (recommandé)** : si la recherche échoue, ouvrir la page de recherche
      `https://www.reddit.com/r/xkcd/search?q=<titre>&restrict_sr=on`. Simple, sans compte, mais
      l'utilisateur arrive sur une liste de résultats au lieu du fil.
- [ ] **OAuth « application-only »** : enregistrer une app Reddit pour obtenir un client ID,
      récupérer un jeton puis interroger `oauth.reddit.com`. Plus lourd, et l'accès à l'API Reddit est désormais restreint.
- [ ] Vérifier depuis un autre réseau que le blocage n'est pas propre au réseau de test.

## Migration Material 3

- [ ] Tester le dialogue de crash ACRA (`CrashReportActivity`), qui n'est actif qu'en release.
- [ ] Sans couleurs dynamiques, le sélecteur Système / Clair / Sombre prend le violet par défaut de
      Material 3 au lieu de la couleur d'accent.
- [ ] Vérifier la recherche de la barre d'outils et l'icône favori active avec les couleurs dynamiques.
- [ ] Migrer `CardView` vers `MaterialCardView`, `Toolbar` vers `MaterialToolbar` et le champ du
      dialogue de crash vers `TextInputLayout`.

## Bugs connus

- [ ] What If : l'icône favori disparaît après la fermeture de la recherche, parce que l'activité et
      le fragment utilisent le même identifiant `action_search`.

## Build et dépendances

- [ ] Passer à ACRA 5.14.x une fois le projet en Kotlin 2.4 et en compileSdk 37 (la 5.14.2 exige les deux).
- [ ] Warnings restants pendant la fusion des manifestes des tests unitaires : les marqueurs
      `tools:node="remove"` de `WorkManagerInitializer` et `AcraContentProvider` ne trouvent pas leur cible,
      car les manifestes des bibliothèques n'y sont pas fusionnés. Ils sont sans effet, à faire taire si possible.
- [ ] `gradlew` a perdu son bit exécutable dans la copie locale (100755 → 100644). Ne pas commiter ce changement.
