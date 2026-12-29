# Signing in with kolbxyz

An Agro server can hand signing in over to a kolbxyz account. For the people on such a server there
is no "Agro account": there is their kolbxyz account, whose name and picture Agro and Wanda show and
never edit. Servers that keep accounts of their own work as before, and Wanda tells the two apart by
asking.

The server's side is `docs/dev/architecture/kolbxyz-sign-in.md` in the Agro repository.

## 1. The Way In

| Step | Where | What |
| --- | --- | --- |
| 1 | `KolbxyzApi.config` | `GET /api/v1/kolbxyz/config` says whether the server does this. |
| 2 | `KolbxyzSignIn.begin` | Draws a verifier and a state, keeps them, and gives the address to open. |
| 3 | The phone's browser | The passkey, and the question whether to connect this phone. |
| 4 | `KolbxyzReturn` | `wanda://agro?code=…&state=…`, or `?error=cancelled&state=…`. |
| 5 | `KolbxyzSignIn.finish` | `POST /api/v1/kolbxyz/wanda/token` trades the code for a device token. |

- **The browser, not a web view.** Passkeys belong to `account.kolbxyz.xyz`, and an app that shows
  that page itself could read what is done in it.
- **The way back is not proof of anything.** Any app can claim `wanda://` and any page can open it. The
  code is useless without the verifier, which never leaves the phone (PKCE), and an answer whose state
  is not the one being waited for changes nothing at all.
- **The app may be gone meanwhile.** Android is free to end it while the browser is in front, so what
  step 5 needs is in `SecureStorage` (`SecurePendingSignIn`), and never in a backup.

## 2. The Vault

A passkey opens no vault: nothing in a kolbxyz sign-in can decrypt a backup, and no server can either.
`VaultKeyring` says what the phone in hand needs, and `VaultDoorViewModel` asks for it.

| The account's key | What is asked |
| --- | --- |
| Is on this phone | Nothing. |
| Exists, sealed | The passphrase or the vault code it was sealed under. |
| Does not exist, kolbxyz account | Writing down a new vault code. The key is made once that is done. |
| Does not exist, passphrase account | To pair once with the passphrase, which makes it. |

The first device to make the key wins. Another one that tries is told so, throws its own away and asks
for the code: a key only one phone holds would seal backups nobody else could open.

Signing in to a different account or server lets go of the key held for the one before.

## 3. Being Told to Sign In Again

A server that moves to kolbxyz answers old device tokens with `LINK_FIRST` until their owner has signed
in once, and passphrases with `SIGN_IN_WITH_KOLBXYZ`. `AgroAuthError` has a type for each, and the
settings lead from both to the same button.

## 4. The Language

It belongs to the kolbxyz account, so it is the same in every service. `AccountLanguage` keeps the phone
in it, and asks once each time the app comes to the front.

| What happened | What Wanda does |
| --- | --- |
| Somebody signs in, and the account has a language | Speaks it. |
| The account has none | Goes on as before, and gives it the language chosen in Wanda, if one was. |
| A language is chosen in Wanda, or for Wanda in the phone's settings | Tells the account. |
| It changes in another service | Follows, the next time it comes to the front. |
| "System default" is chosen | Tells nobody: it names no language. Lasts until the account's changes. |
| There is no network | Keeps the choice and tells it later. |

- **The account may know a language Wanda has no strings in.** Wanda then stays as it is.
- **A restored backup never changes it**: the account's language is newer than any backup.
- The sign-in page opens in Wanda's language (`lang`), for whoever has no account yet.
- A server or an account from before this keeps no language, and the choice stays on the phone.
