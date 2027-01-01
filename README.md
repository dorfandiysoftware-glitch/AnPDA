# AnPDA

A privacy-first, fully free (GPL-3.0) Android client for the [4PDA](https://4pda.to) forum. Kotlin, Jetpack Compose, Material 3 Expressive, AMOLED black theme, English and Ukrainian.

> Unofficial. Not affiliated with 4PDA. 4PDA has no public API, so AnPDA reads the same pages you see in a browser.

## Principles

- **One host.** The app talks to `4pda.to` and nothing else. No analytics, no crash upload, no remote config, no ads, no update pings.
- **One permission.** `INTERNET`. No storage, no contacts, no push services, no vendor badge permissions.
- **No paid features, ever.**
- **Sign-in is native and goes straight to 4pda.to.** The password is sent once to the site's own login endpoint and never stored; only the session cookie is kept, in the app's private storage (no WebView, excluded from backups) and wiped on sign-out.
- **No backups, no cleartext.** `allowBackup=false`, data-extraction rules exclude everything, HTTPS only.

## Status

**0.6 (current).** No WebView: forum, QMS, news with comments, DevDB (specs, reviews, discussions), user profiles, members list, forum settings, attachments, a download manager and an offline page cache are all native. Links the app cannot show open in your system browser. Error screens and DevDB offer **Send page sample** (scripts and tokens stripped) so new screens can be written against real markup.

**Next.** Native forum list, topic reader, favorites, QMS, search; then notifications (background polling; UnifiedPush is not possible because 4PDA's server only pushes through FCM).

## Build

CI builds a release and a debug APK on every push (Actions → artifacts). Local Gradle builds are not required.

## License

GPL-3.0-or-later. Parsing knowledge is informed by the GPL-3.0 projects ForPDA by RadiationX and its forks.
