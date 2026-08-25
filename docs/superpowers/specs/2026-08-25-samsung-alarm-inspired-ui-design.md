# MB Sayar — Samsung-alarm-inspired UI refresh

**Status:** Approved in conversation; awaiting written-spec review

## Goal

Make MB Sayar feel simpler, calmer, and easier to use on a phone. The visual
reference is Samsung's Alarm time-setting flow, but this design uses no
Samsung branding, icons, or other proprietary assets.

The Create Measurement screen is the first priority. The Measurement List and
Measurement Detail screens follow the same visual system.

## Shared visual system

- **Mode:** light mode only.
- **Typeface:** Android system Roboto; do not bundle a custom font.
- **Colours:** near-white background, dark charcoal text, soft off-white or
  pale-gray surfaces, and one restrained blue/lilac accent for selection and
  primary actions.
- **Shape and spacing:** rounded cards and sheets; an 8dp spacing rhythm;
  20–24dp horizontal page padding; 16dp card padding; at least 48dp tap
  targets.
- **Alignment:** reserve centered alignment for time selection, empty states,
  and primary action areas. Keep labels, dates, status, descriptions, and
  network results left-aligned so they are fast to scan.

## Type scale

| Element | Typeface and size | Alignment |
|---|---|---|
| Wheel picker's selected time | Roboto Regular, 56sp | Center |
| Screen title | Roboto Medium, 24sp | Start |
| Key range / result total | Roboto Medium, 18–20sp | Start |
| Primary button | Roboto Medium, 16sp | Center |
| Date, label, and status | Roboto Regular or Medium, 14–16sp | Start |

The selected picker row has high contrast; immediately adjacent values are
muted, helping the user identify the active time without visual noise.

## Create Measurement

1. Present Start and End as two spacious, rounded sections.
2. Each section contains a centered wheel-style hour/minute selector and a
   tappable, left-aligned date row with a calendar affordance.
3. Users can choose a time either by scrolling the wheel or by tapping the
   displayed time and entering it manually. Manual input validates hours and
   minutes immediately and retains the existing end-after-start validation.
4. Date selection opens in a rounded modal sheet with clear Cancel and Done
   actions.
5. A single full-width, rounded **Save measurement** button is the primary
   bottom action. Any validation message is concise and placed close enough
   to the action to be noticed.

## Measurement List

- Use a clear top heading, a polished empty state, and a prominent add action.
- Each measurement is a roomy rounded card. Its start/end range is the most
  prominent item; status is a compact, readable chip.
- Use the following user-facing state names:

| Derived state | List label | Meaning |
|---|---|---|
| `SCHEDULED` | Inactive | The period has not started. |
| `ACTIVE` | On progress | The measurement is currently running. |
| `READY_TO_CALCULATE` | Ready to calculate | The period ended and is ready for the user. |
| `CALCULATED` | Done calculating | The result has been saved. |

## Measurement Detail

- Begin with a summary card that clearly shows the time range and current
  status.
- When available, **Calculate** is the one obvious filled primary action.
  During calculation it shows progress and prevents duplicate taps.
- Once calculated, group values into simple Mobile and Wi-Fi cards. Preserve
  the existing download/upload information and Android covered-window note;
  use left-aligned labels and easy-to-scan values.
- Keep Delete visually separated at the bottom as a subdued outlined/destructive
  action, retaining its confirmation dialog.

## Boundaries and verification

- Preserve all existing navigation, persistence, validation, calculation, and
  permission behavior. This is a UI/UX refresh, not a feature expansion.
- Add or update Compose/unit tests where practical for the new status labels
  and time-entry validation.
- Verify the app builds and its existing unit tests pass after implementation.
