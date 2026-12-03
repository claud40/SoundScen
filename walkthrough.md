# Security Summary

**Reviewed Files**: 48 (Native Android Kotlin, Node.js/Express Backend, Firestore Rules, Web Preview, and Repo Config)
**Issues Resolved**: 6

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Debug Token Logging | `app/src/main/java/com/soundscene/app/di/NetworkModule.kt` | 37 | Debug HTTP logging printed `HEADERS`, including the `Authorization: Bearer` Firebase ID token in Logcat. | Medium | Fixed | Added `redactHeader("Authorization")` and `redactHeader("Cookie")` to `HttpLoggingInterceptor`. |
| Unvalidated External URL Intents | `app/src/main/java/com/soundscene/app/utils/SafeUriLauncher.kt` | 11 | External listening, trailer, and install links passed directly to `Uri.parse` + `ACTION_VIEW` without checking the URL scheme. | Medium | Fixed | Added `openSafeHttpsUrl` requiring `https` and a non-empty host before launching `ACTION_VIEW` across Android screens and `VidMateDownloadProvider`. |
| Upstream Error & Proxy Exposure | `backend/src/server.ts` | 13 | Reverse-proxy IP forwarding was unconfigured for rate limiting, blocked CORS origins returned HTTP 500, and raw exception messages could reach clients. | Medium | Fixed | Enabled `app.set("trust proxy", 1)`, returned HTTP `403` for blocked origins and `400` for malformed JSON, and replaced raw error strings with generic client responses. |
| Payload & Upstream URL Validation | `backend/src/routes/apiRoutes.ts` | 27 | Media recognition accepted arbitrary non-Base64 strings, `/music/shazam-token` lacked the stricter recognition rate limit, and external iTunes/TMDB/Gemini outputs were forwarded without runtime validation. | Medium | Fixed | Enforced Base64 regex checks, applied `recognitionRateLimiter` to `/music/shazam-token`, validated `https://` URLs and YouTube video IDs, and validated Gemini JSON output via Zod. |
| Backend Dependency Advisories | `backend/package.json` | 17 | `npm audit` reported 9 advisories (`zod <4.6.6` memory exhaustion and transitive `uuid <11.1.1` via `firebase-admin`). | High | Fixed | Upgraded `zod` and `firebase-admin` in `backend/` and verified `npm --prefix backend audit` reports 0 vulnerabilities. |
| GitHub Repository Secret Hygiene | `.gitignore` | 1 | Missing ignore patterns for Android signing keystores (`.jks`, `.keystore`, `key.properties`), release APKs/AABs, and Firebase Admin service-account JSONs. | Medium | Fixed | Expanded `.gitignore` to exclude signing credentials, service-account keys, build outputs, and `.env*` while keeping `.env.example` and `backend/.env.example` tracked. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| API Keys & Secrets Boundary | `backend/.env.example`, `app/build.gradle.kts` | Private credentials (`GEMINI_API_KEY`, `TMDB_API_READ_ACCESS_TOKEN`, `APPLE_DEVELOPER_TOKEN`) stay exclusively on the backend server via `process.env`; no `.env`, `google-services.json`, or `local.properties` files are present in the repository. |
| Firestore Access Control | `firestore.rules` | Denies all access by default; enforces email-verified owner-only access (`request.auth.uid == userId`), immutable `uid`/`createdAt`, strict field allowlists, string length limits, and server timestamps (`request.time`). |
| Network Transport Security | `app/src/main/res/xml/network_security_config.xml` | Disables cleartext HTTP globally (`cleartextTrafficPermitted="false"`), allowing HTTP only for local emulator/loopback testing (`10.0.2.2`, `localhost`, `127.0.0.1`). |
| Web Preview Client Safety | `src/App.tsx`, `src/components/VidMateDownloadCard.tsx` | Uses standard React JSX escaping with zero raw HTML injection, `eval`, or `localStorage` credential storage; Vite dev/preview bundle contains no private API keys. |
| App Backup & File Sharing | `app/src/main/AndroidManifest.xml` | Sets `android:allowBackup="false"` and restricts `FileProvider` (`exported="false"`) strictly to internal cache subdirectories (`scenes/`, `audio/`). |

## PoC Verification

### 1. Non-HTTPS Scheme Injection in Android External Links
#### Summary
| Field | Value |
|---|---|
| Issue Type | Unvalidated External URL Intent Launch |
| Impact | Medium |
| Affected File | `app/src/main/java/com/soundscene/app/utils/SafeUriLauncher.kt:11` |
| Test Scenario | External link payload set to `file:///data/user/0/com.soundscene.app/databases/soundscene.db` or `javascript:alert(1)` |

#### How It Was Fixed
Created `openSafeHttpsUrl` and routed external listening links, movie trailer links, and VidMate browser install links through it so only valid `https://` URLs with a non-blank host can trigger `Intent.ACTION_VIEW`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | `MusicResultScreen`, `MovieResultScreen`, `MovieDetailsScreen`, or `VidMateDownloadProvider` receives a link and invokes `openSafeHttpsUrl(context, rawUrl)` | Enters `SafeUriLauncher.kt:11` |
| 2 | `Uri.parse(rawUrl.trim())` extracts `scheme` and `host`; `parsed.scheme.equals("https", ignoreCase = true)` evaluates to `false` for `file://` or `javascript:` | Check fails immediately at `SafeUriLauncher.kt:13` |
| 3 | Function returns `false` before creating `Intent(Intent.ACTION_VIEW, parsed)` | **Handled Safely** (Activity is never launched) |

### 2. Unsanitized Error Leakage & Rate-Limit Bypass Behind Cloud Run Proxy
#### Summary
| Field | Value |
|---|---|
| Issue Type | Proxy Rate-Limit Keying & Upstream Error Leakage |
| Impact | Medium |
| Affected File | `backend/src/server.ts:13`, `backend/src/routes/apiRoutes.ts:60` |
| Test Scenario | Spoofed/non-Base64 body sent to `POST /api/v1/recognize/movie/visual` or missing backend API key triggering upstream throw |

#### How It Was Fixed
Configured `app.set("trust proxy", 1)` for per-client IP rate limiting behind Cloud Run, added Base64 regex validation in `apiRoutes.ts`, and logged upstream errors server-side via `logUpstreamFailure` while returning generic HTTP `502`/`403`/`400` JSON messages to callers.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Non-Base64 payload (e.g., `"<script>alert(1)</script>"` padded to 64 chars) arrives at `POST /api/v1/recognize/movie/visual` | Enters `movieVisualSchema.safeParse` at `apiRoutes.ts:251` |
| 2 | `base64PayloadRegex` rejects non-Base64 characters (`<`, `>`, `(`, `)`) | Returns `400` without calling Gemini |
| 3 | If a valid Base64 call encounters an unconfigured upstream key or API fault, catch block calls `logUpstreamFailure(...)` and sends `"Failed to process visual movie recognition."` | **Handled Safely** (No stack trace or config message leaked) |
