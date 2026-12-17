# SkillSwap UM — Peer Knowledge Sharing Platform

A Java Swing application for Universiti Malaya students to exchange skills with
each other. Undergraduates (UG) and postgraduates (PG) post skills they can
teach and skills they want to learn, then perform swaps tracked with quotas and
points. An AI Study Advisor (Google Gemini) suggests peer matches and study
plans.

## Quick Start

```bash
javac *.java
java SkillSwapApp
```

That's it — the app creates its own demo data on first launch. For the AI
advisor to give real (non-fallback) answers, add your Gemini key to
`config.txt` — see [AI Feature Setup](#ai-feature-setup-for-evaluators) below.

## Requirements

- Java 8 or newer (developed and tested with a standard JDK; compiles with `javac`).

## Frontend ↔ Backend Connection

The frontend is pure Java Swing (`SkillSwapApp`); the backend is pure Java
(`SkillManager`). Every button, dialog, and search field in the GUI calls a
method on its single `SkillManager` instance — `registerUser`, `addPost`,
`doSwap`, `askAi` — and all business rules, data storage, file I/O, custom
exceptions, and the AI call live in the backend, not the UI. The GUI only
collects input, renders the returned data in cards/tables/lists, and displays
exceptions as error dialogs, so **all processing goes through the Java
backend**. There is no other communication channel: both sides run in the same
JVM, with the backend persisting state to the `.txt` files below.

## How to Compile and Run

```bash
javac *.java
java SkillSwapApp
```

Or open the project folder in NetBeans / any IDE and run `SkillSwapApp.java`.

## AI Feature Setup (for evaluators)

The AI Study Advisor routes every request through `AIHelper.ask(String prompt)`
using `java.net.HttpURLConnection` (no external libraries; JSON is parsed with
plain `String` methods).

1. Get a free Google Gemini API key at https://aistudio.google.com/apikey
2. Create a file named `config.txt` in the project root (next to the `.java`
   files) with this content:

   ```
   API_KEY=YOUR_REAL_KEY_HERE
   ```

   A template `config.txt` is already provided — just replace
   `YOUR_API_KEY_HERE` with your real key.

3. Run the app and use the **Ask AI Matchmaker** panel.

**Keep your real key private.** `config.txt` is listed in `.gitignore` and must
never be committed to GitHub. A demo key placeholder is safe to commit; real
keys are not.

### Fallback Behaviour

If `config.txt` is missing, the key is a placeholder, or there is no internet
connection, `AIHelper` throws `AIServiceException`. The application catches it,
prepends a clear `[Fallback Mode — ...]` message, and falls back to the local
rule-based `AiStudyAdvisor` matching so the rest of the program keeps working.
Every AI reply shown to the user (including fallback replies) is appended to
`ai_log.txt`.

## Data Storage (text files)

All data is saved to plain `.txt` files in the working directory and reloaded
automatically when the program restarts. Fields are separated by the `|`
(pipe) character — one record per line.

### users.txt — `role|id|name|swapsDone`

```
UG|S001|Aisyah|0
PG|P001|Daniel|0
```

- `role`: `UG` (Undergraduate) or `PG` (Postgraduate)
- `id`: student matric ID
- `swapsDone`: lifetime swap credits used to calculate points. Active usage comes from swap history.

### posts.txt — `postId|ownerId|ownerName|teachSkill|learnSkill`

```
L1|S001|Aisyah|Java OOP|Calculus
```

- `postId`: listing ID (`L` + number)
- `teachSkill`: skill the owner offers
- `learnSkill`: skill the owner wants in return

### swaps.txt — `swapId|requesterId|providerId|skillTopic|status`

```
SW1|S002|S001|Calculus <-> Java OOP|ACTIVE
SW2|S001|P001|Python <-> Writing|TERMINATED|S001|2026-12-17T10:30:00
```

- The topic records the skill offered by the provider and the skill they want.
- Older four-field records load as active. Terminated entries include the ID of
  the student who ended the swap and the local time. Messages displays a notice
  for both students from this same record, including after a restart.

### messages.txt — `msgId|fromId|toId|timestamp|kind|text`

```
M1|S001|P001|2026-12-03T10:15:30|REQUEST|Swap request for listing L2: Python <-> Writing
M2|P001|S001|2026-12-03T10:16:02|TEXT|[ACCEPTED] Swap request for listing L2: Python <-> Writing
M3|S001|P001|2026-12-03T10:20:11|TEXT|See you at the library tomorrow!
```

- `kind`: `TEXT` for a normal chat line, `REQUEST` for a swap request
- Requests are marked `[ACCEPTED]`/`[DECLINED]` at the front of `text` once
  answered; message text never contains `|` (sanitised by `ChatManager`)

## Peer Chat & Swap Requests

Students message each other 1-to-1 from the **Messages** page to coordinate
before recording a swap. From the marketplace, **Request swap** sends a swap
request to the listing's owner through the chat; the owner then chooses
**Accept** (which records the real swap through `SkillManager.doSwap`, so
quotas and all validation still apply) or **Decline**. All chat logic lives
in the `ChatManager` backend — messages are stored in a plain `Message[]`
array with an `int` counter, persisted to `messages.txt`, and reloaded on
restart. Accepting a request checks both students’ quotas.

## Terminating a swap

In **Swap History**, select an active exchange, choose **Terminate swap** and
confirm. Either participant can end the exchange. Both regain one slot and
keep their points. Terminated records remain visible under **All** and
**Terminated**. At the limit, **Manage swaps** opens the active list from
Marketplace. Pending requests use no slots until accepted.

### ai_log.txt

Timestamped log of every AI prompt and reply shown to the user
(`timestamp | PROMPT: ... | REPLY: ...`). Created automatically.

## Business Rules

- Every user role has its own menus/features; each role works through the same
  GUI with role-specific quotas and points.
- **Consensual swaps only:** the marketplace has no direct "record" button —
  every swap starts as a chat request and is recorded only when the listing's
  owner presses **Accept** (quotas and validation still apply).
- **Active swap quota** — undergraduates have 3 slots and postgraduates have 6.
  Accepting a swap raises `QuotaExceededException` if either
  participant has no free slots.
- **Points** — UG earns 10 points and PG earns 20 for a new exchange. Repeating
  the same exchange with the same partner and teaching the same skills earns
  no additional points. Existing credits are preserved.
  Students & Points shows a live leaderboard of the top three students.
- **Listings:** students cannot swap with their own listing and cannot post
  the same teach skill twice. Owners can **remove their own listing** (the
  array shifts to close the gap; new listing IDs never collide with removed
  ones). Violations throw `InvalidSwapException`.
- Invalid input (empty fields, unknown IDs, no listing selected) is caught and
  shown as a dialog — the program never crashes.

## Class Overview

| Class | Purpose |
|---|---|
| `SkillSwapApp` | Swing GUI (marketplace, students, swap history, AI advisor, registration) |
| `SkillManager` | Business logic, plain-array storage, text-file save/load |
| `User` (abstract) | Parent class with `getRole`/`getMaxSwaps`/`getPoints` |
| `Undergraduate` / `Postgraduate` | Subclasses overriding role, quota, and points |
| `SkillPost` | A skill listing |
| `SwapRecord` | A completed swap |
| `AIHelper` | AI HTTP calls, JSON parsing, config.txt key, ai_log.txt logging |
| `AiStudyAdvisor` | Local rule-based fallback advisor |
| `InvalidSwapException` / `QuotaExceededException` / `AIServiceException` | Custom exceptions |

Storage uses only plain Java arrays (`User[]`, `SkillPost[]`, `SwapRecord[]`)
with separate `int` counters — no Java Collections Framework.
