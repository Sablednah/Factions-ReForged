# Changelog

## 1.13.2 — 2026-12-16

Requires SableCraft Standards 1.13.4.

### Added

- **Fabric, on every version.** The same mod, from the same code: every command, rule, border and
  map layer. Fabric also needs Fabric API and Forge Config API Port.
- **Minecraft 1.21.1 and 1.20.1** (NeoForge and Forge), so the mod now covers six Minecraft versions
  on two loaders each. On 1.20.1 the territory layer needs JourneyMap 6; with JourneyMap 5 the rest
  of the mod works and there is no layer.

### Fixed

- **A stranger could empty a bucket into your claim**, lava included, or scoop your water out of it.
  Buckets never reach the block-placing check every other item goes through. They now ask the same
  question a placed block does.
- **A standard broken in creative mode could rename a later banner.** Nothing drops in creative, so
  the note saying "a standard just fell here" was left waiting for the next banner broken there.
- The mods list showed "â€”" where the description has a dash.

## 1.13.1 — 2026-11-03

Requires SableCraft Standards 1.13.1.

### Added

- **`FactionsApi.addMember`** puts a player in a faction exactly as accepting an invite would: the
  lowest rank, their invites and join requests cleared, and the faction told. Returns false (and
  logs why) for a faction that doesn't exist or a player who is already in one. Made for a modpack
  that lets the second player to reach a shared base join the faction that holds it.

### Changed

- **`FactionsApi`'s changes must be made on the server thread.** `ensureFaction`, `addMember`,
  `claim` and `unclaim` now throw `IllegalStateException` from any other thread instead of risking
  a corrupted faction store. Wrap a call from elsewhere in `server.execute(...)`.

### Performance

- **Claiming no longer redraws the JourneyMap layer once per chunk.** Every claim rebuilt every
  faction's territory for every player online, so claiming land a chunk at a time — by hand, by
  autoclaim or by another mod — could stall the server. The map now redraws at most once a second.
- **Looking up a player's faction, and a faction's claim count, is one lookup** rather than a walk
  of every member or every claim. Both are asked on every protected block break and every claim.
- **Checking a standard never loads a chunk.** Another mod asking about a block in unloaded land
  could load it on the server thread.

## 1.12.0 — 2026-10-29

### Added

- **`FactionsApi` can list territory for a map.** `factions`, `claimsIn` (every claim in a
  dimension, grouped by faction, in one pass), `tagOf`, `isPeaceful` and `colourOf`. SableCraft
  Diorama uses them to draw every faction's land on its web map, in banner colours. They expose
  only what the JourneyMap layer already shows every player — never a faction's home or where
  its standard stands.

## 1.11.0 — 2026-10-20

### Added

- **A server-run faction can form the alliance itself.** Add `auto` to a reputation link —
  `"Camp Okafor|camp|80|40|auto"` — and nobody has to offer. The alliance forms on both sides the
  moment a faction's leader is trusted, whether by turning in a quest, founding a faction, or the
  server starting. It comes down on both sides when that trust is lost, and re-forms by itself if
  it is earned back. While a link is `auto`, `/f neutral` towards that faction is refused with the
  reason. Links without `auto` still wait to be asked.
- **Reputation alliances are announced on screen**, not only in chat: "Camp Okafor trusts you —
  its doors, chests and stores are yours to use now", and a quieter one when the trust is
  withdrawn. Both are in `messages.yml`.
- **Allies can pick your crops with a right-click.** With a harvest mod such as RightClickHarvest,
  an ally could open your chests but was refused at the wheat, because the harvest arrives as a
  block break and allies do not build. A break counts as a harvest when it comes from a right-click
  and the block is in the new `factions:harvestable` tag (crops, nether wart, cocoa, sugar cane,
  cactus; a pack can add to it). The replant counts too. That is all an ally may break, so they
  still cannot dig a crop up or touch anything else. On by default;
  `alliesMayHarvest = false` turns it off.

### Fixed

These all needed a second world opened in the same game. In singleplayer that means quitting to
the title screen and opening another world without restarting.

- **The server could crash if you quit while carrying a captured standard.** The red carrier glow
  remembered who it had marked across worlds. In the next world it tried to take the player off a
  team they were not on, and the server tick threw. Carriers are now taken off the team when they
  log out and when the server stops, and only ever from the team they are actually on.
- **JourneyMap pushed everything twice in the second world, and three times in the third.** Its
  standards could also land with no folder. The map plugin now adds its listeners once per game and
  starts each world with fresh waypoint groups.
- **Claim mode on the JourneyMap screen stayed on into the next world**, where right-clicking to pan
  would claim or unclaim. It now switches off when you disconnect.
- **The faction panel briefly showed the previous world's faction.** It now says it is asking the
  server.
- The PvP rule was registered once more for every world. Its answer never changed, but it was
  worked out once per extra copy.

Requires Standards 1.11.2, released alongside.

## 1.10.0 — 2026-10-15

### Added

- **`FactionsApi.unclaim`**, the other half of `claim`: a pack can give back ground it claimed for
  an NPC faction — a vault entrance opened when a quest starts. It releases only land the named
  faction holds, refunds nothing, says nothing, and leaves the chunk under that faction's own
  standard alone, as `/f unclaim` does.

Requires Standards 1.11.1, released alongside.

## 1.9.2 — 2026-10-08

### Fixed

- **Under a shader pack, claim borders lost their tinted floor and wall panels** — only the edge
  lines were left. Iris had no program for the kind of surface they are drawn with, so they never
  reached the screen. Factions now tells Iris which of the pack's programs to draw them with, when
  Iris is installed; nothing changes without it. `shaderFillProgram` in `factions-client.toml`
  picks the program, or `"off"`. Tested with Complementary Unbound.

### Changed

- **Minecraft 26.3 now needs NeoForge 26.3.0.58-beta or later**, as Standards 1.10.2 does. Your
  existing `factions-common.toml` is still the file it reads.

Requires Standards 1.10.2, released alongside.

## 1.9.1 — 2026-10-01

### Fixed

- **Every Factions button on the inventory bar was labelled "Action …"** — "Action home",
  "Action panel" — because the bar shows the last part of each button's message key. They read
  "Faction home", "Claim chunk", "Autoclaim", "Faction panel" and "Faction map" now. A server that
  customised those five strings in `messages.yml` should copy them to the new keys,
  `msg.factions.action.*`.
- **Minecraft 26.3 only: NeoForge 26.3.0.37-beta and later are refused with a clear message**
  rather than a crash, for the same reason as Standards 1.10.1.

Requires Standards 1.10.1, released alongside.

## 1.9.0 — 2026-09-29

### Added

- **`FactionsApi` can answer questions as well as act**: `factionOf`, `ownerOf`, `nameOf`,
  `hasHome`, `hasStandard` (your own flag, planted), `claimCount` and `alliesOf` (mutual only). All
  read-only and cheap enough to poll, for a quest that waits on a player founding a faction,
  claiming land or setting a home.

## 1.8.0 — 2026-09-29

### Added

- **Factions that answer alliances by reputation.** `[reputation] links`, empty by default, takes
  entries like `"Camp Okafor|camp|80|40"`. Offer that faction an alliance and it offers back by
  itself once your *leader* holds 80 in the Standards reputation standing `camp`; below that you are
  told where you stand and the offer waits, completing by itself when the trust is earned. Fall
  below 40 and it withdraws, and between the two nothing changes, so a leader sitting on a line does
  not flicker in and out. Made for NPC-run factions whose leader never logs in; make them peaceful
  too.
- **`#factions:public_interact`**, a block tag anybody may right-click in anybody's land. It ships
  **empty**, so no server's protection changes. A modpack adds `#minecraft:fence_gates` to let
  visitors walk through a camp while its iron doors stay members-and-allies only.
- **`com.sablednah.factions.api.FactionsApi`**, for another mod to create a faction and claim its
  land in code: `ensureFaction` finds before it creates, so it is safe on every start, and `claim`
  refuses a chunk somebody else holds rather than taking it.

## 1.7.0 — 2026-09-18

### Fixed

- **Faction territory was missing from JourneyMap after every client restart**, and came back only
  if you toggled the layer off and on. The server pushes overlays when a player logs in, which on a
  cold start is before JourneyMap has begun drawing — so they were sent and silently dropped. The
  map now says when it is ready and asks for the picture then.
- **Claiming and unclaiming from the map were reversed on 26.3**, because JourneyMap hands over the
  raw platform mouse button and 26.3's move from GLFW to SDL renumbered them.
- **A standard kept its plain banner name until it was broken and replanted.** `/f standard` set the
  name on the component map but never on the block entity's own field, so the block still read
  "Black Banner" — visible in Jade, and invisible to the block-level identity check that is meant to
  recognise a flag by what it is rather than by what has been recorded about it.
- **The no-faction panel's text ran past its right border.** It was split into fixed lines by hand
  and never measured against the pane; the font wraps it now, so a resource pack or a translation
  cannot break it again.
- **Minecraft 26.3 support**, and the JourneyMap API pinned per line.

### Added

- **`/f map refresh`** — sends your map the current territory again. The map runs it for you when it
  starts drawing; it is silent on purpose, because it happens on every world load.

## 1.6.0 — 2026-09-13

### Added

- **Faction territory on JourneyMap.** Every faction's claims as a filled region in its banner
  colour, bordered by *relation* — white your own, green an ally, red an enemy, grey the rest — with
  the faction's land, members and power on hover, and own-and-allied standards pinned in their own
  waypoint folder. A toolbar button turns the layer off; with permission to claim, a second one
  turns on **claim mode**, where left-click claims a chunk and right-click releases it.

  Every click runs the ordinary command — `/f claim <x> <z>` — so the map can do nothing a player at
  a keyboard could not, and an enemy's standard is never pinned. `/f map layer on|off` is the same
  switch as the button, because the territory is drawn by the *server*. Factions still draws no map
  of its own; this is JourneyMap's, decorated, and with JourneyMap absent none of it loads.

  Three things only a real map could have caught, all of them silent: the layer button flipped its
  own label while the server went on drawing; standard pins multiplied, because each push mints a
  new id and nothing took the old one down; and the waypoint folder was created empty, because the
  API's own `addWaypoint` is client-only and fails by exception on a dedicated server.

- **`/f panel` — the faction at a glance**, and a real screen for it on a modded client: power,
  land against entitlement, bank, standard, raid record, relations, and the member list with
  promote/demote/kick.

  **The command is the interface and the screen is the surface.** `/f panel` prints the same facts
  as text for anybody who cannot draw them — so the two paths are the *same command*, differing only
  in whether the client was listening for a richer answer. There is no serverbound payload and no
  second code path: every button on the panel sends a command too, so the rank checks that already
  guard `/f kick` apply unchanged.

  Promote, demote and kick are drawn only for a leader or officer. A button that always answers
  "you may not" teaches a player to ignore buttons.

- **Five buttons on Standards' action bar**: faction home, claim, auto-claim and the map. Auto-claim
  is a *state* rather than an act, so the bar lights it while it is running — which is the whole
  reason it is worth a button rather than a command you have to remember you left on.

  Each is offered only when it would do something: home appears only with a home set, and the rest
  only to somebody in a faction. A bar full of buttons that can only answer "you are not in a
  faction" is worse than a bar with nothing on it.

  Registered through Standards' public seam from this repository, which is the only real evidence
  that seam works for somebody who did not write it. Guarded against a Standards too old to have it,
  so losing four buttons cannot cost anyone the mod.

- **Solid borders on a modded client.** With Factions installed client-side, the particle border
  is replaced by translucent walls standing on the ground in your relation's colour, and the ground
  under you tinted to match — readable at a glance from a hilltop, where particles are a dotted
  line. **It shows exactly what the particles show**: which chunks are claimed and what each owner
  is to you. A vanilla client is not missing a fact, only a nicer surface for the same one.

  On the **`'` key** by default. `factions-client.toml` holds two dials — walls (`radiusChunks`,
  default 8) and tinted ground (`floorRadiusChunks`, default 2) — because only the machine drawing
  them knows what it can afford: measured from 100fps on a desktop GPU, 8 and 2 cost under ten
  frames and 4 of ground drops it to 70. The client asks, and the server caps it at
  `borders.maxRadiusChunks`.

  `/f borders radius <chunks>` is the same request as a command, so a typist widens their particles
  by exactly as much. `/f border` is accepted as well as `/f borders`.

- **Your own standard pins the chunk it stands in.** Nobody can take it — not an enemy at any
  overreach, in any raid — and `/f unclaim` and `/f unclaimall` leave it alone. Take the flag down
  and the ground is ordinary again. A standard now designates a **core chunk**: a second reason to
  plant one, and something a faction cannot lose by accident, including to its own officers.

  A **captured** flag pins nothing, or stealing a flag would hand the thief an unlosable chunk
  wherever they planted it. A trophy falls with the land: unclaim or lose the chunk it stands in and
  it is taken down. Enforced where land changes hands, so every route inherits it. Found as a bug —
  unclaiming the chunk under your own flag left it standing and still counted — and the owner chose
  the better repair. See `POWER.md`.

- **The map says why a click was refused.** In claim mode a refused chunk did the right thing and
  looked like a broken button: the reason went to chat, behind the fullscreen map. The server's own
  reply is now shown on the map for a few seconds — the same sentence, word for word, that a typist
  gets in chat, and no new packet to carry it.

### Changed

- **Requires Standards 1.8.0 or newer**, on every Minecraft line.
- There was no 1.5.0 release. That number was spent while the panel seam waited on Standards, so
  this release carries everything since 1.4.0.

### Fixed

- **26.2's mod list shows a row icon.** 26.2 draws a small icon beside the name and a separate
  banner above the description; the mod shipped one image for both.

## 1.4.0 — 2026-09-06

### Added

- **`/f map item terrain` — claims washed over the real landscape.** Rivers, forest and coastline
  underneath the colours, so you can see where a border actually falls rather than which abstract
  square it is in.

  **Close in on purpose, and it is a constraint rather than a preference.** The existing atlas is
  one chunk per pixel and therefore spans 16,384 chunks; it can be complete because claims come from
  the store whether or not the world is loaded. Terrain does not, and drawing it at that size would
  mean *generating* sixteen thousand chunks — a server stall, a lot of disk, and a free map of
  country nobody has walked. So the survey is 256 blocks across, reads only chunks already in
  memory, and falls back to flat claim colour where the world is not loaded.

  A map pixel is an index into 64 colours by four brightnesses rather than an RGB value, so there is
  no transparency to be had: the wash is mixed in software and snapped to the nearest colour the
  palette can say. Relief shading is vanilla's own north-slope comparison, without which the ground
  reads as flat blobs; borders are drawn as *more tint* rather than more brightness, which would
  fight that shading.

  The existing `/f map item` is untouched — its completeness is the whole point of it.

## 1.3.0 — 2026-09-04

### Added

- **`/f raid <faction>` — a declared, announced, time-boxed attack.** Being at war is a standing
  relation; a raid is an *event*. It is announced to the whole server, both sides glow by side, and
  it ends in a way somebody won: their **standard taken and planted on your own land** (attackers
  win), **ground taken from a faction flying no standard** (attackers win), **every attacker dead
  or gone** (defenders win), or the **timer expiring** (defenders held). The clock is a backstop,
  not the mechanism — a raid that could only end on a timer is one nobody can win.

  **Taking the flag is not the win; carrying it home is.** Two earlier versions got this wrong in
  opposite directions and both were found by playing it: asking whether the attackers *flew* the
  captured flag was unreachable while a faction could fly only one, and ending the raid the instant
  the flag fell deleted the walk home, which is where the drama actually lives. Taking it now leaves
  the raid running, so attackers can go for land as well, and the trophy is carried through the
  people whose flag it is.

  **Against a faction that flies no standard, taking ground is the win.** That case was literally
  unwinnable before — no sequence of moves completed it — and with the one-claim-per-raid limit it
  costs them exactly one chunk. It switches off the moment they raise a flag, checked every tick, so
  a standard planted mid-raid becomes the objective.

  **It cannot be declined, and does not need to be.** A raid requires **defenders online** to
  declare. A decline would have been the wrong tool for the problem it was meant to solve: the
  faction that most needs protecting is the one with nobody online, and they are not there to
  decline. So nobody is raided in their sleep, and a raid is always a fight.

  A cooldown runs per attacker–target **pair**, so a busy server is not frozen while "raid the same
  victim every ten minutes" stops being a strategy. A raid **never survives a restart** — it is a
  fight between people who are present, and one that outlived a server bounce could expire with
  nobody online to defend it.

  `/f raids` lists what is running. The design and its reasoning are in `POWER.md` §5, which had
  been an open question list since 1.1.0.

- **A faction may fly several standards** — its own, plus every trophy it has taken. Previously the
  store keyed one flag per faction, which was structural rather than a rule, and it is what made a
  raid's original win condition unreachable: an established faction already flying its own flag
  could never plant a captured one.

  **The power bonus stays flat however many you hold** — `regenWithCapturedStandard` rewards having
  taken a flag, not having taken six. What a stack buys instead is **ablative armour for the bonus**:
  an enemy has to come and take every one before your regen drops. Nothing implements that; it falls
  out of the flat rule.

  The sky rule is now **per flag**, so roofing one trophy over stops that one earning and leaves the
  rest alone. `/f standard` lists them with where each stands and whether it is uncovered — an
  address for each, because every one is somewhere an enemy can walk to.

- **A superseded standard is stripped of its name when somebody tries to plant it.** Take a
  faction's flag, sit on it, and let them raise a replacement: the one in your chest is now an
  ordinary banner with delusions. It was already *inert* — the duplicate rule refused it — but it
  went on calling itself their standard, so its holder had no way to learn it was worthless except
  by carting it somewhere else and trying again.

  Only the name comes off; the colour and pattern they designed stay exactly as they are. A
  de-flagging, not a confiscation.

- **Raid records, and `/f raids top`.** Every finished raid is tallied to both sides, and
  `/f who` carries a faction's record once it has been in one.

  A **disbanded** faction keeps its place, marked `(disbanded)` and wearing the name it last had.
  Deleting the row was the obvious thing and it was wrong twice over: everybody else's wins against
  them still count — erasing those would make disbanding the cheapest grief in the mod — so a
  deleted row leaves a board that visibly does not add up, and on a small server you can see there
  was a raid with no trace of who it was against.

  **Four counters rather than won and lost**, because which *end* a faction wins at is the
  interesting part: a great raider who cannot hold their own ground reads very differently from a
  fortress nobody can crack, and a single win column hides the difference. The board shows `taken`
  (won attacking) and `held` (won defending) beside the headline. A faction that has never been in
  a raid is absent from it rather than sitting at the bottom on nought — a leaderboard of everybody
  is just a list.

- **Faction names with spaces are addressable at last.** `/f who Lantern Vale`, `/f raid
  Lantern Vale` and the rest took `word()`, which accepts letters, digits and `_.+-` and nothing
  else — so such a faction was not refused, it was **unparseable**, answering "Expected whitespace
  to end one argument". The fourth time that trap has cost a feature across these two mods.

  Terminal name arguments are greedy now. `/f money pay` cannot be, since an amount follows it, so
  it takes `"Lantern Vale"` in quotes and the tab-complete supplies them. `create` and `rename`
  gained the rules `word()` had been silently enforcing: 24 characters, no colour codes, no double
  or trailing spaces, at least one letter or digit.

- **A faction in two raids at once now sees the one ending soonest.** It can happen easily —
  attacking one target while somebody else attacks you — and there is a single action bar and a
  single glow colour between them. The old code took whichever raid the map yielded first, so the
  second one's clock never appeared and nothing said it existed.

- **A ticking countdown on the action bar while a raid runs**, for everybody in it. The action bar
  rather than chat, for the reason Standards' teleport warmup uses it: chat would bury the fight
  under two hundred identical lines.

  It tightens as it goes — `4m 12s`, then `45s`, then a bare `9` in the last ten, red under thirty —
  because a countdown that reads the same at four minutes and four seconds has told you nothing
  about which one you are in. **Both sides see it**: a defender knowing how long they must hold is
  exactly as useful as an attacker knowing how long they have to win. `raidCountdown` turns it off.

- **`/f fixture standards`** — plants a real, stealable flag for every seeded neighbour, on their
  own claimed land, through the ordinary designation path. Behind the same `debug.fixtures` flag as
  the rest, and off on a live server.

  It exists because the flat-bonus rule **cannot be tested by two people**: proving that three
  trophies pay the same as one needs three factions to take flags from. The fixtures were already
  real factions with real claims; this gives them something worth raiding.

- **`raidGatesOverclaim`** — optionally, land only changes hands during a declared raid.
  **Off by default**, so no existing server's game changes on update. On, overclaiming becomes an
  event with a beginning and an end.

### Changed

- **Border particles are drawn on the boundary itself**, at the corners of the block grid, rather
  than centred inside the outermost block. Centred in a block, the display answered "which block is
  the edge one" when the question you actually have is "which side of the line am I on" — and you
  ended up counting blocks to work it out.

### Fixed

- **A raid ending crashed the server.** Clearing the side glow removed the player from *both* the
  attacker and defender teams, and removing somebody from a team they are not on throws — which
  killed the tick and took the server with it. Only the team they are actually on is touched now.

  It also left the JVM alive holding LuckPerms' database, so the *next* server found it locked,
  LuckPerms denied every permission, and every gated command silently vanished. Worth knowing as a
  chain: a crash here looks like broken permissions two restarts later.

- **A raid could not be won.** The objective asked whether the attackers were *flying* the
  defenders' standard as a trophy — which reads naturally and is unreachable, because a faction may
  fly exactly one standard and every established faction already flies its own. Taking the flag
  left the raid running until it expired as "held".

  The objective is now that their standard **falls**, which is the moment the defenders actually
  lose something and is true however the attacker got there. Carrying it home stays worth doing —
  it is the trophy and the power bonus — so the journey home is still dangerous without being what
  ends the fight. Whether they were flying one is recorded at declaration, or a faction with no
  standard would lose the instant it was raided.

- **A border between two claims was drawn twice, in two colours.** The comment claimed every
  boundary belonged to exactly one chunk; the code had both neighbours drawing the shared line, so
  your colour and theirs fought over the same particles. Each boundary is now drawn once — and
  because one chunk knows both sides, a shared line **alternates the two colours** and swaps each
  pulse, so it shimmers between them instead of one winning.

## 1.2.0

**Requires Standards 1.4.0.** The two are built together and released together; a new Factions
beside an old Standards starts and *then* misbehaves somewhere unrelated.

### Added

- **`/f bypass` — staff editing claimed land, as a state you enter rather than a permission you
  carry.** Until now `FactionProtection` never consulted operator status at all, so a moderator
  undoing a grief inside a claim had to join the faction or unclaim the land.

  The obvious fix — "if they are an op, let them build" — is the wrong one, and not for security
  reasons. It is wrong because of **attention**. An always-on override means every operator spends
  every session able to break somebody's base by accident, with nothing to say whose land they are
  stood on, and the result looks exactly like a grief to the faction that finds it.

  So: `/f bypass on`, do the job, `/f bypass off`. **It drops when you log out** — the one piece of
  state in either mod designed to be lost. Standards' switches persist because forgetting you can
  fly is harmless; forgetting you can edit everybody's land is not. Come back tomorrow and you have
  to decide again. That decision is the feature.

  Takes `on`/`off`/`toggle` like every switch in Standards, so a macro or command block can turn it
  *off* reliably instead of guessing at a toggle. Every use is logged: the person asking about an
  override afterwards is never the person who used it.

- **`factions.bypass`** — the first permission node this mod has ever declared, so a moderator can
  be trusted with the override without being made an operator and handed `/stop` alongside it.
  Defaults to operators, so a server that configures nothing behaves as before.

- **[`NODES.md`](NODES.md)** — the whole access model in one page: the node, the rank matrix, and
  why almost nothing here is a permission. Rank inside a faction is *game state* — you become an
  officer by being promoted, and a permissions mod should no more grant that than it should grant
  "has a faction".

## 1.1.1

### Added

- **Minecraft 26.1.2 and 26.2**, on their own branches, matching Standards. Both mixin-free halves
  of the port came out cheaper than expected; `../SableCraft-Standards/CROSS-VERSION.md` records
  what each drop moved.

- **A saved-data migration for 26.1 and later**, and a **line in the log saying what came off
  disk** — `Factions: loaded 2 faction(s) holding 18 claim(s).`

  26.1 renamed `factions.dat` to `factions/data.dat` *and* moved per-dimension data out of the world
  root into `world/dimensions/minecraft/overworld/data/`. A migration that fixed only the filename
  wrote a byte-perfect copy into the world-global folder — beside the scoreboard and the weather,
  where nothing reads it — and logged success. Every faction, claim, power value and captured
  standard would have been silently gone, because a missing saved-data file is not an error, it is
  a new world.

  The boot line is the guard against that happening again: an empty store looks exactly like a
  server nobody has played on yet.

### Fixed

- **Factions declared no NeoForge requirement at all.** The dependency reused
  `loader_version_range` — `[1,)`, the FML *loader spec*, which says nothing about NeoForge — and
  only the hard dependency on Standards was covering for it. It now declares a real floor per
  Minecraft line.

### Docs

- **`POWER.md` said "designed, not built" for four days after power shipped** and was being played.
  Power, the four land-control modes, the faction bank and the capturable standard all went out in
  1.1.0; only `/f raid` is still unbuilt. A doc that undersells is never contradicted by a failure,
  which is why it survived so long.

## 1.1.0

**Power, and the standard.** Land stops being a purchase and becomes a position you hold.

Requires [SableCraft Standards](https://github.com/Sablednah/SableCraft-Standards) **1.1.1+**.

### Power

- **Four modes** — `fixed`, `pvp`, `pve`, `both` — differing only in what counts as *losing*.
  `fixed` is the default and is today's behaviour exactly, so upgrading rearranges nothing.

  **`pve` is the one nothing else offers**: your territory shrinks when the *world* beats you,
  which is the actual fiction of a survival or apocalypse server.

- **Fixed is the ceiling; power is the erosion.** `chunksPerMember` still decides what a faction is
  entitled to, and power decides how much of that it is currently holding. Power can only ever take
  entitlement *away* — never grant more than the fixed rule would. So turning it on redistributes
  nobody's land, and **farming power cannot inflate holdings**, because the ceiling is membership.
  That kills the mob-grinder exploit without a special case to maintain.

- **Environmental deaths never cost power.** Falling in your own lava is not a raid: nobody decided
  it and nobody gains from it. The original charged for it deliberately and was wrong. Attribution
  comes from Standards' combat API, so arrows and pets resolve to the person behind them.

- **Experience restores it.** A mob's XP drop is already Minecraft's own opinion of how hard it was
  to kill — maintained by Mojang, extended free by every mod on the server — so a ZombieMod tank
  outweighs a walker with no registry of mob ids to keep and nothing to be wrong about the day a
  modpack adds a boss. Read from the drop, never from your balance, or smelting is a land claim.

- **Overclaiming**, which is the entire point: build power without it and you have built a claim
  limit with extra steps. A declared enemy may take the difference from a faction holding more land
  than its power covers — **at their border**, so a raid eats inward rather than reaching past a
  wall for the vault chunk, and each chunk taken reduces the overreach by one. The attacker is
  rewarded for *noticing*, not for attacking.

- **Nobody finds out by walking home.** The victim is told the moment land changes hands, and
  `/f status` carries the exposure line: *"you hold 22 chunks on an entitlement of 18 — 4 can be
  taken."* A raid you did not know was possible is indistinguishable from a bug.

- `/f power [player]`, and regen rate with your standard's state everywhere it is relevant.

### The standard

A banner your faction designed, planted on its own land, that an enemy can come and take.

- **Its colour and pattern are your identity** — a faction personalised by an object it made rather
  than a setting it typed — and its name is printed in that colour wherever identity appears. The
  map and borders stay relation-coloured, because nothing should make an enemy's land look friendly.

- **It must see the sky**, re-checked continuously. That single rule is the whole game: enemies
  cannot break your blocks or open your doors, so the only way anyone reaches your flag is a path
  you left. Roof it over and it stops earning; uncover it and it resumes.

- **Flying one is the difference between recovering at full speed and recovering slowly** — a reason
  to have one and a reason to take somebody else's, which is the same number from two sides.
  Breaking a standard is the one deliberate hole in claim protection.

- **Carrying it home is the dangerous part.** A flag in your hands is a flag you are holding instead
  of a sword; you glow red through walls, and its owner is told where you are standing. Put it in a
  chest and you stop being a target — and stop denying them anything.

- **Identified by faction id in the item's custom data**, not by its name, because a name is
  something anybody can type into an anvil. Duplicates are inert rather than policed.

### Also

- **PvP rules moved onto Standards' harm seam**, so a hostile *skill* is refused for the same
  reasons a sword is. Before this, a faction that had declared itself peaceful was peaceful against
  arrows and defenceless against spells.
- **Allies were never actually protected.** peaceful, same-faction and pvp-off were checked; ally
  was simply missing. `pvp.betweenAllies`, off by default.
- **`griefAllowed`** — mobs may not chew through claimed land, answered here so a war zone letting
  mobs grief while a home claim does not stays this mod's decision.
- **Three worked config profiles** in [`CURSEFORGE-CONFIGURATION.md`](CURSEFORGE-CONFIGURATION.md):
  peaceful, cosy PvE, and war.
- A **42-check self-test** over the arithmetic that decides who owns what.

### Known

`/f raid` — declared attacks with glow by side, and optionally gating overclaiming behind a raid —
is designed in [`POWER.md`](POWER.md) and not built.

## 1.0.0 — first release

Factions for NeoForge 1.21.11. Land you claim, allegiances you declare, and the people you hold it
with. **Everything works on an unmodded client** — no client mod, no resource pack, nothing for
players to install.

Built on [SableCraft Standards](https://github.com/Sablednah/SableCraft-Standards), which is a hard
dependency and deliberately so: the groups seam, the claims seam, the message catalogue, the safe
landing, the teleport warmups, the chat router and the economy facade are all borrowed rather than
reimplemented. Standards owns the meeting points; this mod is the first real thing on the other side
of four of them.

### Land

- **`/f claim`, `/f unclaim`, `/f unclaimall`.** Chunk claims, capped per member so recruiting has a
  point beyond the numbers and one person cannot fence off a continent. Claims must touch land you
  already hold (`mustBeConnected`), so territory is a shape you can see the edge of.
- **`/f autoclaim` — walking is the claim.** The feature is knowing when to stop: running out of
  land switches it off rather than repeating itself every sixteen blocks, walking through somebody
  else's territory says nothing at all because that is a journey and not a failed claim, and a
  standing reason is given once.
- **Borders drawn where they are borders.** Only sides where ownership actually changes, so interior
  lines vanish and what is left is the outline of the territory rather than a grid telling you where
  chunks are. **They stand on the ground**, not at your feet, because a border you cannot see while
  walking over it is the one case that mattered.
- **`/f map`** in chat, and **`/f map item`** — a real vanilla `filled_map` painted server-side. At
  maximum scale a map pixel covers exactly one chunk, which is an accident nobody designed and
  precisely the shape a claims map wants. `/f map item <zoom>` trades coverage for detail; the edge
  test is per pixel, so the outline stays one pixel wide at every zoom.

### Protection

- **Right-clicking a block in somebody's claim does nothing.** Not a list of protected materials — a
  list is something somebody maintains and every modded block is missing from it. Item frames,
  armour stands and paintings are covered separately, since none of them are blocks.
- **Pressure plates still work**, deliberately. A landowner who wants visitors puts a plate outside
  the door; protection you can open a hole in beats protection you have to switch off.
- **Explosions stop at the fence**, filtered per block rather than cancelled, so a creeper on the
  wilderness side craters the wilderness and leaves the wall standing. Players still take the
  damage. `blockTnt` is separate, because on a PvP server TNT *is* the siege tool.
- **Allies may interact and may not build**, on purpose. An ally who cannot open your gate stands
  outside it; an ally who can take your walls down is a demolition permit issued for a diplomatic
  position that changes next week.
- **A refusal says no where the no happened** — red dust at the exact face clicked, a low thud, and
  a correction for whatever the client had already drawn.

### People

- **`/f create`, `/f invite`, `/f join`, `/f kick`, `/f promote`, `/f demote`, `/f leave`,
  `/f disband`.** A leader cannot walk away from a faction that still has people in it.
- **`/f request`, `/f requests`, `/f accept`, `/f decline`** — the invitation the other way round,
  for the player who does not know anybody yet, which is exactly who the invite flow cannot help.
  Shown only to whoever can answer it.
- **Faction and ally chat** — `/f chat`, `/f c`, `/f ca`, `/f chatspy`. Through Standards' chat
  router rather than a private listener, so a muted player cannot switch channel and talk.

### Diplomacy

- **Allies agree; enemies do not.** An alliance needs both declarations, a war needs one. You cannot
  conscript a friend and you cannot decline to be somebody's target.
- **`/f peaceful`** — cannot declare, cannot be declared upon.
- **`/f status`** answers what nothing else will: an offered alliance is announced once and never
  mentioned again, and being declared upon is something you otherwise discover by being killed.
  Everything is split by direction, because an offer *to* you is your move and an offer *from* you
  is a wait. Somebody with no faction gets a status too — their invitations and their pending
  requests, the two lists that are otherwise invisible.

### Money

- **A faction bank** — `/f money`, with deposits ungated and withdrawals officer-gated, because a
  member funding the next claim should never need permission to give money away.
- **Faction-to-faction payment with a reason**, which is how tribute and ransom get paid.
- **Claims can cost money**, at a rising price, refunded at the position the chunk occupied rather
  than today's price. Off by default.

### For server owners

- Every behaviour above is a config value, and the comments say *why* rather than *what*.
- **`/f fixture`** invents neighbours to have relations with, because two people cannot test a
  relation system. Off unless asked for.
- Strings live in Standards' `messages.yml` — one file for the whole server, one set of colour
  rules, one merge-on-upgrade behaviour.

### Known

- **Power is designed and not built.** See [`POWER.md`](POWER.md), which specifies it in full along
  with the faction standard, the four land-control modes and where the numbers come from.
- Claim refunds are priced by position rather than by receipt, so enabling claim costs on an
  established world lets existing landholders cash out once. Set them on a fresh world.
