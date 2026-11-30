# Stability: UI and accessibility

Base: 6f1a2716c2074111934aad0ab462bc8701952b71. Unreleased; no Android build or publication.

- Retain the four primary modules and original dark celestial visual identity.
- Correct the order of width constraints in all four screens to make their existing 720 dp maximum effective.
- Provide a shared Settings entry on bottom-navigation and rail layouts; use existing state, persistence and notification permission flow.
- Add About with the actual build version and public repository, support and privacy links. No claim about authorship or licensing without evidence. Offline third-party notices and verified contributor credits are pending.
- Calendar cells expose full date, phase, selected state, today and note presence; city rows expose checked state; calculator keys have spoken Spanish labels and quick actions wrap.
- Keep touch targets and text scaling in view; minimum heights replace selected fixed heights; narrow calendar columns still need device validation. Increase the Material outline contrast without replacing the palette.

Acceptance: settings changes the existing ViewModel state; the About entry reports actual version metadata; selected calendar cells are exposed through semantics; all four destinations and Settings remain visible at a wide viewport. Three Compose/Robolectric regression cases added, not executed. Real TalkBack/Switch Access, font scaling, landscape, small screens, screenshot, contrast across all custom components and release upgrade checks remain outstanding. Light mode and complete localization are intentionally deferred because the existing custom canvas and gradients assume dark colors. No dependency, schema, application ID, signer, app version, or manifest change. No main-targeted PR or workflow dispatch until the Release-only CI conflict is resolved.
