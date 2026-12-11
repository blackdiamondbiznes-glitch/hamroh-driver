# Hamroh Admin Ecosystem — Architecture, Supabase Contracts & AI Studio Prompts

> **Scope Note**: This repository is the **Hamroh Driver** Android app (`uz.hamroh.driver`). Admin features were intentionally removed from Hamroh Driver so drivers never ship unused admin code. Deploy **Hamroh Admin Web** and **Hamroh Admin Mobile** as two separate AI Studio projects connected to the same Supabase project (`VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY`) with zero database schema changes.

---

## 1. Authentication & RBAC Guard (`profiles.admin_role`)

1. **Phone-to-Email Auth Mapping (Supabase GoTrue)**:
   - Normalize Uzbekistan 9-digit phone number (strip non-digits, strip leading `998`, keep 9 digits).
   - Email format: `998<9_digits>@phone.hamroh.uz`
   - Endpoint: `POST /auth/v1/token?grant_type=password`
2. **Profile & Role Check Immediately After Sign-In / Session Restore**:
   - Query `GET /rest/v1/profiles?id=eq.<user_id>&select=*`
   - Read `profiles.admin_role`:
     - `super_admin` — Full access: Dashboard, Users, Drivers, Vehicles, KYC Verifications, Listings, Bookings & Disputes, Finance, Reviews, Safety Complaints, Notifications, Audit Log, Tariff Settings, Legal Documents.
     - `moderator` — Operations & Safety: Dashboard, Users (block/unblock), Drivers, Vehicles, KYC Verifications, Listings, Bookings & Disputes, Reviews, Safety Complaints, Notifications, Audit Log. **Blocked from** Finance ledger, Tariff Settings, and Legal Document publishing.
     - `finance` — Financial Oversight: Dashboard KPIs + Finance ledger + Audit/Commission read-only visibility. **Blocked from** KYC mutations, user blocking, safety complaints, tariff edits, and legal edits.
     - `none` / `null` / empty — **Access denied**: show localized error (`"Bu tizim faqat Hamroh administratorlari uchun."`), clear local session, and call `/auth/v1/logout`.
   - Disable self-registration on Admin Web & Admin Android (admins are provisioned in Supabase `profiles.admin_role`).

---

## 2. Verified Supabase Tables & RPC Contracts

### Dashboard & Period Metrics
- **RPC**: `POST /rest/v1/rpc/admin_dashboard`
  - Params: `{ "p_period": "today" | "7d" | "30d" }`
  - Response fields:
    - `trips` (`int`)
    - `gross_sum` (`int`, UZS)
    - `commission_sum` (`int`, UZS)
    - `bonus_sum` (`int`, UZS)
    - `pending_verifications` (`int`)
    - `active_disputes` (`int`)
    - `open_safety` (`int`)
    - `total_users` (`int`)

### Users & Blocking
- **RPC**: `POST /rest/v1/rpc/admin_user_rows`
  - **CRITICAL**: Always pass `p_query` (send `""` for "all", never omit `p_query`).
  - Params: `{ "p_query": "" }`

### Bookings & Disputes
- **RPC**: `POST /rest/v1/rpc/admin_booking_rows`
  - **CRITICAL**: Use `admin_booking_rows(p_status)` instead of querying the `bookings` table directly.
  - Params: `{ "p_status": "" | "draft" | "confirmed" | "in_progress" | "completed" | "cancelled" | "disputed" }`

### Finance & Wallets Ledger
- **RPC**: `POST /rest/v1/rpc/admin_finance_rows`
  - **CRITICAL**: Map the actual returned finance columns (`kind`, `direction`, `amount`, `source`, plus timestamp/user/reference fields) — do **not** expect generic `title`/`subtitle`/`status` columns.
  - Handle empty arrays and `0` sums safely.

### Driver KYC Verifications
- **Table**: `driver_verifications`
  - Fields: `id`, `driver_id`, `driver_name`, `phone`, `doc_type`, `license_number`, `pinfl`, `driving_license`, `registration_certificate`, `vin`, `car_model`, `car_color`, `car_plate`, `status` (`pending` | `approved` | `rejected`), `debt_balance`, `rejection_reason`, `created_at`.
  - Rejection rule: Require a non-empty `rejection_reason` before submitting rejection.

### Safety Complaints
- **Table**: `complaints`
  - Fields: `id`, `booking_id`, `category`, `description`, `status` (`open` | `resolved` | ...), `created_at`.

### Platform Tariff Settings
- **Table**: `app_settings` (`select=key,value`)
  - Verified keys:
    - `commission_percent` (decimal / number)
    - `welcome_bonus` (integer, UZS)

### Broadcast / Targeted Notifications
- **Table**: `notifications`
  - Fields: `id`, `user_id`, `icon_name`, `title`, `body`, `target_tab`, `read`, `created_at`.

### Legal Documents & Audit Trail
- **Tables**: `legal_documents`, `legal_acceptances`, `legal_audit_logs`
  - Lifecycle: `draft` -> `legal_reviewed = true` (`approved_by_role = "super_admin"`) -> `active` (previous active archived, optional `requires_reacceptance = true`).
  - Placeholder guard: Block review/activation if text still contains `[Korxonaning...`, `[STIR]`, `[Manzil]`, `[Rasmiy elektron pochta]`, `[Telefon yoki rasmiy aloqa kanali]`, `[Domen]`, or `tasdiqlanganidan keyin belgilanadi`.

---

## 3. Unified Hamroh Design & Localization Tokens

- **Theme**: Respect system dark/light preference by default (`SYSTEM`), with manual toggle (`LIGHT` / `DARK`).
  - Light: Background `#F3F6FB`, Surface `#FFFFFF`, Border `#E2E8F2`, Primary Cobalt `#1652C8`.
  - Dark: Background `#0B101B`, Surface `#151E30`, Elevated `#1C263B`, Primary `#6098FF`, Cyan `#38BDF8`, Amber `#F59E0B`.
  - Semantic: Emerald `#10B981` (approved/credit), Amber `#F59E0B` (pending/disputed), Rose `#F43F5E` (rejected/blocked/debit).
  - Numerals: `tabular-nums` for all UZS currency, counts, phones, and plates.
- **Languages**: Follow system/browser locale by default with manual switcher for **O‘zbekcha (`uz`)**, **Русский (`ru`)**, and **Qaraqalpaqsha (`kk`)**.

---

## 4. Ready-to-Use AI Studio Project Prompts

### Project A — Hamroh Admin Web Panel (Create a new Web App in AI Studio)

```text
Build "Hamroh Admin", a responsive web operations dashboard (React + TypeScript + Vite + Tailwind CSS + Lucide icons) connected to our existing Supabase backend using Secrets VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY (declared in .env.example, never hardcoded).

Authentication & RBAC:
- Login screen only (no self-signup). Accept Uzbekistan phone (+998 XX XXX XX XX) + password; convert phone to 998<9digits>@phone.hamroh.uz for Supabase GoTrue signInWithPassword.
- After login and on session restore, fetch profiles where id = auth user id. Only allow profiles.admin_role in ['super_admin', 'moderator', 'finance']. Any other user sees "Bu panel faqat Hamroh administratorlari uchun" and is immediately signed out.
- Scope navigation & mutations by role:
  - finance: Overview KPIs + Finance Ledger only.
  - moderator: Overview, Driver KYC & Blocking, Users, Bookings & Disputes, Safety Complaints, Notifications. No Finance or Settings/Legal edits.
  - super_admin: All modules including Tariff Settings (app_settings) and Legal Documents.

Required Modules & Exact Supabase Contracts (do NOT modify database schema):
1. Overview: Period filter ("Bugun" / "Oxirgi 7 kun" / "Oxirgi 30 kun") calling RPC admin_dashboard(p_period). KPI cards for trips, gross_sum, commission_sum, bonus_sum, pending_verifications, active_disputes, open_safety, total_users.
2. Driver KYC & User Blocking: List driver_verifications with detail slide-over drawer (PINFL, license, registration_certificate, VIN, car_model/color/plate). Approve or Reject (rejection reason required). Search users via RPC admin_user_rows(p_query) — ALWAYS pass p_query ("" when empty). Include block/unblock actions with confirmation modal.
3. Bookings & Disputes: Use RPC admin_booking_rows(p_status) instead of querying bookings directly, with status filter pills including "disputed".
4. Finance & Wallets: Use RPC admin_finance_rows and map columns kind, direction, amount, source (do NOT map title/subtitle/status). Show total credit/debit summaries and CSV export.
5. Safety Complaints & Notifications: List/resolve complaints table entries and publish notifications to users.
6. Tariff Settings & Legal Documents (super_admin only): View/update app_settings keys commission_percent and welcome_bonus; manage legal_documents drafts/review/activation with unresolved-placeholder validation.

Design & Localization:
- Match Hamroh design: Cobalt #1652C8 / #6098FF, Neon Cyan #38BDF8, Amber #F59E0B; Dark (#0B101B / #151E30) & Light (#F3F6FB / #FFFFFF) themes defaulting to system preference with manual toggle; tabular numerals for UZS sums; full UZ / RU / KK localization defaulting to browser locale with switcher.
- Keep desktop sidebar collapsible and mobile layout clean with slide-over detail drawers.
```

---

### Project B — Hamroh Admin Android App (Create a new Android App in AI Studio)

```text
Build "Hamroh Admin", an Android mobile operations companion app (Kotlin, Jetpack Compose, Material 3, Navigation Compose, Ktor, Kotlinx Serialization) connected to our existing Supabase backend using BuildConfig/Secrets VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY (never hardcoded).

Authentication & RBAC:
- Login screen only (no sign-up tab). Accept Uzbekistan 9-digit phone + password, convert to 998<9digits>@phone.hamroh.uz for GoTrue password grant, persist session securely with token refresh.
- Immediately verify profiles.admin_role in ['super_admin', 'moderator', 'finance']. Reject all other roles with localized Uzbek error message and sign out.
- Enforce role scoping:
  - finance: Dashboard + Finance only.
  - moderator: Dashboard, KYC & Users, Bookings/Disputes, Safety & Notifications (no Finance/Tariffs/Legal edits).
  - super_admin: Full access including app_settings and legal_documents.

Required Screens & Exact Supabase Contracts (do NOT change database schema):
1. Dashboard: Period chips (today / 7d / 30d) calling RPC admin_dashboard(p_period) + role-scoped KPI summary cards and quick queues.
2. KYC & Users: Inspect pending driver_verifications in a ModalBottomSheet (PINFL, license, registration_certificate, VIN, vehicle details), approve or reject with mandatory rejection_reason. Search users via RPC admin_user_rows(p_query) always passing p_query ("" for all), with block/unblock confirmation dialog.
3. Finance & Bookings:
   - Bookings/Disputes tab calling RPC admin_booking_rows(p_status) (not direct bookings select) with status chips including disputed.
   - Finance tab (super_admin/finance) calling RPC admin_finance_rows and mapping kind, direction, amount, source columns safely.
4. Safety & Broadcast: Manage open/resolved complaints and send broadcast/targeted notifications.
5. Control (super_admin): Edit app_settings (commission_percent, welcome_bonus) and manage legal_documents lifecycle with placeholder checks.

UI, Theme & Polish:
- Adaptive layout: NavigationBar on phones, NavigationRail on tablets/foldables, edge-to-edge WindowInsets, 48dp touch targets.
- Match Hamroh branding: Dark (#0B101B / #151E30) & Light (#F3F6FB / #FFFFFF) themes following system theme by default with manual override; UZ / RU / KK following system locale by default with manual override.
- Include unit tests covering admin_role RBAC gating, admin_user_rows(p_query) / admin_booking_rows(p_status) / admin_finance_rows mapping, and KYC rejection validation.
```
