# SoundScene Firestore Security Specification (Phase 0 TDD)

## 1. Data Invariants
1. A `UserProfile` document at `/users/{userId}` can only be read, created, updated, or deleted by the authenticated user whose `request.auth.uid == userId`.
2. `UserProfile` contains PII (`email`), so blanket reads or cross-user reads are strictly denied.
3. Every `DiscoveryRecord` under `/users/{userId}/discoveries/{discoveryId}` and `FavouriteMedia` under `/users/{userId}/favourites/{favouriteId}` must have `ownerUid == request.auth.uid` and `userId == request.auth.uid`, and must reference an existing parent `/users/{userId}` document or match the authenticated owner path.
4. `createdAt` and `ownerUid` / `uid` are immutable after creation, and `createdAt` / `updatedAt` must equal `request.time`.
5. No shadow fields or oversized strings (`> maxLength`) are permitted on any write.

## 2. The "Dirty Dozen" Adversarial Payloads
1. **Unauthenticated read/write**: `request.auth == null` reading `/users/u1` -> `PERMISSION_DENIED`.
2. **Cross-user profile read (PII leak)**: `u2` reading `/users/u1` -> `PERMISSION_DENIED`.
3. **Identity spoofing on create**: `u2` creating `/users/u2/discoveries/d1` with `ownerUid: "u1"` -> `PERMISSION_DENIED`.
4. **Shadow field injection**: `u1` creating `/users/u1` with extra field `isAdmin: true` -> `PERMISSION_DENIED`.
5. **Path variable poisoning**: `u1` writing `/users/u1/discoveries/bad$id/..` (non-matching regex) -> `PERMISSION_DENIED`.
6. **Oversized string DoS (Denial of Wallet)**: `u1` creating discovery with `title` of 5,000 chars -> `PERMISSION_DENIED`.
7. **Timestamp spoofing**: `u1` creating discovery with client-supplied past timestamp `createdAt != request.time` -> `PERMISSION_DENIED`.
8. **Immutable field mutation**: `u1` updating `/users/u1` changing `uid` or `createdAt` -> `PERMISSION_DENIED`.
9. **Invalid enum value**: `u1` creating discovery with `mediaCategory: "GAME"` -> `PERMISSION_DENIED`.
10. **Cross-user list query**: `u2` listing `/users/u1/discoveries` -> `PERMISSION_DENIED`.
11. **Missing required fields**: `u1` creating `/users/u1/favourites/f1` without `title` -> `PERMISSION_DENIED`.
12. **Unverified email write**: User with `email_verified == false` attempting profile write with email -> `PERMISSION_DENIED`.
