# INTEGRATION (AndroidHarness)
Package `com.burhan.quran`. Final full ZIP; replaces all earlier ZIPs. Keep the old Quran section: this is partial.
1. data/*.kt, domain/, ui/ -> app/src/main/java/com/burhan/quran/.
2. data/assets/quran/ -> app/src/main/assets/quran/ (ready; do not edit: the text hash is checked).
3. data/assets/fonts/ (AmiriQuran.ttf + OFL.txt, included) -> app/src/main/assets/fonts/. Copy pages.json with assets/quran. Needs compose foundation 1.5+.
4. Gradle: Compose material3, activity-compose, core-ktx, room-runtime, room-ktx (2.5+), KSP room-compiler.
5. NavGraph: one route calling `QuranSection(currentAccountId) { nav.popBackStack() }`; hide the app bottom bar there.
6. Database: separate burhan_quran.db; existing database untouched. No new permissions.
7. tools/ is not part of the app.
8. DB version 2 with migration 1->2 (adds memo table).
9. Device test: page mode on small and large screens (no clipped lines), swipe direction, pages 1, 2, 187, 604, memorization status (long press), font marks, build, RTL shaping and marks, basmala, ayah-end mark, 5 index tabs, search, back, tap/pinch, position restore, system bars, two accounts.
