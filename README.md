<p align="center"><img src="docs/icon-512.png" width="128" alt=""></p>

<h1 align="center">Stashlings</h1>

<p align="center">Links, notes and pictures, sorted by little fairy-tale creatures.<br>
<a href="https://bigdevwhale.github.io/stillcraft/apps/stashling/">Website</a> · <a href="https://github.com/bigdevwhale/stashling/releases/latest/download/Stashlings.apk">Download APK</a> · <a href="README.ru.md">Русский</a></p>

Found an interesting article, recipe or video? Tap Share and pick “Give to the stashlings”. The keeper it belongs to takes it at once: the bookworm takes articles, the owl videos, the hedgehog recipes, the magpie things you'd like to buy. The page's text is saved with the link, so you can read it later even if the site goes away.

<p align="center">
<img src="docs/screenshots/en/1-glade.png" width="200" alt="The glade">
<img src="docs/screenshots/en/2-lair.png" width="200" alt="A burrow">
<img src="docs/screenshots/en/3-find.png" width="200" alt="A find">
<img src="docs/screenshots/en/4-search.png" width="200" alt="Search">
</p>

## What's inside

- **One tap to save.** Share from a browser, YouTube, Telegram or any other app. Or by hand: the + on the glade, a link or just a thought. Selected text can be given from its menu too.
- **A keeper for every category.** Articles, videos, recipes, places, wishes, music, books, tools, pictures and notes. The kind is worked out by itself; a video recipe goes to the owl and the hedgehog.
- **The creatures learn.** Move finds from one site to another keeper twice, and it will take them on its own from then on.
- **Search in your own words.** “bread video last summer”, “something from github last month”. Titles, the full text of articles, notes and runes (tags) are searched, with Russian and English word forms.
- **Dust and shine.** What you never open fades and frosts over; what you open shines. Creatures grow from what you read and fall asleep under a heap of unopened finds. Let go of what you don't need into the ravine, and bring it back if you change your mind.
- **A morning visitor** brings back one long-forgotten find. On Sundays there's a fair: what came in, what was opened and let go that week.
- **A reader** with the page's saved text; mark paragraphs with sparkles. Once a week old links are checked: if a page is gone the find turns to stone, but its text stays.
- **Treasures, bundles and your own categories.** The little dragon keeps the most precious on his gold. A bundle is a pick of links to send at once. Rare guests come to the glade for deeds and keep categories of your own, like “Gifts for mum”.
- **Moving in and out.** Bookmarks from a browser, Pocket, Raindrop and Telegram's Saved Messages. Save as browser bookmarks, a Markdown list or a full backup.
- **Lingvale.** The keepers also live in the Lingvale village, in the Storehouse.
- Every page has a ? that explains it. No account, no ads; everything stays on the phone. English and Russian.

<p align="center">
<img src="docs/screenshots/en/5-read.png" width="200" alt="Reading">
<img src="docs/screenshots/en/6-fair.png" width="200" alt="The fair">
<img src="docs/screenshots/en/7-guests.png" width="200" alt="Guests">
<img src="docs/screenshots/en/8-share.png" width="200" alt="Share">
</p>

## Install

1. Download [Stashlings.apk](https://github.com/bigdevwhale/stashling/releases/latest/download/Stashlings.apk) on the phone.
2. Open it and allow installs from this source when Android asks.
3. In any app tap Share and pick “Give to the stashlings”.

Requires Android 9 or newer.

## Build

```
./gradlew assembleDebug              # app.stashling.dev
./gradlew assembleDebug -Pdemo       # app.stashling.demo with a full glade
python tools/gen_art.py              # Codex art sheets → art/sheets
python tools/cut.py && python tools/icon.py
```

All art is drawn with Codex (tools/gen_art.py, tools/species.py) and cut from its sheets by tools/cut.py. Fonts: Kurale, Alegreya and Alegreya Sans (OFL).

Part of [StillCraft](https://bigdevwhale.github.io/stillcraft/), small free apps with no ads. MIT License.
