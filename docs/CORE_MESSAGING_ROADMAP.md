# Lattice core messaging: this round

| | |
| --- | --- |
| Status | Planned 2026-12-26. Nothing here is built yet. |
| Code baseline | `upstream/knit-2.15.0`, Knit 2.15.1-alpha.0 merged. Every "today" below was read from it. |
| Runs beside | `docs/ANTI_TRACKING_ROADMAP.md`. Nothing here touches adverts, links, envelopes or relay timing. |
| Model | Telegram, for how writing and sending feel. Not for its cloud, which Lattice does not have. |

Effort is in focused work sessions, as in the anti-tracking plan: S = 1-2, M = 3-6, L = 7-15.

## 1. Where Lattice stands

The Knit merge already brought much of this. The build before it sent the message when you pressed Enter, so multi-line
text could only be pasted.

| | Lattice today | Telegram | Gap |
| --- | --- | --- | --- |
| Multi-line text | Enter starts a line, Send or Ctrl+Enter sends | The same, with a setting for Enter | Setting only |
| Message box height | 4 lines, then it scrolls | Grows further, and opens to a full editor | Yes |
| Text length | 2,000 characters. A longer paste is refused whole | 4,096 free, 8,192 Premium, 32,768 in its rich editor; anything longer is split | Yes |
| Long message in the thread | Drawn at full length | "Show more" after about 8,000 characters | Yes |
| Formatting | Bold, italic, strikethrough, monospace | Those, plus spoiler, quote, code block, links | Partly |
| Attach after typing | Not possible: the attach buttons leave once there is text | Always there | **Yes** |
| Photos at once | 10 as an album (debug builds only) | 10 | Release switch |
| Files at once | 1 | 10 | Yes |
| Photo quality | Always resized to 1280 px; a photo picked as a file is resized too | Compressed or original | **Yes** |
| File size | 8 MB in chat; up to 8 GB phone to phone, from a different menu | 2 GB free, 4 GB Premium | The hand-over between the two |
| Edit a message | 24 hours, 10 times (debug builds only) | 48 hours | Release switch |
| Delete | This phone only | For everyone | Yes |
| Forward, select several messages | Neither | Both | **Yes** |
| Reply | From the menu | Swipe, or quote part of a message | Yes |
| New-message marker | None | "Unread messages" line, opens there | Yes |
| Voice notes | Waveform, seek | Those, plus speed | Speed |
| Drafts | Text and formatting | Text, formatting, reply | Reply, attachments |
| Search, stickers, reactions, pins, mute, photo editor, location | Yes | Yes | None worth this round |

Telegram's limits are from [limits.tginfo.me](https://limits.tginfo.me/en) and its
[July 2026 post](https://telegram.org/blog/communities-editor-invisible-messages), read 2026-12-26.

## 2. Rules for this track

1. **Knit phones must still read us.** A receiver cuts a message at 2,000 characters (`InboundPipeline`, both the message
   and the edit), so raising the number alone would lose the end of a message with nobody told. Anything longer needs a
   form an older build shows sensibly.
2. **Large things travel when asked for.** A message is copied to every phone that carries it; an attachment is fetched by
   those who want it. So length belongs in an attachment, never in the frame.
3. **Nothing new leaves the mesh**, and nothing tells more than before. Each item below names what it reveals.
4. **Say what is true.** "Deleted for everyone" is a promise no mesh can keep.
5. **Never refuse in silence, and never cut in silence.** If something can't go one way, offer the way it can.
6. **No new field numbers without checking Knit.** Lattice and Knit read the same message format, so a number either picks
   alone can come to mean two things. Prefer a file type of its own, as link previews do; otherwise agree the number.

## 3. This round

### U1. A message box that keeps up (M, no wire change)

- **Attach while typing.** The attach button stays beside Send once there is text. One sheet behind it: photo or video,
  camera, file, location. What was typed becomes the caption.
- **Height.** Grows to 8 lines or 40 % of the space above the keyboard, whichever is less, then scrolls. From 4 lines an
  expand button opens a full-screen editor with the same draft, cursor and formatting.
- **Enter key setting.** New line (as now) or send. A keyboard's Ctrl+Enter always sends.
- **Paste.** A paste past the limit goes in whole and is offered as a long message (U2), instead of being refused.
- **Drafts** keep the reply they answer and what was attached, through leaving the chat and restarting the app.

*Reveals:* nothing. *Done when:* a caption can be typed before or after picking; a 500-line paste neither vanishes nor
stutters on the oldest test phone; TalkBack reads the sheet and the expand button; the send button never moves under a
thumb while the box grows.

### U2. Long text (M, additive on the wire)

- Up to 2,000 characters: as today.
- Past that, up to 32,768: the message carries the opening, and the whole text goes as a sealed text attachment. A new
  build draws one message. An older build, or Knit, shows the opening and a text file: any attachment with a name is drawn
  as a file there (`attachmentKindOf`), which is how videos were added too.
- **Show more.** A long message is folded in the thread and opens on its own scrolling page. Copy, search and translate
  work on all of it, folded or not.
- Past 32,768: offered as a text file.
- With a photo or file attached the limit stays 2,000, since a message carries one attachment. Telegram's free caption
  is 1,024.
- **The Nearby room stays at 2,000.** Everyone in range pays for what is posted there.
- Until the attachment lands, the opening shows with "Rest of the message is on its way".

*Reveals:* to carriers, that a message has an attachment, and its size. The sizes are padded to 4, 8, 16, 32, 64 or 128 KB
steps, so a length is a range and not a number. *Cost:* 32,768 characters are about 32 KB in English and up to 96 KB in
Hindi, seconds to about half a minute over Bluetooth. *Done when:* a mesh-lab scenario carries a long message through a
relay to a phone that was away; a build without U2 shows the opening and the file; an edit replaces the whole text.

### U3. Attachments that go (M, then L)

First, with no wire change:

- **Original quality.** For photos, a choice before sending: standard (1280 px, as now) or original. An original loses its
  location and camera data first, without being recompressed (`ImageStrip`). Today not even the file button sends one.
- **One way to send a file.** A file over 8 MB no longer ends in "too large": if the person is nearby the same button hands
  it to Direct file send (up to 8 GB), and if not, says so.
- **Several files at once**, up to 10, sent in order, each with its own progress and cancel. Sharing several items into
  Lattice from another app too, which it does not accept today.
- **Progress, cancel and retry on the sender's side**, in the chat and in the notification. Over Bluetooth the receiver
  already reports what it holds every two seconds (`blobprog`); only the chat does not show it.

Then, larger:

- **Direct file send resumes** after the Wi-Fi link drops, from where it stopped, and takes a queue.
- **Attachments survive a restart.** A part-received attachment is thrown away when the mesh restarts. For sealed ones (DM,
  group) it need not be.
- **Download rules** per chat type and size: on its own, or on tap.

*Reveals:* an original shows its true size to carriers; the choice says so. *Done when:* ten files queue and one can be
cancelled without losing the rest; a 1 GB direct transfer survives the phones being carried apart and back; an original
photo arrives with no GPS tags (a test reads the bytes).

### U4. Acting on messages (M, one additive control)

- **Select several**, then copy, forward, save or delete.
- **Forward** to one or more chats. The copy carries no name of who first wrote it, and no link to the original. Telegram
  shows the source unless asked not to; here it would tell a third person who talks to whom.
- **Swipe to reply**, and reply to a selected part of a message.
- **Unread line**, and the chat opens at it.
- **Delete for everyone**, for DMs and groups, for your own messages, within 48 hours. Phones that get the request remove
  the message. The dialog says what is true: *"Removed from phones that get the request. Someone may already have read or
  saved it."* Carriers keep the sealed copy until it expires; making them drop it needs the wire break
  (`docs/NEXT_WIRE_BREAK.md` item 15).
- **Voice notes** at 1.5x and 2x.

*Reveals:* forward, nothing. Delete for everyone, to carriers, one more sealed message. *Done when:* a mesh-lab scenario
deletes a message whose request arrives before it does; a forwarded photo has a new key and a new
hash, so nobody carrying both can tell they are the same picture. (It also means the bytes travel again.)

### U5. Turn on what is already built (S, needs phones)

Message edits, photo albums and the photo editor are on in debug builds and off in release ones until someone has tried
them on phones. **The APK being tested now has all three on.** Things worth trying on it:

- Edit a message; then edit one while the other phone is out of range, and bring it back.
- Send ten photos as an album, with one phone walking away halfway.
- Crop, draw on and blank out part of a photo, send it, and check the other phone has only the edited one.

When they pass, flip the three switches in `app/build.gradle.kts` for release.

## 4. Order

1. **U1**, attach-while-typing first: the smallest change that is felt most.
2. **U3**'s first half.
3. **U2**, which reuses U3's sending and progress.
4. **U4**.
5. **U5** whenever the phone tests pass.
6. **U3**'s second half.

F16 in the anti-tracking plan is small, and more urgent than any of these. It goes first or beside U1.

## 5. After this round

Wanted, and not now: spoilers, quotes and code blocks, and typing `**bold**`; polls; pins shared with the chat; messages
that disappear; several photos and files in one message; live location; chat folders; a "notes to self" chat; sending
at a set time, which for a mesh may better be "send when they are in range"; video over 61 seconds.

**Not copied from Telegram:** anything that needs a server (cloud history, channels, bots), "last
seen", and a source name on forwards.

## 6. Decisions to make

| # | Question | Recommended | Needed for |
| --- | --- | --- | --- |
| UD1 | Longest text | 32,768 characters, Telegram's editor's own limit | U2 |
| UD2 | How a long message is marked | A file type of its own and a name, with no new field. First see on a phone how an older build opens it | U2 |
| UD3 | Default photo quality | Standard. An original is many times the bytes, over a slow radio | U3 |
| UD4 | Who may delete for everyone | The author only; no group admins | U4 |
| UD5 | Enter key | New line | U1 |

## 7. Change log

| Date | Change |
| --- | --- |
| 2026-12-26 | Written, after reading the merged code. |
