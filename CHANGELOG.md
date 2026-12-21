# Changelog

<!--
Telegram: end each version's section with a hidden block for the StillCraft chat. Start it with a
line "<!-- tg", then 2-4 short lines in Russian for users (what is new, what is fixed), no markdown,
then close it like any HTML comment. The release notes carry it, and the chat bot posts those lines.
-->

## [1.2.1] - 2026-12-21

### Added
- **Pictures on the whole screen (#5):** a tap on a saved picture opens it full screen; pinch or double-tap to look closer, drag to move around, tap or «back» to close.

### Fixed
- **Links that differ only in a utm tag (#6):** only the known ad tags (utm_source, utm_medium, utm_campaign…) are dropped when comparing links, so sites that keep the page itself in a tag, like Magnit's recipes in utm_target, no longer count two recipes as one.

<!-- tg
Сохранённую картинку теперь можно открыть на весь экран и приблизить пальцами или двойным нажатием
Исправлено: разные рецепты из приложения Магнита больше не считаются одной и той же ссылкой
-->

## [1.2.0] - 2026-12-02

### Added
- **Counters**: on the glade each keeper shows how many finds it keeps, with the unopened ones in rust before it (3/12); in a burrow every tab counts its finds: waiting, all and opened (#2).

<!-- tg
Теперь видно, сколько всего лежит у каждого зверька: на поляне у имени число находок, рыжим – сколько ещё не открыто.
В логове счётчики у всех вкладок: «Ждут», «Все» и «Открытые».
-->

## [1.1.0] - 2026-12-01

### Added
- **Lingvale**: the keepers move into the village, into the Storehouse. Lingvale sees the keepers, how grown they are and who is asleep under a heap, the days finds were saved and opened, and can move the full backup to another phone.

<!-- tg
Зверьки-хранители переезжают в деревню Lingvale: там у них Кладовая.
-->

## [1.0.0] - 2026-12-01

First release.

- Save links, notes and pictures from any app's Share menu, by hand, or from selected text.
- Ten keepers for ten kinds of finds plus the dragon's treasures; the kind is worked out from the address and the page; keepers learn sites moved to them twice.
- The page's text is kept with the link; a reader with sparkles; weekly checks turn dead links to stone.
- Search in your own words over titles, full text, notes and runes, with kind, time and site hints and Russian/English stems.
- Dust and frost on unopened finds, keepers that grow from what is opened, the ravine, the morning visitor, the Sunday fair, twelve guests who keep your own categories, bundles.
- Import from browser bookmarks, Pocket, Raindrop and Telegram; export as bookmarks, Markdown or a full backup.
- A «?» with explanations on every page. All art drawn with Codex. English and Russian.

<!-- tg
Новое приложение – «Кладовички». В нём удобно хранить ссылки, заметки и картинки: нажмите «Поделиться» в любом приложении, и находку заберёт подходящий хранитель.
У каждой категории свой хранитель: книжный червь собирает статьи, филин – видео, ёж – рецепты, сорока – то, что хочется купить.
Искать можно своими словами, например «видео про хлеб летом». Что давно не открывали, покрывается пылью, а лишнее можно отпустить.
-->
