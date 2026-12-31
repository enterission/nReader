# nReader v0.35 — Private test candidate

VersionCode 38; based on v0.34. No signing, application identity, endpoint, dependency, permissions or backup schema changes. Velvet Noir remains the single dark theme; Midnight Glow remains the app icon.

## Implemented scope

- Compact v0.33-style Search language bar in All/JP/CN/EN order, X closes Search.
- Larger two-by-two Appearance selector, with two preview rows per choice.
- One shared 1–4 column preference; gallery buttons cycle once per tap. Gallery item keys and existing grid states are retained. Automatic near-end loading is suppressed when the layout is switched, until scrolling resumes. Recommendations keep the same titles (up to six, including a partial last row). Management lists such as individual bookmarked pages and rankings retain their list behavior.
- Startup signature stays until the initial Home request returns (success, empty or error), with no timer or additional request. Short unlock retains existing state.
- New installs RTL; saved choices preserved, older installs without an explicit direction retain LTR.
- Compact Details header on fallback/loading/error.
- Increment-only Fap counter: count outside button; B icon, pink outline, small white spray, three asymmetrical animated dots, 20% pulse over 320ms. Reduced motion respected. No decrement or Undo. Existing local counter storage, rank and confirmed Settings reset retained. Pink B stats icon with four rounded blocks.
- Preserve last confirmed release on transient check failures, remove duplicate update-dialog entry. Settings show confirmed release and current check status separately.
- Preview Reset retains its draft transaction after an unsuccessful Random. Existing History removal behavior preserved.
- No Obtainium, FapWrap, automatic backup, public release or changes to existing signing workflow.

## Verification

- Node offline preview regression suite: passed, including new layout cycle, failed Random Reset, counter increment only and confirmed reset.
- Node mocked local live UI suite: passed.
- Python dependency audit unit suite: passed (scanner logic, not a live vulnerability scan).
- Native unit coverage added for recommended layout, column cycle and update-notice retention. Native compilation, unit tests, lint and resolved dependency scanning run in GitHub CI; their outcome must be checked separately.
- Signed APK: use existing reviewed main-only signing workflow after successful CI. No signing credentials are required here.
- Physical tests pending: mobile and BlueStacks (RTL/LTR preservation, all grid widths and rapid toggles, scroll anchoring, startup success/offline/error, quick unlock, animation reduced-motion, screenshots of Appearance and Details, confirmed counter reset).
- No measured performance claim. Use the separate PowerShell/ADB tool against permanent v0.33 baseline.

Leave NREADER_UPDATE_REPOSITORY unset for private testing; the preview update dialogue is a simulation. Do not publish a public release until approved.
