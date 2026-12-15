# OEBox TV — Android TV Cloud Media Box (Ad-Free Edition)

**OEBox TV** is a native **Android TV** application written in **Kotlin**, **Jetpack Compose for TV** (`androidx.tv.material3`), **Media3 (`ExoPlayer`)**, and **Firebase Firestore** with **Google Sign-In (Credential Manager)**.

## Key Features
- **100% Ad-Free & Fully Unlocked**: All advertisement SDKs, interstitials, rewarded-ad speed gates, and VIP paywalls have been completely removed. Full-speed downloads, 20 TB cloud quota UI, 4K playback, and Privacy Vault are unlocked for every user.
- **TV-First D-Pad Experience & Bilingual RTL/LTR**: Built with a collapsible `ModalNavigationDrawer`, 10-foot cinema typography (`Cairo` & `Space Grotesk`), Arabic-first (`ar`) RTL interface with instant switching to English (`en`).
- **Cloud Files & Media Manager**: Folder tree navigation, Grid/List toggle, sorting (date/name/size), search, favorites, add streaming URLs, rename, move, copy, delete, and full-screen image/text viewer.
- **Recent History & Offline Downloads**: Watch history tracking, resume-position persistence, hide-recent toggle, and real HTTP transfer queue (`TransferDownloadManager`) with pause/resume/retry and instant local playback.
- **Shared Link Boxes & Viewer Comments**: Browse public shared boxes (`OEBOX4K`), create custom share boxes, join by share code, save shared media to personal files, and post/reply/like/pin comments synced via Firestore.
- **Media3 4K Video Player & Music Lounge**: Full-screen D-Pad remote playback (`PlayerSurface`), seek ±10s, playback speed control (`0.75x`–`2.0x`), subtitle language selection, and a persistent audio mini-player across tabs.
- **Privacy Vault**: PIN-protected private vault (`DataStore` salted SHA-256 PIN verification) to isolate sensitive cloud media from the main library.
