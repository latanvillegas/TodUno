# Visual contract — owner-supplied Cosmic Premium references

Baseline signed candidate 0.0.3 (20003): run 46441283939, commit 8e72492d6832285a83ca524012222e3bbdb20489; 58 Android tests passed. Preserve that artifact. This draft is not the signed candidate and must not be distributed under its identity. Next release number is not activated; continuing the owner-selected sequence suggests 0.0.4, subject to release reservation.

## Visual source and rules

Five supplied reference images: calendar, lunar observatory, astronomical clock, settings and calculator. Use the same night-blue scenery, cyan selection treatment, gold highlights, thin blue outlines, compact corners, meaningful side panels and exact existing calculator key colors. Artwork files are cropped directly from the supplied calendar image: 364×167 hero (moon and mountains), 112×719 approximate rail (stars, Earth, radio telescope); no screenshot labels or invented values. These are decorative images, not astronomical observations. Real calculations, notes and times remain live. Dark appearance follows the references; existing light/system modes remain accessible.

## Layout acceptance

- Compact phones: one column, bottom navigation, all real actions accessible and scrollable; no scaled-down tablet screenshot.
- Medium: icon rail where suitable, stacked panels when content width is below 680 dp or font scale above 1.15.
- Expanded tablets: branded 120–136 dp rail at window >= 840 dp, asymmetric 3:2 content panels at >=680 dp of available content (dense spacing below 840 dp). Calendar plus selected day/notes; lunar hero plus cycle, telemetry plus upcoming phases; clock plus world cities; calculator display, actions and keypad together beside history. Headers use actual supplied decorative art.
- Existing preference fields, alarms, data schema, calculator colors, test tags and application ID are preserved. No static example city, notes, eclipse dates or result values.

## Remaining exact-reference work before release

1. Calendar: complete cycle, upcoming phases and events dashboard sections using existing astronomical state; improve today versus selection and backup status with real data.
2. Observatory: circular cycle indicator, realistic phase texture, event imagery, layout refinements. The reference's position, altitude/azimuth and visibility controls require actual observer geometry; do not add fake controls.
3. Clock: refine horizontal analog and digital composition; alarms and sunrise/sunset shown in the reference are not existing general alarm or location services. Implement and validate before exposing.
4. Settings: grouped inline wide Preferences/About panels, reset confirmation and credits/licenses; keep real preference and permission handlers.
5. Calculator: retain exact key colors; add real quick settings and scientific/astronomical/converter modes only when implemented. No example history.
6. Verify reference fidelity with actual screenshots on compact 360/400 dp, medium 600/720 dp, expanded 840/1000/1200 dp, orientations, font scale, light/dark, TalkBack and all existing tests. Do not claim visual equivalence until real screenshots reviewed. No local Android build, no extra CI jobs and no automatic dispatch.

First implementation slice only: reference decorative art, palette/outlined cards, brand rail, asymmetric dashboard and live selected-date panel. Remaining work is explicitly tracked above.

## Second implementation slice

Calendar now includes actual selected-date phase and six metrics, cycle progress, upcoming phases and up to four calculated events, beside the agenda. Observatory uses a circular gauge derived from selected-date fraction; clock uses width-aware analog/digital grouping. Expanded Settings stays inside the illustrated rail and shows actual About/version beside grouped preferences. Calculator includes real quick preference toggles and notification-permission handling beside existing history. Phone layouts stack and large font scale disables asymmetric panels. No new alarm scheduler, local ephemeris, converter, or fabricated data. No release identity change or CI dispatch. Remaining requirements above should be read as a checklist, not as assertions that each feature is finished.

## Third implementation slice — working section tabs and offline tools

Calendar tabs filter the complete dashboard, cycle, events, notes or backup. Observatory tabs filter Moon, cycle or events. Settings tabs switch between preferences and About. Calculator tabs select the existing scientific keypad, a real astronomy tools panel, or offline unit conversion (distance, angle, time, affine temperature). Unit conversion validates finite numeric inputs and dimension compatibility. The astronomy panel uses the selected-date ephemeris, approximate mean-obliquity equatorial rotation, exact AU and speed-of-light constants; it does not claim local position/visibility, sunrise or sunset. New pure JVM regression tests cover numeric anchors, rejection and equatorial rotation. Existing history and preferences remain available; no permissions, database migrations, CI or release changes. Android compilation and visual tests pending. General recurring alarms, observer-specific altitude/azimuth, local sunrise/sunset, texture fidelity and reset/credits remain open. No fictitious controls or hardcoded observational values.

## Fourth implementation slice — reset and regression coverage

A confirmed reset changes only the seven visible general preferences in a single DataStore edit; the ViewModel reconciles lunar alerts and the widget after successful persistence. It preserves Room, cities, dial, timer and stopwatch. Added repository reset regression and compact UI tab tests for converter and backup actions. Existing settings visibility tests explicitly scroll the target before interaction because the reference preferences panel is taller. No test is removed. A failed reset reports an error rather than claiming success; external side effects can fail independently of the atomic preferences edit. All Android test execution remains pending. No change to the signed 0.0.3 artifact, skill, workflow or app release identity.

## Fifth implementation slice — manual observer geometry

The Moon tab provides manual latitude and longitude, validated against geographic ranges; coordinates remain in transient saveable UI state, not a database or preference or remote service. The existing lunar ephemeris is evaluated at 12:00 UTC on the selected date. WGS84 sea-level observer subtraction accounts for lunar parallax before projection to east, north and up. Azimuth is clockwise from true north and undefined for a vertical direction. Geometric altitude is not visibility; refraction, terrain, observer elevation, apparent sidereal time and intraday ephemerides are not modeled. No location permission, networking or dependency was added. JVM regression cases cover J2000 sidereal anchor, zenith, east/west parallax, longitude, poles and input rejection. Android test execution and physical device screenshots remain pending. No changes to release identity or workflow. Local sunrise/sunset, general recurring alarms, visual texture and verified credits remain open.

## Sixth implementation slice — astronomical clock solar information

The clock now has a live civil-date astronomical card with lunar phase and illumination from the date-specific ephemeris (12:00 UTC), plus approximate sunrise and sunset from manually entered coordinates in the device time zone. Solar coordinates follow the US Naval Observatory approximation (https://aa.usno.navy.mil/faq/sun_approx); the standard apparent horizon is −0.833 degrees (https://gml.noaa.gov/grad/solcalc/glossary.html). The search uses local civil-day boundaries rather than assuming a 24-hour day, checks crossings at one-minute intervals, and refines times to about one second numerically; this is not a claim of observational accuracy. Extremely brief grazing events may be missed; missing crossings are shown as such. No GPS, network, persistent coordinates or dependency added. Test cases cover equinox, the date line, daylight-saving day length, polar non-crossings and invalid inputs; Android execution pending. Existing clock ticker and keypad untouched. General alarms, texture, verified credits and physical screenshots remain pending. No release or workflow change.

## Seventh implementation slice — About credits and repository status

About now displays the verified repository identity, primary declared technologies, upstream project links, the solar reference, documentation, and an explicit notice that the repository lacks an authorized project license. This is not a complete third-party license inventory; resolved dependency notices, artwork provenance and redistribution rights must still be reviewed and approved before release. No personal identity, author attribution or license is inferred. README distinguishes public 0.0.1, successful 0.0.3 candidate CI (run 46441283939, reviewed main SHA), and proposed 0.0.4 draft. This checks CI metadata, not an independent APK signature or hash verification. No build, permission, dependency or release identity change. About accessibility and device visual verification remain pending.

## Eighth implementation slice — recurring clock reminders

The clock has a bounded list of up to 32 weekly reminders, with creation, editing, deletion, enable/disable and weekday selection. The isolated local SharedPreferences store is independent of notes, timer, lunar alerts and Room; the existing JSON export/restore does not include these new reminders. A single inexact AlarmManager wakeup advances due records before posting distinct notifications, with restart, package replacement and wall-clock/time-zone reconciliation. No additional permissions or dependencies. The existing notification permission is requested only from the user action. DST gaps normalize forward; overlaps use the later occurrence; no missed-event replay after a clock/zone change or reboot, and delayed deliveries more than two hours old are discarded. Android may defer notifications, user settings may silence them, and force-stop can prevent delivery; these are not exact wake-up alarms. Scheduling/persistence failures are surfaced, and there is no promise of exactly-once notification delivery after a process crash. Weekly recurrence tests added; CI and real device tests remain pending. Release identity and workflow unchanged.

## Ninth implementation slice — procedural lunar relief and privacy documentation

Large glowing lunar disks now add 96 deterministic multiscale projected craters with radial foreshortening and phase-dependent rim contrast, replacing part of the previous fine-grain drawing budget. Projection and stroke data are constructed in the draw cache. Surface landmarks rotate consistently with the selected hemisphere, while the existing illuminated terminator, palettes and compact rendering are retained. No new image, dependency or permission. Texture remains illustrative, not an actual selenographic map or a claim of photographic equivalence. Regression cases cover deterministic bounded geometry; Android and visual evaluation are still pending. Draft privacy documentation now records recurring reminder storage, manual coordinates and the current backup limitation. No release identity change or workflow dispatch.

## Tenth implementation slice — portable recurring alarm backup

JSON v1 now exports an optional recurringAlarms array containing only UUID, hour, minute, weekday mask and enabled state, not absolute trigger timestamps. Legacy backups without this array and empty arrays preserve all existing alarms. Strict validation rejects invalid UUIDs, duplicates, invalid types/ranges and more than 32 alarms before any write. Merge capacity is checked before Room writes and again under the alarm lock. Local definitions win on UUID conflicts; newly imported enabled alarms are scheduled in the destination time zone without replaying expired timestamps. Room, DataStore and the independent alarm store do not share a transaction: a late alarm failure reports partial restoration; retry is idempotent by UUID. No new permission, dependency, schema or format-version change. Added Robolectric regression cases, not yet executed. OS device-transfer inclusion remains separate; explicit JSON export is supported. Release and workflow unchanged.

## Eleventh implementation slice — reference layout review and clock date correction

Static review found that the clock used the calendar selection for its lunar dial, and sequential 3+3 grid spans left unused tablet space before the alarms card. The dial now uses the current civil date derived from the existing minute ticker, independent of the calendar selection, and the alarm card is next to the hero. Solar information pairs with a functional date/time panel (local app format and Android date settings intent), while world clocks occupy a full-width row. Focused calendar Notes and Cycle sections no longer leave an unused asymmetric column. This is a static source/layout correction; no physical screenshot or Android build evidence is available. No new permissions, dependencies or release identity changes.

## Twelfth implementation slice — lifecycle and responsiveness review

Recurring notification availability now checks app permission, global notification settings and the specific channel; refreshes when returning to the app, and offers a real system settings route. Alarm editing scrolls for larger fonts and actions wrap in narrow panes. The scheduler recovers nonpositive trigger timestamps and isolates notification delivery failures per due reminder. Solar crossing calculation runs on Dispatchers.Default with a keyed loading state, avoiding stale results after changing coordinates or day. Source inspection only; Android build, TalkBack and device results remain pending. No changes to signing, release identity, permission declarations, workflow or dependencies.

## Release preparation checkpoint

See [0.0.4 pre-activation review](RELEASE_0_0_4_PREPARATION.md). This records prior CI evidence and explicitly distinguishes a proposed release from a reserved or compiled release. No activation or dispatch.

## Calendar Enterprise 3D — eight-phase identification

Calendar-only colors (new slate, waxing cyan, first-quarter blue, waxing gibbous violet, full gold, waning gibbous lilac, last-quarter coral, waning crescent mint), eight distinct short codes and complete legend. Daily disks retain computed fraction and hemisphere; canonical fractions are used only in phase reference icons. Compact 3D relief adds three scaled crater rims rather than full observatory regolith; selected and major-phase cells use larger disks, eclipse/supermoon markers reflect computed events, and screen readers receive phase, illumination and event names. The colors are illustrative, not physical lunar colors. Existing calculator palette, astronomy calculations, backup and release identity unchanged. Added palette regression test; no Android execution, screenshot or build. Very narrow screens and large text still require device accessibility review.
