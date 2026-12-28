# AnPDA

A privacy-first, fully free (GPL-3.0) Android client for the [4PDA](https://4pda.to) forum. Kotlin, Jetpack Compose, Material 3 Expressive, AMOLED black theme, English and Ukrainian.

> Unofficial. Not affiliated with 4PDA. 4PDA has no public API, so AnPDA reads the same pages you see in a browser.

## Principles

- **One host.** The app talks to `4pda.to` and nothing else. No analytics, no crash upload, no remote config, no ads, no update pings.
- **One permission.** `INTERNET`. No storage, no contacts, no push services, no vendor badge permissions.
- **No paid features, ever.**
- **Your password stays on the site's own page.** Sign-in happens on 4pda.to; AnPDA only checks that a session cookie exists and never reads its value.
- **No backups, no cleartext.** `allowBackup=false`, data-extraction rules exclude everything, HTTPS only.

## Status

**0.1 – stage 0 (current).** The real site in a locked-down WebView: sign-in on the site's page, requests to other hosts blocked (a toggle allows them if a captcha needs it), links leaving 4pda.to open in your browser. The menu has **Save page sample**, which exports the current page with scripts and tokens stripped, so native screens can be written against real markup.

**Next.** Native forum list, topic reader, favorites, QMS, search; then notifications (background polling; UnifiedPush is not possible because 4PDA's server only pushes through FCM).

## Build

CI builds a release and a debug APK on every push (Actions → artifacts). Local Gradle builds are not required.

## License

GPL-3.0-or-later. Parsing knowledge is informed by the GPL-3.0 projects ForPDA by RadiationX and its forks.
