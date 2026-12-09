# Hamroh — Legal Documents, Versioning, and User Acceptance System

## 1. Document Status & Content Truthfulness
- **Terms of Service (`HamrohLegalContent.initialTermsDraft`):** Stores the verbatim 28-section owner-provided document (`1.0 — loyiha`) with `status = LegalDocStatus.DRAFT`, `isLegalReviewed = false`, and `effectiveDateLabel = "Tasdiqlanganidan keyin belgilanadi"`.
- **Privacy Policy (`HamrohLegalContent.initialPrivacyNoticeDraft`):** Marked strictly as `DRAFT` (`0.1 — loyiha`, `isOwnerProvided = false`). It does not fabricate unapproved legal clauses and only reflects Section 21 of the owner's Rules until an approved standalone Privacy Policy is supplied.
- **Placeholder Guard (`HamrohLegalContent.containsUnresolvedPlaceholders`):** Prevents reviewing or activating any document that still contains unresolved placeholders (`[Korxonaning...`, `[STIR]`, `[Manzil]`, `[Rasmiy elektron pochta]`, `[Telefon yoki rasmiy aloqa kanali]`, `[Domen]`, or `tasdiqlanganidan keyin belgilanadi`).

## 2. Implemented Client Capabilities (Android Jetpack Compose)
- **Public Unauthenticated Access:**
  - `AuthScreen` (both Register & Login tabs) opens `LegalDocumentReaderModal` directly without login.
  - `ProfileScreen`, `ProfileSettingsScreen`, `TripDetailModal`, and `CreateWizardScreen` Step 4 link to the versioned reader.
- **Multilingual Settings (`ProfileSettingsScreen`):**
  - Supports **O‘zbekcha (`UZ`)**, **Русский (`RU`)**, and **Qaraqalpaqsha (`KK`)**.
  - Includes Theme toggle, full 28-section Platform Rules & Privacy Notice cards, separate optional consent switch, acceptance history, and always-accessible SOS/support actions.
- **Explicit Registration Consent (`AuthScreen` + `HamrohViewModel.submitAuth`):**
  - Contractual Terms checkbox (`auth_terms_checkbox`) and optional consent checkbox (`auth_optional_consent_checkbox`) both start **unchecked (`false`)**.
  - Registration fails with `AuthErrorCode.TERMS_NOT_ACCEPTED` unless Terms acceptance is checked.
  - Records immutable, repository-timestamped `LegalAcceptanceRecord` items with `documentId`, `documentVersion`, `contentHash` (SHA-256), `AcceptanceKind`, `AcceptanceMethod`, and UTC ISO timestamp.
- **Role-Gated Admin Lifecycle (`AdminLegalDocumentsPage` in `AdminPage.SETTINGS`):**
  - Enforces `DemoRole.ADMIN_SUPER` for draft creation, legal review approval, and version activation (`ADMIN_FINANCE` is read-only).
  - Preserves historical versions (`ARCHIVED`) and prior user acceptances, appends audit records (`LegalAuditEntry`), and triggers non-blocking `ReacceptancePromptModal` when a new `ACTIVE` version has `requiresReacceptance = true`.

## 3. Unresolved Backend Limitation
This Android workspace currently runs with Firebase/Room/Retrofit dependencies disabled in `app/build.gradle.kts` and persists state in memory (`HamrohViewModel` + `HamrohLegalRepository`). Production enforcement requires connecting a backend database/API so that:
1. Legal document versions, audit logs, and acceptance records are persisted durably server-side rather than in app memory.
2. Registration, booking, and reacceptance gating are enforced server-side with server-generated timestamps and signed role claims.
