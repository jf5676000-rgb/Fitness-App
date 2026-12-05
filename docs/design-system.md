# Design system

Source unique : `core/designsystem/src/main/kotlin/io/pulsefit/designsystem/theme/Tokens.kt`
et `design/tokens.json`. Le fichier JSON est la copie lisible par les outils de design ;
les deux sont vérifiés par `TokensTest`.

## Couleurs

| Token | Valeur | Usage |
|---|---|---|
| Background | `#000000` | fond global |
| Surface | `#111111` | cartes, barres, champs |
| SurfaceElevated | `#171717` | feuilles, boutons secondaires |
| Outline | `#2A2A2A` | bordures 1 dp |
| TextPrimary | `#FFFFFF` | titres, valeurs |
| TextSecondary | `#A8A8A8` | légendes (contraste 4,9:1 sur surface) |
| TextDisabled | `#6B6B6B` | jamais utilisé pour du texte porteur d'information |
| Accent | `#FF5A1F` | élément actif, action principale, donnée primaire — jamais décoratif |
| Success | `#2ECC71` | variation positive uniquement |
| Warning | `#FFB020` | permission, GPS faible |
| Danger | `#FF3B30` | suppression, déconnexion |
| Sleep awake/rem/light/deep | `#6B6B6B` / `#FFB020` / `#FF8A50` / `#FF5A1F` | phases |
| Zones repos→max | `#4A4A4A` / `#8A4A31` / `#C2552A` / `#FF5A1F` / `#FF8A50` | pouls |

Aucune teinte violette. Les variations négatives s'affichent dans un rouge doux, et la
flèche plus le signe portent l'information autant que la couleur.

## Typographie

Space Grotesk pour les chiffres et les titres, Inter pour le texte. Les deux sont
embarquées (sous-ensemble statique, 8 fichiers, 340 Ko) et déclarées dans `PfType`.

| Style | Taille | Graisse | Usage |
|---|---|---|---|
| display | 56 | 600 | valeur héros (durée, pas, chrono) |
| headline | 32 | 500 | titre d'écran secondaire |
| title | 20 | 500 | valeur de tuile |
| body | 16 | 400 | texte courant |
| label | 13 | 500 | libellé de champ, bouton |
| caption | 12 | 500 | légende, unité, source |

Tous les styles numériques portent `fontFeatureSettings = "tnum"`, donc les chiffres ne
dansent pas quand ils changent. Rien en dessous de 12 sp.

## Géométrie

Grille de 4 dp. Rayon 16 pour les cartes, 14 pour les boutons, 12 pour les tuiles, 24 pour
les feuilles. Hauteur de bouton 52 dp, padding de carte 16 dp, cible tactile minimale
48 × 48 dp. Icônes sur une grille de 24 dp, trait de 2 dp, extrémités rondes.

## Mouvement

150 ms pour un changement d'état, 200 ms pour une transition de contenu, 250 ms pour une
transition d'écran. `rememberReducedMotion()` désactive les animations quand le système
demande de réduire les animations ; les compteurs animés et les anneaux se remplissent
alors instantanément.

## Composants

`AppTopBar`, `BottomNavBar`, `SegmentedControl`, `DateStepper`, `MetricCard`, `StatTile`,
`ListRow`, `ProgressRing`, `ToggleRow`, `PfBadge`, `AchievementBadge`, `PrimaryButton`,
`SecondaryButton`, `DestructiveButton`, `SectionHeader`, `EmptyState`, `ErrorState`,
`SkeletonLoader`, `PermissionRationale`, `OfflineBanner`, `PfCard`, `PfChip`, `PfConfirmDialog`,
`PfBottomSheet`, `PfNumberField`, `PfDivider`, `PfIconButton`.

Graphiques : `PfBarChart`, `PfLineChart`, `SleepPhaseChart`, `PfElevationProfile`,
`MiniSparkline`, `PfRing` (déprécié au profit de `ProgressRing`).

## Accessibilité

Contraste AA vérifié par test (`TokensTest`) ; état jamais porté uniquement par la couleur
(icône + texte + position) ; `contentDescription` sur toutes les icônes porteuses de sens ;
ordre de focus = ordre de lecture ; cibles ≥ 48 dp ; le texte se répartit sur plusieurs
lignes à 200 % de taille système, vérifié par `design/preview/validate.mjs`.
