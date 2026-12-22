# Recettes (tablette Android 4.4)

## Installer
1. Sur github.com : New repository, nom `recettes`, **Public**, Create.
2. Dézippez Recettes.zip sur le PC. Ouvrez le dossier, sélectionnez TOUT (Ctrl+A),
   glissez-le sur la page « uploading an existing file », puis Commit changes.
3. Onglet **Actions** : attendez la coche verte (environ 5 min). Ouvrez-la,
   téléchargez **Recettes-APK** en bas de page et dézippez-le : vous avez Recettes.apk.
4. Branchez la tablette en USB et copiez Recettes.apk dans son dossier Download.
5. Tablette : Paramètres > Sécurité > cochez **Sources inconnues**.
6. Tablette : Mes fichiers > Téléchargements > touchez Recettes.apk > Installer.

## Utiliser
- **+** : ajouter une recette. Appui long : Réglages, Modifier, Supprimer.
- Sauvegarde : dans Réglages d'une recette, ou en bas de l'écran du **+**.

## En cas de problème
- Onglet Actions vide : le dossier `.github` n'a pas été envoyé. Faites
  Add file > Create new file, nommez-le `.github/workflows/build.yml`,
  collez le contenu de ce fichier, puis Commit.
- Croix rouge : ouvrez-la, copiez les messages d'erreur et envoyez-les.
- Mise à jour : ne supprimez jamais le fichier `signing/cle.b64` du dépôt.
