v1.17: a ledger for the inbox, and the inbox actually loads

Includes v1.16, which was never released on its own.

**The look**

- The inbox reads like a ledger: one idea per row with a thin line
  between rows. Unread ideas have an accent stripe in the margin.
- Ideas and tab titles are set in a serif, like a suggestion card. The
  buttons and labels stay in the plain sans.
- Each idea's status is a shop tag. The same tags are the status
  picker in the idea sheet.
- Calmer controls: squarer buttons and chips, sentence-case labels, a
  flat tab bar. Your palette choice is unchanged.

**Fixes**

- The inbox now opens straight away. Before, with a saved sign-in it
  stayed empty until you pressed refresh.
- Signing in now lasts. A Google sign-in only holds for an hour, so
  opening the app later meant signing in again by hand. It now renews
  itself in the background, including mid-session.
- Times are right. "3h ago" was off by your time zone (seven hours in
  Arizona), because the sheet's times were read as local time.
- The Tools filter shows tool ideas only. It used to include every
  feature idea as well.
- Replies reach people. The main button is now "Email reply": it saves
  the reply to the thread and opens your mail app addressed to the
  person, with the text filled in. Before, "Send" only saved it, and
  "Open in mail" left the To line empty.
- Ideas deleted or edited by hand in the sheet now show up after the
  next full read, which runs every 12 hours. A new idea arriving at
  just the wrong moment can no longer be missed by a sync.
- A failed status or note save no longer undoes other changes that
  arrived in the meantime.

Signed with the same key as earlier builds, so it installs over v1.15.
