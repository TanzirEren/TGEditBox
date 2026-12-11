# TG EditBox (Phase 1)
Package: com.tg.edit.box.jxs | Java + XML | Neumorphism dark red UI

## Build (GitHub Actions)
1. Create a new GitHub repo, upload everything in this folder (keep .github/ and tools/).
2. Push to `main` (or Actions tab > Build TG EditBox > Run workflow).
3. FIRST run builds TDLib from source (40-90 min). It is cached afterwards (~5 min builds).
4. Download the APK from the run's Artifacts.

## First launch
Get api_id and api_hash from https://my.telegram.org (API development tools), enter them with your phone number (+countrycode), then the Telegram code.

## Phase 1 includes
Login, all channels/groups + Saved Messages, categories (All/Video/Audio/Photo/Files/Motion), infinite scroll,
forwarded media included, thumbnails, preview (image/video/audio), single download, 4 folder modes, downloads tab, settings.

## APK signing (GitHub Secrets)
Repo > Settings > Secrets and variables > Actions > New repository secret:
KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD
With all four set, the workflow builds a signed release APK. Without them it builds a debug APK.
