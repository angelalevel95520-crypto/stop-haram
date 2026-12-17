# Securite du navigateur Stop Haram

Ce navigateur sert a aller sur Internet : il a donc ete renforce. Voici ce qui est en place, point par point.

## Protection pendant la navigation
- **Protection Google contre les sites dangereux** (Safe Browsing) activee : phishing, logiciels pieges.
- **Sites http bloques** : toute adresse http est forcee en https. Si le site n'a pas de https, la page ne s'ouvre pas.
- **Certificats douteux bloques** : si le certificat d'un site est invalide, la page est bloquee avec un message clair (pas de bouton pour passer outre).
- **Contenu melange interdit** : une page https ne peut pas charger d'elements http.
- **Liens vers d'autres applications bloques** (intent:, file:, content:, etc.) : seules les pages https s'ouvrent.
- **Telechargements bloques** : aucun fichier (APK, exe...) ne peut etre telecharge depuis une page.
- **Fenetres surprises bloquees** (pop-ups, nouvelles fenetres automatiques).
- **Camera, micro et position demandes par un site : toujours refuses.**
- **Cookies tiers bloques** (traceurs de pubs). Les cookies du site visite restent permis pour rester connecte.
- **Aucun mot de passe ni formulaire enregistre** par le navigateur.
- **Aucun acces aux fichiers du telephone** depuis les pages web.

## Protection de l'application
- Aucune sauvegarde automatique des donnees de l'appli.
- Debogage web coupe.
- Le pont interne de l'appli ne repond qu'aux pages https, et refuse les adresses locales (reseau de la maison, box) : protection contre les pages piegees.
- Verification de chaque redirection (5 maximum) pour les images analysees.
- Taille maximale des images analysees limitee.
- Code des parents : stocke sous forme chiffree (PBKDF2, 60 000 tours, sel aleatoire), blocage 5 minutes apres 4 erreurs. Le code est demande aussi pour arreter la protection, y compris depuis la notification.

## Vie privee
- Aucune donnee collectee, aucun compte, aucun serveur a nous.
- L'analyse des images et du son se fait sur le telephone.
- Historique : aucun stockage.

## Limites (honnetete)
- Ce n'est pas aussi sur que Chrome : Chrome est fait par des milliers de personnes depuis des annees. Ce navigateur utilise le moteur d'Android (WebView, fait par Google) : gardez "Android System WebView" a jour dans le Play Store.
- Un site piege tout neuf, pas encore connu de Google, peut passer.
- N'y saisissez pas de mots de passe importants ni de coordonnees bancaires.
- La detection du flou n'est pas parfaite.
- L'APK fourni est signe en mode test (debug).

Fait uniquement avec Claude Code. Le code est public : vous pouvez le lire et scanner l'APK.
