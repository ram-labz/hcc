# HCC iPhone companion roadmap

## Product goal
The Android wall tablet is the primary home command center. A native SwiftUI iPhone companion provides the equivalent of the Alexa mobile app: the same home, devices, routines, assistant, family data and alerts, at home or away. It is not a separate home automation system and does not require the owner's personal computer.

## Shared architecture
- Keep domain models and provider contracts independent of the Android views. Introduce a versioned HTTPS API and event stream, with shared schemas, contract tests, stable entity IDs and capability discovery.
- Phase 1: Android tablet hosts the authoritative household data and supported integrations, including scheduling, and offers local network pairing. Validate an always-on foreground host, recovery on reboot, battery/thermal impact and supported Android background execution on target hardware. Keep the existing local dashboard usable without a companion or external server.
- Phase 2: iPhone uses the same API and subscribes to state changes. Use local network discovery (Bonjour/mDNS), QR pairing with one-time expiring credentials, device-specific revocable sessions, Keychain/Android Keystore storage and authenticated encrypted transport. Do not trust LAN membership alone. Never embed secrets in the public repository.
- Phase 3: optional authenticated remote connectivity via an outbound encrypted relay or user-controlled VPN, no exposed home ports; choose implementation and costs after evaluation. LAN mode should remain free and work without internet. Remote control requires internet and a reachable host. APNs notifications require internet and Apple provisioning; use a minimal notification gateway if needed, with no sensitive camera or location content in push payloads.
- Phase 4: optional dedicated mini PC hosts HCC services, Home Assistant, local AI and DOOM. Transfer household configuration and data securely, preserve logical home identity and pairing where safe, and avoid duplicate routine execution. Android and iPhone clients reconnect to the new host without UI rewrites.

## Companion feature scope
- Home overview, favorites, device status, room/group controls, lights, climate, locks and garage.
- Live camera views and doorbell alerts where provider capabilities permit; access scoped by household role.
- Create, edit, enable, schedule and manually execute routines; time zone aware, authoritative host-side scheduling with idempotent execution, action outcomes and audit history.
- Shared calendars, chores, reminders, shopping lists and family locations with explicit consent and per-member visibility. Apple Calendar access through authorized EventKit or a validated sync provider; Find My People has no public third-party location API, so do not promise native sync. Optional opt-in companion location reporting, with clear permission controls and retention limits.
- Assistant chat and push-to-talk, conversation history subject to retention settings, and optional App Intents/Shortcuts. Do not promise replacing Siri system-wide or an always-listening custom wake word on iOS.
- Household invitations, owner/member/child roles, device pairing and revocation, notifications, settings, light/dark appearance. Restrict security-sensitive actions; use explicit confirmation and appropriate authentication; never blindly retry garage/lock commands.
- Show offline/stale state honestly; cache non-sensitive read data, prevent silent execution of stale commands, and reconcile changes on reconnect.

## Delivery gates
1. Android foundation and real provider capability tests; confirm target tablet performance.
2. Shared API contract, durable data migration, authorization, LAN pairing, reconnection and host scheduling tests.
3. Native iPhone companion MVP: dashboard, controls, routines, calendar, local pairing. Validate using actual iPhone and Android hardware.
4. Remote access, notifications, cameras, consent-based family location and security review. No mandatory cloud subscription is assumed; relay hosting and Apple distribution may incur costs.
5. Optional mini PC migration and DOOM integration, with rollback and single-authority scheduling tests.

Current status: design only. The current Android APK does not yet expose a shared API or execute real smart home actions. No iOS code or Apple build has been created. Do not launch paid CI or enroll in new services without approval.
