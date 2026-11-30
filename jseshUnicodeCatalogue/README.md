# jseshUnicodeCatalogue

Produit un catalogue PDF des signes des polices intégrées de JSesh qui ont un équivalent Unicode, pour vérifier la table MdC → Unicode (`jsesh.model.unicode.MdcUnicodeTable`).

Chaque ligne donne : le code du signe, le glyphe JSesh, la chaîne Unicode que JSesh exporterait pour ce code (dessinée avec une police hiéroglyphique Unicode), et ses points de code. Si la police ne sait pas afficher la chaîne, la ligne est en rouge. Les équivalences approximatives (vertes dans les tables de M.-J. Nederhof, que JSesh n'exporte que sur option) sont en vert.

```bash
./gradlew :jseshUnicodeCatalogue:unicodeCatalogue
```

Le PDF est écrit dans `jseshUnicodeCatalogue/build/unicode-catalogue.pdf`.

Options :

- `-Pfont=<fichier .ttf/.otf>` : la police Unicode. Par défaut, NewGardinerOmni (Mark-Jan Nederhof), cherchée dans `~/Library/Fonts` (`NewGardinerOmni4.ttf`, puis `NewGardinerSMP.ttf`, qui ne couvre que le bloc de base). La police d'Andrew Glass (Egyptian Text) convient aussi.
- `-Poutput=<fichier.pdf>` : le fichier produit.

Les signes JSesh sont à l'échelle (A1 a la même hauteur dans les deux colonnes), réduits seulement s'ils ne tiennent pas dans leur case.
