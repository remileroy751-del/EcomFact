# EcomFact – application Android

EcomFact permet de gérer les relevés d'électricité et les factures de 1 à 10 chambres. L'application fonctionne localement sur le téléphone : aucune connexion à un serveur ou compte utilisateur n'est nécessaire.

## Fonctionnalités

- Paramétrage initial guidé : nombre de chambres (1 à 10), nom du responsable, index de départ, tarif du kWh et vidange de poubelle.
- FCFA comme devise par défaut (FCFA, EUR et USD disponibles dans les paramètres).
- Téléphone du responsable facultatif, avec préfixe `00228` suggéré dans le champ.
- Formulaire de relevé groupé : les anciens index sont préremplis et l'utilisateur saisit uniquement les nouveaux index.
- Calcul automatique : `(nouvel index - ancien index) × tarif + solde impayé reporté + poubelle`.
- Menu **Recouvrement** : saisie des paiements par chambre, paiements partiels ou successifs, historique des règlements et calcul automatique du solde restant.
- Chaque paiement réduit immédiatement le solde de la chambre. À la prochaine facturation, seul le solde restant est reporté automatiquement dans la ligne « IMPAYÉ ».
- Le solde inclut la consommation et la poubelle de chaque nouvelle facture, ainsi que les impayés précédents, moins tous les règlements enregistrés.
- Après validation, chaque nouvel index devient automatiquement l'ancien index du prochain relevé.
- Date de facture = date du téléphone au moment de la création ; date limite = date de création + 2 jours.
- Historique, consultation, modification et suppression des factures.
- Export PNG vers `Pictures/EcomFact` et partage de l'image via WhatsApp si installé (l'utilisateur choisit le destinataire dans WhatsApp).
- Paramètres avancés pour modifier les tarifs, la devise, le nombre de chambres, les noms, index et contacts.
- Données conservées localement dans les préférences de l'application.

## Compiler automatiquement l'APK avec GitHub

1. Décompressez le ZIP.
2. Créez un dépôt GitHub vide.
3. Déposez **le contenu** du dossier `EcomFact` à la racine du dépôt (le dossier `.github/workflows` doit être présent à la racine).
4. Faites le premier commit/push sur la branche `main` ou `master`.
5. Ouvrez l'onglet **Actions** du dépôt. Le workflow **Build EcomFact APK** se lance automatiquement à chaque push.
6. Quand l'exécution est terminée avec le statut vert, ouvrez l'exécution puis téléchargez l'artefact **EcomFact-APK**. Il contient `app-debug.apk`.
7. Transférez l'APK sur le téléphone Android et installez-le. Si nécessaire, autorisez temporairement l'installation depuis cette source dans les paramètres Android.

Le workflow utilise JDK 17, Gradle 8.9 et Android Gradle Plugin 8.7.3. Il privilégie un miroir Google de Maven Central pour limiter les erreurs HTTP 429, conserve les dépôts officiels en secours et relance la compilation jusqu’à trois fois en cas d’échec temporaire. Il produit un APK debug installable pour les essais. Pour une distribution publique, il faudra ensuite générer un APK/AAB signé avec une clé de signature privée.

## Règles de calcul

Exemple de la facture fournie :

- Ancien index : 122
- Nouvel index : 149
- Consommation : 27 kWh
- Tarif : 150 FCFA/kWh
- Énergie : 27 × 150 = 4 050 FCFA
- Impayé reporté : 4 650 FCFA
- Poubelle : 300 FCFA
- Total à payer : 9 000 FCFA

## Exemple de recouvrement

Pour une facture de 5 000 FCFA, si le locataire règle 3 000 FCFA dans le menu Recouvrement, le solde de sa chambre devient automatiquement 2 000 FCFA. Ce solde est reporté sur sa prochaine facture. Les paiements supérieurs au solde restant sont refusés afin d'éviter un solde négatif.

La vidange de poubelle est appliquée à chaque chambre et chaque période de facturation, selon le montant défini dans les paramètres.

## Structure

- `app/src/main/java/com/ecomfact/app/MainActivity.kt` : écrans, calculs, stockage, export et partage.
- `app/src/main/res/drawable/ecomfact_logo.xml` : logo vectoriel de l'application.
- `app/src/main/AndroidManifest.xml` : configuration Android et partage sécurisé des images.
- `.github/workflows/android.yml` : compilation automatique de l'APK sur GitHub Actions.

## Remarque sur WhatsApp

Android transmet l'image de la facture à WhatsApp si l'application est installée. Pour des raisons liées au fonctionnement du partage Android/WhatsApp, l'utilisateur doit confirmer le contact ou la conversation dans WhatsApp ; l'application ne peut pas envoyer silencieusement la facture à un numéro.

## Correction de compilation JVM
Java et Kotlin ciblent désormais tous deux JVM 17, conformément au JDK 17 configuré dans GitHub Actions.

## Modification et suppression d'une facture

- Supprimer une facture retire sa consommation et sa poubelle du solde de la chambre. Les paiements restent enregistrés : un trop-perçu devient une avance, déduite de la facture suivante.
- Modifier une facture ajuste le solde de la différence. La ligne « Impayé » n'est modifiable que sur la dernière facture de la chambre.
- Pour la dernière facture, l'index de référence de la chambre est aussi mis à jour.
- Les factures suivantes déjà établies ne sont pas recalculées.

## Configuration des chambres

- Au premier lancement : étape 1 (nombre de chambres, tarif, poubelle), puis étape 2 : un seul formulaire pour le nom et l'index initial de toutes les chambres, avec un seul bouton de validation.
- Plus tard : Paramètres avancés > Configurer les chambres. Les soldes impayés sont conservés ; les chambres ajoutées démarrent à zéro.
