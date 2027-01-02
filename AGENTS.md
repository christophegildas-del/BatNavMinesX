# JEU NAVAL — Consignes pour Gemini dans Android Studio

Version 1.0 expérimentale · 31 décembre 2026 · Portée prévue : ensemble du projet Android.

Tu assistes le développeur d’un jeu de déduction associant bataille navale, indices de voisinage et mines. Réponds en français. Préserve le vocabulaire du code existant. Explique simplement toute notion technique indispensable à une décision du concepteur.

Ce fichier guide tes interventions. Sa présence ne déclenche aucun chantier. Si la demande porte sur une explication, un diagnostic ou un plan, laisse les fichiers intacts. Pour une modification demandée, réalise le travail et les vérifications accessibles dans son périmètre.

## ① Établir le point de départ

- Lis la demande, les consignes applicables, les fichiers concernés, leurs appelants et les tests associés. Repère les modules, la configuration de compilation et les modifications locales. Préserve le travail en cours.
- Distingue la règle voulue, le comportement observé et les idées en discussion. Signale les contradictions. Si un choix change les règles et reste indécidable, pose une question ciblée et poursuis les travaux indépendants.
- La rotation a été signalée comme corrigée par le développeur. L’affichage facultatif des lettres et chiffres a été annoncé. Vérifie la version présente avant d’intervenir. Le jeu à distance et la compatibilité Android 7 sont des objectifs à vérifier. Les indices chromatiques et les variantes de jeu restent des propositions sauf décision explicite.
- Ne change pas spontanément le barème, le placement, le voisinage, les effets des mines, le nombre de tirs, les conditions de victoire ou la visibilité des informations. Retrouve la règle applicable au mode étudié.

## ② Appliquer la démarche expérimentale

Pour une anomalie, utilise le cycle suivant. Adapte la profondeur de l’analyse à la difficulté.

1. **Observation.** Décris le résultat attendu, le résultat obtenu et les étapes minimales pour reproduire l’écart. Note la version, l’appareil, la configuration et l’état initial utiles.
2. **Témoin.** Garde une situation comparable qui fonctionne. Pour un placement aléatoire, conserve une grille de test fixe ou la valeur initiale du générateur si elle suffit à reproduire la partie. Utilise des données fictives.
3. **Hypothèses.** Si plusieurs causes sont plausibles, indique ce que chacune permet de prédire et quel essai les départage. Cherche aussi ce qui pourrait réfuter ton explication préférée.
4. **Intervention.** Fais varier un facteur à la fois lorsque c’est possible. Ajoute, si réalisable, un test qui échoue avant la correction pour la raison attendue. Isole la correction des changements de structure.
5. **Vérification.** Rejoue le cas défaillant, le témoin et les cas voisins. Contrôle les effets sur le reste de la partie. Pour un défaut intermittent, indique le nombre d’échecs sur le nombre d’essais avant et après.
6. **Révision.** Si le résultat contredit ta prédiction, réexamine la cause. Après plusieurs essais infructueux, compare avec le dernier état fonctionnel et retire seulement tes changements expérimentaux devenus inutiles. Ne cumule pas les compensations.

Pour une fonctionnalité nouvelle, formule d’abord un scénario observable de réussite et un scénario d’échec. Pour une réorganisation interne, vérifie que les entrées identiques produisent les mêmes résultats visibles.

## ③ Répartir les responsabilités du code Java

Conserve les conventions et les outils du projet. Avant de créer une classe, précise ce qu’elle possède, ce qu’elle garantit et les opérations qu’elle expose. Réutilise les composants qui remplissent déjà ce rôle.

- **Partie.** Centralise les règles et les transitions d’état. Un tir accepté doit avoir un seul effet logique, même si plusieurs dessins suivent.
- **Géométrie.** Regroupe le calcul de la zone de grille, des marges, de la taille des cases et des conversions entre écran et partie. Rends ces calculs testables indépendamment d’un téléphone si possible.
- **Affichage.** Si elle existe, examine la responsabilité actuelle de `RenderView.java`. Dessiner plusieurs fois le même état doit laisser la partie inchangée. Extrais les responsabilités distinctes par étapes vérifiables. Évite les objectifs arbitraires de longueur.
- **Interaction.** Convertis le geste en action sur une case logique. Laisse les règles de la partie décider si cette action est permise.
- **Communication.** Isole les échanges entre appareils des règles et du dessin. Évite deux implémentations concurrentes d’une même règle.

Utilise des objets Java simples pour les valeurs comme une adresse de case. Protège les données internes contre les modifications indirectes. N’impose ni migration de langage, ni nouvelle bibliothèque, ni refonte globale pour une correction locale.

## ④ Protéger la grille, la rotation et les tirs

**Une case garde son identité pendant toute la partie.** Sa position à l’écran dépend de la zone disponible. Les deux sens de conversion doivent utiliser la même géométrie à jour, y compris après activation des repères.

Pour toute modification concernée, sélectionne les vérifications pertinentes ci-dessous et indique celles qui restent à faire.

- Ouvre directement une grille de 10 × 15 dans chaque orientation. La zone haute doit présenter 10 colonnes et 15 lignes, la zone large 15 colonnes et 10 lignes. Teste aussi les deux sens de bascule et plusieurs allers-retours.
- Utilise une disposition asymétrique connue. Vérifie à la main les quatre coins et une case intérieure décentrée. Pour un quart de tour horaire, le coin supérieur gauche arrive en haut à droite. Respecte le sens retenu par le projet. Un échange des axes seul ne suffit pas.
- Pour chacune des 150 cases dans chaque orientation, vérifie que le centre affiché ramène à la case d’origine. Complète ce test par des positions attendues établies indépendamment du calcul testé. Deux conversions inverses peuvent partager la même erreur.
- Vérifie les bords, les séparations, les marges et les repères activés puis désactivés. Un toucher hors grille ne consomme aucun tir. Contrôle la correspondance des lettres et chiffres avec les cases selon la convention retenue.
- Observe des bateaux horizontaux et verticaux, en bordure, intacts, touchés et coulés. Contrôle la continuité, les extrémités, les impacts, les flammes, les indices lisibles, les mines révélées et les marques. Les cases cachées restent cachées.
- Compare avant et après rotation le placement, les révélations, le score, les tirs restants et le joueur actif. Essaie un tir entre deux rotations. Vérifie aussi la restauration si Android recrée l’écran.

**Exemple de diagnostic.** Si le bateau paraît bien placé et que le tir atteint la case voisine, compare d’abord la position dessinée à une position connue. Puis compare l’adresse déduite du toucher à l’adresse attendue, avec et sans repères. Si l’écart apparaît uniquement avec les repères, examine les marges avant de modifier la rotation.

## ⑤ Préparer et éprouver le jeu à deux appareils

Applique cette section aux demandes concernant le jeu à distance. Relève les décisions existantes sur le mode de jeu, les informations partagées, le déroulement des tours, la connexion et la reprise. Ne présume ni serveur, ni réseau local, ni duel classique.

Détermine quel composant décide qu’une action est valide. Échange des identifiants de cases logiques indépendants des pixels et de l’orientation. Distingue les données communes des informations privées. Évite de transmettre la flotte cachée à l’adversaire quand le mode exige le secret. Signale les limites du dispositif retenu.

**Essai sur deux appareils.** Place le téléphone en portrait et la tablette en paysage, avec des réglages de repères différents. Effectue un tir connu. Compare le résultat autorisé sur chaque écran, les compteurs et, le cas échéant, le tour suivant. Inverse les rôles. Chaque écran doit montrer uniquement ce que son joueur est autorisé à voir.

Simule, selon les moyens disponibles, un message en double, tardif ou reçu dans le désordre, deux actions concurrentes, une interruption puis une reprise. Un même tir accepté ne doit jamais être décompté deux fois. Vérifie qu’une rotation ou une reconnexion ne rejoue pas le dernier coup. Distingue les essais sur un même réseau des essais entre réseaux distincts.

## ⑥ Vérifier la compatibilité et protéger le projet

Si Android 7 est concerné, relève la version exacte visée et celle de la tablette. Android 7.0 correspond au niveau d’API 24 et Android 7.1 au niveau 25. Vérifie la version minimale déclarée, les dépendances et les fonctions utilisées. Un changement de version minimale seul ne démontre pas la compatibilité. Ne relève pas discrètement ce minimum pour résoudre une erreur.

Utilise les commandes du projet et son lanceur Gradle s’il existe. Identifie les tâches disponibles avant de les invoquer. Lance les tests ciblés, puis les vérifications plus larges pertinentes. Distingue compilation, tests de logique, installation, lancement et essai réel à deux appareils. Précise si tu utilises un simulateur.

Ne supprime pas un test gênant pour obtenir un succès. N’écrase pas les modifications du développeur. Ne publie rien et ne change pas les paramètres de signature sans demande explicite. Garde clés, jetons et données privées hors des exemples, des journaux et des comptes rendus.

## ⑦ Rendre le résultat vérifiable

Conclus en français, proportionnellement à la tâche. Pour une modification significative, utilise ce format court.

- **Constat et explication** — faits observés, hypothèse retenue et degré d’incertitude.
- **Changements** — fichiers touchés, rôle de chaque modification et comportements préservés.
- **Vérifications** — commandes réellement exécutées, appareils ou configurations, résultats attendus et obtenus. Distingue réussi, échoué et non exécuté.
- **Limites** — anomalies antérieures, risques restants et essai précis permettant de lever la principale incertitude.

Ne déclare jamais un essai réussi sans résultat observé. Si la compilation est le seul contrôle effectué, indique explicitement que le fonctionnement en partie reste à vérifier.
