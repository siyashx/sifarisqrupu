# Ələhbər social and navigation implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Deliver the approved global chat, events, private/order messaging and in-app navigation across the existing apps.

**Architecture:** New authenticated social records are isolated from legacy order chat. REST cursor feeds provide durable history, authenticated user socket queues provide invalidation, and app-specific push delivers only to ELEHBER. Flutter social UI shares the same read model across apps, with Zakaz exposing read-only access.

**Tech Stack:** Java 17, Spring Boot/JPA, MariaDB/H2, Flutter/Dart, Google Navigation SDK, React Native.

**Spec:** `docs/superpowers/specs/2026-12-11-elehber-community-navigation-design.md` — user approved including iOS 17 on 11 December 2026.

## Global Constraints

- Preserve legacy `groupId=0|1` orders and WhatsApp bridge. New global messages never enter those records or topics.
- ZAKAZ receives no global/private social notifications and cannot compose in its social UI.
- ELEHBER Android minSdk 24, iOS 17. No external navigation launch for Moto Taksi orders.
- Profile image is identifyPhoto[0]. Preserve other identity photos.
- Global ads use durable sequence divisible by 5, newest active ad first, looping.
- Server validates sender, conversation participant and current order assignment on every operation.
- Existing account disabling, order role/mute/online notification policy remains intact.

## Review Focus

- A stale courier after reassignment must lose history and sends immediately, including queued pushes. Task 2 tests.
- Concurrent retry sends and event joins must not duplicate messages or membership. Tasks 1–2 persistence tests.
- A stranger guessing conversation IDs or socket destinations must see no private data. Tasks 2–3 authorization tests.
- Old page arrival after account switch/disposal must not leak another account's messages. Task 4 controller tests.
- Platform views and keyboard/landscape must preserve visible controls and avoid map tap-through. Tasks 4 and 7 widget/build checks.

## File map

Backend new package `social` owns entities, repositories, services, projections, controllers, authenticated socket interceptor and after-commit events. Modify `config/WebSocketConfig.java`, `push/PushDeliveryPolicy.java` for queues and social delivery boundaries only.

ELEHBER new `lib/features/social/` owns API/store/chat/events/profile photo UI. Existing app router, Moto Taksi contact sheets, account screens and FCM navigation integrate these. `lib/features/mototaxi/shared/presentation/map/` owns navigation and map adapter.

ZAKAZ copies read-only social presentation and API where useful, wraps Moto Taksi entry, keeps old order screens intact. Admin adds `src/social/` API/screen plus routes and native allowlist.

### Task 1 — Global feed and profile backend

**Files** — Create `social/SocialSpace.java`, `SocialMessage.java`, `SocialMember.java`, `SocialEvent.java`, `SocialTemplate.java`, repository counterparts, `SocialService.java`, `SocialController.java`, `SocialViews.java`, `SocialPreference.java`, tests `social/SocialServiceTest.java`.

**Interfaces** — `/api/v5/social/me`, `/profile-photo`, `/photo-prompt`, `/global/messages?beforeId=&afterId=&limit=40`. Responses are JSON maps with `items`, `hasMore`, `nextBeforeId`, `nextAfterId`. Message fields include id, sequence, sender{id,name,photo}, text, imageUrl, replyToId, event, createdAt, deleted. Mutation request has clientId UUID. Server assigns sender and time.

- [x] Write tests rejecting unauthenticated/disabled/write-blocked users, invalid image scheme/length, preserving photos 1+, retry idempotence and monotonic ad sequence.
- [x] Run `./mvnw -q -Dtest=SocialServiceTest test` and observe feature missing.
- [x] Implement entities with unique `(space_id,sender_id,client_id)` and pessimistic space lock, bounded cursor queries, projections, authenticated profile mutations and role-independent global sends.
- [x] Run targeted tests and persistence validation with H2. Commit only owned files.

### Task 2 — Events and private/order conversations

**Files** — Extend social services with `SocialConversationService.java`, `SocialEventService.java`, repositories and `SocialAdminController.java`. Test `SocialConversationTest.java`, `SocialEventTest.java`.

**Interfaces** — GET/POST `/events`, GET `/events/{id}`, POST `/events/{id}/join|leave|share|finish`, GET `/templates`. POST `/conversations/direct/{userId}`, POST `/conversations/order/{orderId}`, GET `/conversations`, GET/POST `/conversations/{id}/messages`, POST `/conversations/{id}/read`, PUT `/blocks/{userId}`. Admin base `/api/v5/push/admin/social` exposes global feed/moderation, events, templates.

- [x] Write tests for stranger/reassigned-courier denial, terminal-order read-only, new courier clean thread, duplicate direct conversations/joins, personal block exception for active order, expired-event rejection and idempotent event share.
- [x] Observe tests fail, implement locked authenticated participant operations. Order conversation unique key includes courier id. Event duration 24h. Participant phones only returned to joined users.
- [x] Run social tests plus existing order dispatch and admin chat tests. Commit.

### Task 3 — Realtime and push

**Files** — `social/SocialSocketAuth.java`, `SocialSignals.java`, modify `WebSocketConfig.java`, `PushDeliveryPolicy.java`. Test `SocialSocketAuthTest.java`, extend `PushDeliveryPolicyTest.java`.

**Interfaces** — CONNECT `Authorization` authenticates user, `/user/queue/social` carries invalidation only. General global invalidation `/topic/social-global` contains IDs only. REST is source of truth. New social push scope `social`, type `global|direct|order`, conversationId/orderId as applicable, ELEHBER only.

- [x] Tests reject anonymous/private destination spoofing and ZAKAZ social delivery, recheck order assignment before queued delivery.
- [x] Observe failure, implement interceptor and after-commit invalidations/push without private text. Retain legacy unauthenticated order socket paths.
- [x] Run tests with legacy push suite. Commit.

### Task 4 — Flutter global chat and account photo

**Files** — ELEHBER `features/social/social_api.dart`, `social_store.dart`, `social_chat_page.dart`, `social_widgets.dart`, `profile_photo.dart`, router/account integrations. ZAKAZ read-only global wrapper and companion launch.

**Interfaces** — `SocialChatPage({int? conversationId, bool readOnly=false})`, `SocialStore.loadOlder()`, `refresh()`, `send(text,imageUrl,replyToId)`, profile projection from Task 1. `ProfilePhotoEditor` and first-message prompt use authenticated photo endpoints.

- [x] Controller tests verify pending send retry reuses id, late load cannot replace disposed session, older load preserves sorted deduplicated feed and ad slots across pages.
- [x] Observe failure, implement bounded history, cached avatar/image placeholders, full image preview, reply/edit/delete and keyboard-safe composer. Preserve drafts on failure.
- [x] Integrate global route under existing Moto Taksi names in both apps, read-only CTA in ZAKAZ. Keep ads component with global sequence.
- [x] Add profile editor to both customer/courier accounts, one-time server prompt before first customer send.
- [x] Run `flutter analyze` and relevant/full tests per app. Commit through existing repo if available, otherwise retain changes in provided directory.

### Task 5 — Flutter events and private/order chats

**Files** — `features/social/social_events_page.dart`, `social_messages_page.dart`, `social_contact_sheet.dart`, order contact sheets, FCM navigation.

**Interfaces** — `openDirectChat(context,userId)`, `openOrderChat(context,orderId)`, `SocialEventsPage()`. Consume Task 2 JSON contracts.

- [x] Widget tests show joined event membership/actions, terminal order read-only and correct direct/order navigation from sender/contact actions.
- [x] Implement simple events list/create/detail with templates, joined contacts and share. Add compact Messages/Events actions to global chat.
- [x] Replace order WhatsApp option with in-app message and role/status-aware quick replies, readonly completed order.
- [x] Handle social FCM deeplink/invalidation only in ELEHBER, keep global audible settings separate from work online status.
- [x] Run Flutter analysis/tests. Commit or retain in supplied app directories.

### Task 6 — React Native admin

**Files** — `src/social/api.js`, `SocialAdminScreen.js`, `SocialEventsScreen.js`, navigation registration, `MotoTaxiChatScreen.js`, native `AdminLotteryRoutes.kt`.

**Interfaces** — use existing `communityAdminApi` authentication and Task 2 admin routes. Admin global UI uses same cursor/sequence, preserved scroll and compact sticky date/bottom button.

- [x] Write API/feed tests for cursor isolation and moderation routes. Observe missing behavior.
- [x] Implement global moderation/composer and event/template administration, update navigation and native allowed routes.
- [x] Run Jest and lint/Babel parse checks. No private message content exposed to admin screens.

### Task 7 — Google Navigation SDK

**Files** — ELEHBER pubspec/native configs, `mototaxi/shared/presentation/map/navigation_page.dart`, `navigation_session.dart`, map adapter and existing 15 Google map consumers.

**Interfaces** — `openOrderNavigation(context,controller)`. One SDK session follows `to_customer` pickup then `on_the_way` destination, stops on terminal order/logout. Plain maps use Navigation SDK classic map component.

- [x] Unit test navigation target/status policy, stale route result rejection and terminal cleanup. Observe failure.
- [x] Pin compatible official SDK, migrate Google Maps dependency, enable SwiftPM, iOS 17 and Android desugaring. Preserve non-map plugins/build/signing.
- [x] Implement native map wrapper and navigation UI with large maneuver, ETA/distance, follow and sound controls. Prevent iOS overlay tap-through.
- [x] Connect existing location delivery lifecycle and verify no external map launch. Handle denied terms/location, no route and Cloud configuration failures with retry.
- [x] Run Flutter tests/analyze, Android debug build and iOS simulator build. Verify real route/Cloud where credentials permit, report remaining device checks precisely.

### Task 8 — Integrated verification and handoff

- [x] Full backend/Flutter/admin suites, schema startup and API contract tests.
- [x] Fresh reviewer inspects owned changes against spec, fix important findings with regression tests.
- [x] Integrate tested backend worktree into supplied backend checkout without touching unrelated files. Record exact commit and rollout prerequisites.
- [x] Provide feature/test report including Cloud activation or real-device checks still required. Do not claim unperformed tests or production deployment.

## Execution choice

User explicitly approved design and instructed to start everything. Execute inline without another permission gate. Independent final review is still required. Worktree isolates backend, app paths retain requested working copies.


Verification detail (12 December): server tests cover event permissions/membership/share; Flutter widget tests cover read-only/terminal/landscape controls and existing notification routes. Real-device navigation and production API roundtrip are release prerequisites, not completed checks. Final fresh-context review found four Important issues, all with failing regressions before fixes. Full suites are rerunning on final code. No deployment requested/performed.

Final verification: backend220/220 in both worktree and merged supplied checkout, ELEHBER166/166, ZAKAZ146/146, admin104/104 plus native78/78. User explicitly requested stopping builds and will do manual testing; both ongoing Android builds cancelled, detailed manual checklist supplied. No production deployment or Cloud changes performed.
