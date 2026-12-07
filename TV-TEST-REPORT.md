# Prism TV test report

Tested 7 December 2026 on a TCL G08 Google TV (model "Smart TV Pro", Android 14, MediaTek, about 2.4 GB RAM), over adb.

- Build: 1.8.9 (versionCode 71) from `releases/latest/download/Prism.apk`, 32.1 MB, R8 off (66.9 MB of dex).
- For comparison: the earlier R8 build (22.1 MB, 38.1 MB of dex, same signing key) was installed over it for one
  search test, then the R8-off build was put back.
- Account: **not signed in** (Settings > Account: "Not signed in"). Everything below is signed out.

## Worst problems first

### 1. "Play bohemian rhapsody" plays the film soundtrack from track 1 (voice and Assistant search)

- Steps: `am start -a android.media.action.MEDIA_PLAY_FROM_SEARCH -n com.prism.music.tv/com.prism.music.playback.VoicePlayActivity --es query "bohemian rhapsody"`
  (what "Play … on Prism" sends).
- Expected: Queen's "Bohemian Rhapsody".
- Happened: "20th Century Fox Fanfare" (Queen, *Bohemian Rhapsody (The Original Soundtrack)*), the album's first
  track. The Search screen shows the same album as the top result for "bohemian rhapsody".
- Log: nothing. The request succeeds, it just picks the wrong thing.
- Probable cause (from the code, not yet confirmed with a debug build): `YouTubeMusic.searchTop` swaps a top song for
  its album when `SearchRank.namesItsAlbum` says the song "names its album". That rule was written for title tracks
  ("after hours"). `core()` strips the album's "(The Original Soundtrack)", so the soundtrack version of the song passes
  the test and the whole soundtrack takes the top spot. `MediaTree.topPick` then plays that album in order. This code
  is shared with the phone app, not TV-only.

### 2. A failed search fails silently and leaves the previous results on screen

- Code: `TvSearchPlace` (`TvBrowsePages.kt`) does
  `result = runCatching { … searchTop(…) }.getOrNull() ?: result`.
- When `searchTop` throws (`IOException("Search failed")` once every filtered search comes back empty or errors: no
  network, a timeout, YouTube refusing), the screen keeps the **last query's** results under the new query. There's
  no loading state, no error and no "nothing found" message. After the keyboard's Search key, focus jumps into those
  stale results.
- Not reproduced here (the network was fine, and YouTube returns something even for gibberish), but the code path is
  certain. If search "doesn't work" for you on a flaky connection or after a long idle, this is how it would look.

### 3. Leaving the search box takes two Back presses

- First Back hides the keyboard; the box stays in typing mode (Left/Right move the cursor, Down does nothing). A
  second Back ends typing. Only then do the microphone and results become reachable.

### 4. Home once opened scrolled down, with the top row cut off

- The first cold start after installing opened Home partway down ("Recently played" at the top of the screen, the row
  above it cut). A second cold start opened correctly on the hero's "Now Playing". Not reproduced again. It may come
  from the hero appearing after the first frame and shifting the list.

### 5. Performance and memory

- Cold start: 829 ms (R8 off), 895 ms on a second run; the R8 build took 1203 ms (first start after install).
- Scrolling through all of Home and back: 1073 frames, 3.2% janky, median 22 ms, 90th/99th percentile 34/36 ms. The GPU
  takes 16 to 18 ms a frame, so Home is GPU-bound at about 45 fps on this set.
- Memory after scrolling: 214 MB PSS (Java heap 44 MB, native heap 82 MB). Heavy for a TV with about 900 MB available.

## Search: what works

All of these worked on the R8-off build, and search with `input text` also worked on the R8 build:

| Test | Result |
|---|---|
| Typing with `input text` | Results as you type, after the 450 ms pause |
| Typing on the on-screen keyboard (D-pad, OK) | Same, plus the keyboard's own word suggestions |
| Keyboard's Search key (Enter) | Saves to recent searches, focus moves to the top result |
| Recent search chips | Run the search |
| Microphone button | Opens Google's speech recognizer |
| Artist ("don toliver", "taylor swift", "ac/dc") | Artist card on top, songs, albums, artists, playlists, videos |
| Song ("bohemian rhapsody", lyric line "is this the real life") | Right songs; the lyric line finds Queen. Top result: see problem 1 |
| Album ("abbey road", "nitrous") | Album on top |
| One letter ("a"), gibberish | Results, no crash |
| Opening a song, an artist and an album from results | Plays / opens the page |
| D-pad through the result rows | Every row reachable, no lost focus |

No search request logged an error or a warning in any test.

## Recommendations (Home and suggestions): what I saw

- Every row loads; none is empty, duplicated or stuck loading. About 15 rows, top to bottom: Now playing hero, Replay
  2026, Shortcut tiles, Quick picks, Holiday music, Made for you, Speed dial, Recently played, then YouTube's shelves
  (The holiday season, New & trending songs, Irresistible sing-alongs, Low key vibes, Pump it up, Feeling happy,
  Throwbacks…).
- Prism's own rows are personalised from local history (Christmas songs, Don Toliver and related artists).
- YouTube's shelves are YouTube Music's **signed-out** home: generic moods and charts. That's expected while signed
  out; signed in, `TvHomePlace` asks for up to 8 pages until the account's own Quick picks appear.
- In the player, Up next and autoplay suggest related songs (After Party → 500lbs, FE!N, Body, Cardigan…).
- No error in the log while Home loaded.

I found no defect in the recommendation code signed out. Signed in may behave differently and wasn't tested (signing
in needs your phone).

## Everything else that worked

- Playback: play, pause, next, seek (Right on the bar jumps about 10 s), queue ("Playing from Autoplay").
- Synced lyrics, with word-by-word highlighting following the song.
- Library signed out: Playlists, Albums, Artists and Liked songs ask you to sign in; History lists your plays.
- Artist page (Play, Shuffle, Radio, top songs, albums), playlist page (Play, Shuffle, Down into the songs).
- Settings opens on Account; the side rail reaches Home, Search, Library and Settings.

## Side effects of testing

- Songs played during the tests are in History: After Party, 500lbs, 20th Century Fox Fanfare.
- Searches added to Recent searches: "don toliver", "nitrous".
- Nothing was signed out, cleared or changed in the account.
