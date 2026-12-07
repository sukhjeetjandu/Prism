# Prism TV home: diagnosis

7 December 2026, Prism TV 1.8.9 (R8 off) on a TCL G08 Google TV, compared with `docs/tv-reference/ytm-home-page*.png`.

## Account: signed out, and it stays that way

Settings > Account on the TV says **Not signed in**. The account in the reference screenshots can't be signed in on
this TV, so YouTube will only ever send this TV its generic, signed-out home. Liked Music, Replay Mix, Recap 2026 and
the account's speed dial exist only on YouTube's side for that account. No request Prism can send without it returns
them.

So the personal part has to come from what Prism knows locally: plays, likes and searches on this TV. To give it
something to work from, 10 songs from the reference were liked and played on the TV:

| Artist | Songs |
|---|---|
| Don Toliver | Heaven or Hell, 2 MUCH $ |
| Babbu Maan | Mehfil Mitraan Di, License, Uchian Imartan |
| Aman Hayer | Tharti Hildi |
| Gippy Grewal | Flower |
| Nirvair Pannu | Tere Layi |
| Diljit Dosanjh | Lalkara |
| Travis Scott | Goosebumps (Remix) |

## a) How the home is requested

- `YouTubeMusic.fullHomePages` → `browse("FEmusic_home")`, then `continueBrowse(token)` for up to 3 pages (8 when signed
  in and waiting for the account's Quick picks).
- Client: `WEB_REMIX` with the page's `clientVersion`, `hl`/`gl` and the visitor ID (`X-Goog-Visitor-Id`), as
  music.youtube.com sends it. Signed in, it carries the account's cookies (`api.post`); here there are none.
- So the request itself is right: with an account it would get the personal feed. The generic feed comes from the
  account being missing, not from the client type.

## b) What FEmusic_home holds signed out (same request, reproduced)

Page 1, `sectionListRenderer`:

- `header.chipCloudRenderer`: 11 chips (Podcasts, Energize, Feel good, Relax, Workout, Commute, Party, Focus, Romance,
  Sad, Sleep). Each has a `browseEndpoint` to `FEmusic_home` with its own `params`.
- `musicCarouselShelfRenderer`: strapline "GET INTO THE SPIRIT", title "The holiday season", 10 `musicTwoRowItemRenderer`.
- `musicCarouselShelfRenderer`: "Pump it up", 10 two-row items.
- `musicTastebuilderShelfRenderer`: YouTube's "pick artists you like" panel for signed-out visitors.
- `nextContinuationData`: there's more.

Continuations (they need the visitor ID, as Prism sends it):

| Page | Strapline | Title | Items |
|---|---|---|---|
| 2 | | Song mixes | 20 song rows, 4 per column |
| 2 | | Irresistible sing-alongs | 10 |
| 2 | | New & trending songs | 9 |
| 3 | CLASSICS FROM EVERY DECADE | Throwbacks | 9 |
| 3 | THE HITS OF 2026 | This year in music | 10 |
| 3 | THE HITS FROM EVERY GENRE | All-time essentials | 8 |
| 4 | | New releases | 10 |
| 4 | | Featured playlists for you | 6 |
| 4 | | Trending songs for you | 8 song rows, 4 per column |

The feed ends after page 4. Signed out there's no speed-dial / "Listen again" section: YouTube has no history for this
visitor.

## c) What the TV shows, and what it drops

| In the response | On the TV |
|---|---|
| Chip cloud (11 moods with params) | **Dropped.** `Parser.shelves` only reads the section list's contents, never its header. Nothing in the app reads `chipCloudRenderer`. |
| Shelf straplines | **Dropped on the TV.** `Parser.shelves` keeps `Shelf.strapline`, but `TvHomeRow` / `TvShelf` have no strapline field, so the TV shows the title alone. |
| Speed dial | None from YouTube signed out. The TV builds its own from history (`speedDialFromHistory`) and shows it as **one flat row** of 18 cards. The phone shows the same thing as 3×3 pages (`SpeedDialPages` in `HomeScreen.kt`). |
| Continuations | Loaded: 3 pages ask for 2 more, so pages 1 to 3 arrive. Page 4 (New releases, Featured playlists, Trending songs) isn't loaded. |
| Taste builder | Ignored (not a shelf). |
| Order | Prism's own rows (Replay, Shortcut tiles, Quick picks, Holiday music, Made for you, Speed dial, Recently played) come first, then YouTube's shelves in YouTube's order. |

## Compared with the phone

- The phone's Home has the same data path and doesn't show chips either.
- The phone does lay out the speed dial as 3×3 pages, from `speedDialTiles(youtube, mine, recent + liked, …)`. The TV
  can reuse that data. Only the TV layout is missing.

## What to change

1. Shared parsing: read the chip cloud (title + params), and a way to ask for the home with a chip's params. Load page 4.
2. TV rows carry the strapline; the TV draws strapline over title.
3. TV home, top to bottom: a chip row, then a 3×3 paged speed dial built locally (Liked music, your mixes, your
   most-played albums and songs, your liked songs), then the shelves.
4. Local personal shelves, since YouTube's can't be personal here: "BECAUSE YOU SEARCHED" (your recent searches) and
   "MORE LIKE" (radio from the artists you liked).
5. A chip shows that mood's feed (YouTube's, generic signed out) until it's selected again.
