# Localization Architecture

Every user-readable string lives in `res/values/strings*.xml`, in English and in French. Crowdin translates those files exclusively; any string left as a Kotlin literal will ship in English permanently.

## 1. Core Localization Rules

- **Zero string literals in Kotlin UI**: In composables, use `stringResource(R.string.key)`. In background workers or contexts, use `context.getString(R.string.key)`.
- **Pass `@StringRes Int`, not `String`**: Models or enums representing display text must hold `@StringRes Int` (e.g. `SettingsCategory`, `PlayerGesture`, `SmartMix`). The string is resolved at the composable rendering it, allowing language switching without object recreation.
- **Format args inside strings**: Use `stringResource(R.string.key, count)` matching `%1$s` in XML. Never concatenate like `"$count " + stringResource(...)`, as word orders differ across languages.
- **Plurals**: Always use `<plurals>` tags, never `if (count == 1)`.

## 2. Hardcoded vs Localized Strings

- Persisted values (playlist keys in Room, internal state IDs) must stay hardcoded so they remain immutable across locale changes.
- Animation and layout labels (`label = "trackRowBackground"`) are developer-only and must not be extracted.

## 3. Dynamic Locale Support

- The supported language list is generated dynamically (`generateLocaleConfig = true`), not hardcoded.
- Per-app language switching uses `LocaleManager` on API 33+ and an `attachBaseContext` configuration wrapper on older versions via `AppLocaleStore`.
- Whoever has a kolbxyz account gets its language, and changes it from here: [Signing in with kolbxyz](../architecture/kolbxyz-sign-in.md#4-the-language). Nothing else may set `AppLocaleStore.tag` for a person who is signed in: go through `AccountLanguage`.
- `MainActivity` is a `ComponentActivity` and must not be converted to AppCompat.
- New translations arrive from Crowdin on the `l10n_translations` branch.
- Translations merged here are sent to Crowdin, already approved. A later suggestion made on Crowdin only comes back once someone approves it there.
- Translations land in bare-language folders (`values-fr`, not `values-fr-rFR`) so every country's locale of that language resolves them. `crowdin.yml`'s `languages_mapping` enforces this; add a mapping when enabling a new language that has no regional variant. Never keep both a base and a regional folder for the same translation — the stale one shadows the other for part of the audience.

## 4. Failures

- A failure someone sees is a `UiText` (`core/text/UiText.kt`): a string resource and its arguments, resolved where it is shown. It is never an exception's own text, which is English and written for a log.
- Code that knows why something failed throws `UserFacingException(R.string.reason_…, "diagnostic for the log")`; code that shows a failure asks `Throwable.userReason()`, or `fileReason()` for reading and writing files.
- A failure says what did not happen and what to do next, in one or two sentences. No "error", no code, no "oops".

## 5. The words

New English and French strings are written together. `TranslationTest` fails when a string exists in only one of them, when the arguments differ, when the French is not typeset as French, or when it uses a word from the right-hand column. `ScreenTextTest` fails on a sentence typed into a composable.

| English | French | Not |
| --- | --- | --- |
| track, song | titre | morceau, chanson |
| queue | file d’attente | file de lecture, queue |
| settings | paramètres | réglages |
| playlist | playlist | liste de lecture |
| cover | pochette | jaquette |
| sign in, sign out | se connecter, se déconnecter | login |
| tap, press and hold | toucher, maintenir | cliquer, appuyer |
| analyse (a song's sound) | analyser | mesurer |
| Jam, Blend, Replay | la Jam, le Blend, le Replay | lower case |

- **French**: "vous" everywhere, except in a message the user sends to a friend. Curly apostrophes, « guillemets », a non-breaking space before `:`, `;`, `!`, `?` and inside guillemets.
- **English**: British spelling (colour, favourite, recognise), curly quotation marks and apostrophes, "Subsonic" for the server whatever software runs it.
- **Both**: sentence case for titles and buttons. A button is a verb. No full stop at the end of a title, a label or a button. The line under a setting's name ends in one only when it is several sentences. "and", never "&". A place in the app is written as its path: Settings › Playback and storage.
