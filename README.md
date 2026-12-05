# Escape Room Adventure

## Team Information

### Team Members

- Zhiyu Li
- Wenqi Luo
- Yue Pan
- Jan Fung
- Bohan Zhang

---

## Project Description

### Domain

Escape Room Adventure is a Java 11 text-based escape room game with a Java Swing GUI. Players choose a JSON story template, read room and object descriptions, select object actions, automatically obtain items when they appear, and answer questions.

The domain follows the team's hand-drawn structure: `Game` owns its `Inventory` and rooms; each `Room` owns its `Interactable` objects, an `ItemLock`, and an independent `TriviaLock`. `Interactable` owns its `Action` objects and has no lock field or lock relationship. `ItemLock` and `TriviaLock` inherit the common identity, description, success text, and unlocked state from `Lock`.

`ItemLock.requiredItemIds: Set<String>` identifies every item needed to open the room's door. An unlock attempt checks whether the actual inventory contains all those exact IDs. A successful attempt unlocks the door and leaves every item in the inventory. Moving from a room requires both the door unlocked and the room's mandatory exit Trivia passed. These two goals can be completed in either order.

### Puzzle Types

| Puzzle Type | Domain behavior | Example |
|-------------|-----------------|---------|
| Object interaction | An `Action` checks conditions and an optional held tool, then changes object state and makes its configured `appearingItemIds` enter the inventory automatically. | Open a drawer and read “Obtained: Laboratory access card.” |
| Item-based door | The room's `ItemLock` checks all configured item IDs against the inventory. | Hold both `lab-access-card` and `lab-security-badge` to unlock the door. |
| Room question | The room's `TriviaLock` checks a retained template-authored or API-provided `Trivia`. | Answer the exit question before or after opening the door. |

`Action.appearingItemIds: Set<String>` names existing items configured to the action's room. After validating the entire command, `Game` applies the action and moves each newly appearing item from that room into the inventory as one atomic operation. Items already held are skipped by ID. Newly obtained item names are appended to the result text, and all item use leaves held items available.

Items configured as initially visible are obtained automatically when their room is first entered, before the first view of that room is presented. This also applies to the starting room. Visible items in rooms not yet entered remain in those rooms until entry.

### Player Interface and Session State

`GameView` uses a `JTextArea` for story text, room/object descriptions, action results, and newly obtained item names; a `JPanel` of option buttons for object actions, door-unlock attempts, Trivia, movement, and save/load; and a `JTextField` for answers. Actions, held tools and locks use stable IDs. One movement button calls `GameController.move()` without an ID; it displays Next room or Escape according to the current room. The answer field supplies a code or answer for the selected question rather than parsing general commands.

The active `Game` keeps every room's object/action state, item locations, inventory, both locks, retained questions, generated values, and escape status. Each item exists exactly once, either in a room or in the inventory. New sessions generate configured values once; save/load preserves those values and the original questions.

Every gameplay command outcome follows interactor → assembler → presenter → view model on the Swing EDT → view render, including errors and unchanged results. The inventory and `canMove` are refreshed immediately after automatic acquisition or completion of the last room gate. The existing output `message` carries only that command's result text and newly obtained names; saving, loading, Trivia, and refreshes do not announce held items again. Read-aloud uses its own controller, output boundary, presenter, and view model.

### Example Playthrough

1. In the Staff Lounge, select an object to see its actions. Lift the sofa in the dark, return to the room, and try the lamp. With the lamp on, lifting the sofa reveals a brass key with a four-digit tag. The window and cushions can also be explored.
2. Use the key and its tag code to leave. In the Map Room, select the key as the tool for the map cabinet. It holds a transit card. Smooth the wall map to read the line name for the intercom.
3. On the Departure Platform, insert the transit card into the ticket press before pulling the handle. Use the resulting token and stamped word at the final gate, then choose **Escape**.

**Implementation status:** The Swing application includes two selectable versions of the three-room laboratory story: **Abandoned Laboratory**, with authored exit questions, and **Abandoned Laboratory — Trivia Edition**, with an online computing question at the final exit. Players can browse stories and resume their current game, explore objects, collect and use items, unlock doors, answer questions, and escape. Use **Save** during a game to write progress to `data/savegame.json`, and **Load** from the menu or during play to restore it. Selected text in the main game text area can also be read aloud; this feature requires a Voice RSS API key configured through `VOICERSS_API_KEY` and an available audio device.

**Implemented features:**

- Two selectable JSON story templates sharing a three-room escape route, with authored or online exit questions.
- Story browsing with a way to resume the current session.
- Text descriptions, option buttons, and answer entry through Swing.
- Stateful object actions, optional held-tool requirements, and automatic acquisition of appearing items.
- Automatic acquisition of initially visible items on first room entry, with names shown in the command result.
- Door unlocking based on possession of every configured item ID, with items retained.
- Independent door-unlock and exit-Trivia requirements, both checked on every departure.
- Session-consistent generated values and retained template/API questions.
- Manual JSON saving and validated loading of the complete world.
- Selected-text read-aloud with stop controls and speech-service error feedback.
- SOLID responsibilities and Clean Architecture boundaries between entities, use cases, adapters, and Swing.

---

## User Stories

The current application supports **eight player-facing user stories**. These describe player goals; the two selectable game stories are content choices within User Story 1.

### User Story 1: Choose a Story and Start Playing

**As a player, I want to browse the available stories and start the one I choose so that I can play an escape adventure that interests me.**

**Acceptance criteria:**

1. I can browse story titles and read the selected story's background before starting it.
2. The bundled choices are **Abandoned Laboratory** and **Abandoned Laboratory — Trivia Edition**. Both follow the same three-room route; the Trivia Edition uses an online question at the final exit.
3. Starting a story creates fresh progress in its starting room and replaces the previous session only after setup succeeds. A setup failure shows feedback and preserves any current game.
4. Browsing stories during a game preserves my progress. **Resume game** returns me to that session without restarting it or requiring a save/load.

### User Story 2: Explore Objects and Use Tools

**As a player, I want to inspect room objects, choose their actions, and use tools I hold so that I can discover clues and solve the room's puzzles.**

**Acceptance criteria:**

1. I can read the current room and object descriptions, select an object to see its actions, and return to the room's object list.
2. Successful actions show their result and update affected object descriptions and available actions.
3. For an action requiring a tool, I can select an item from my inventory. The action succeeds only with the required tool and puzzle conditions; an invalid attempt shows feedback without partially changing my progress.
4. A one-time action cannot be completed again. Repeatable actions remain usable when their conditions are satisfied, and using a tool keeps it in my inventory.

### User Story 3: Collect Items and Track My Inventory

**As a player, I want discovered items to enter my inventory automatically and remain visible there so that I know which items I can use to progress.**

**Acceptance criteria:**

1. Items that are initially visible are collected when I first enter their room, including the starting room. Items in rooms I have not reached are not collected early.
2. When a successful object action reveals an item, it enters my inventory without a separate pickup command.
3. The inventory immediately shows the names of held items, and the action or room-entry result names only newly obtained items.
4. Repeating an action never duplicates an item or repeats its acquisition notice. Held items remain available as I move through the story.

### User Story 4: Unlock the Room's Door

**As a player, I want to see which items the door requires and unlock it once I hold them all so that I can complete the room's item puzzle.**

**Acceptance criteria:**

1. The interface lists the door's required items and marks each one as held or missing.
2. **Unlock door** becomes available when I hold every required item. Having only some required items, or the same number of unrelated items, does not unlock it.
3. A successful attempt shows completion feedback and keeps all items in my inventory. An incomplete attempt does not change the door or inventory.
4. I can unlock the door before or after answering the exit question. Unlocking it does not automatically move me to another room.

### User Story 5: Answer the Exit Question

**As a player, I want to open and answer the room's exit question so that I can complete its question challenge and become eligible to leave.**

**Acceptance criteria:**

1. **Open question** displays the room's authored question or retrieves an online question when the story calls for one. It is available independently of door progress.
2. I can type an answer or select a supplied choice. The complete selected choice is readable before submission, including long or multiline answers.
3. Correct answers complete the question challenge. Incorrect answers show feedback and let me retry the same question without losing progress; letter case and surrounding spaces do not affect matching.
4. An online question is retained once retrieved. Reopening it or submitting another answer does not replace it with a new question. A retrieval failure shows an error and allows another attempt.

### User Story 6: Move Through Rooms and Escape

**As a player, I want to advance after solving each room and escape from the final room so that I can finish the adventure.**

**Acceptance criteria:**

1. **Next room** or **Escape** becomes available only after both the current room's item door and exit question are complete, in either order.
2. Moving forward enters the next room on the story's route, displays its description and controls, and retains my inventory and earlier progress.
3. If either requirement is incomplete, I remain in the current room. Opening one lock alone never advances or finishes the game.
4. In the final room, choosing **Escape** after completing both requirements shows that I have escaped and ends gameplay. I can still save the completed game, load a save, or start another story.

### User Story 7: Save and Load My Progress

**As a player, I want to save my game and load it later so that I can continue the same adventure from where I left off.**

**Acceptance criteria:**

1. **Save** manually writes the current game to the single save slot and confirms success. **Load** is available both before starting a game and during play.
2. Loading restores the saved story, current room, inventory, object changes, completed actions, door and question progress, and whether I have escaped.
3. Generated clues and previously opened questions retain their saved values. Loading does not reroll clues, request replacement questions, replay actions, or announce already held items as newly obtained.
4. A valid save replaces the current session only after it has been fully checked. A missing, damaged, or incompatible save shows feedback and preserves any game already in progress.
5. A failed save shows feedback while preserving both my current game and the previous successful save.

### User Story 8: Listen to Selected Game Text

**As a player, I want to hear selected game text read aloud and stop it when I choose so that I can listen to descriptions and feedback while playing.**

**Acceptance criteria:**

1. I can select text in the main game text area and choose **Read selected text** to hear that selection when the speech service and audio output are available.
2. **Stop reading** stops playback and cancels a pending speech request. Starting another reading replaces the previous request or playback.
3. An empty selection, missing speech-service configuration, or speech/playback failure produces feedback without changing my game progress.
4. Speech retrieval runs in the background so that the interface remains responsive while I wait for audio.

---

## Use Cases

The application has eight focused input boundaries, each with its corresponding interactor. Gameplay commands obtain the current game through the shared `GameContext` rather than storing a game reference that loading could replace.

| Use Case | Input and Interactor | Main Flow |
|----------|----------------------|-----------|
| Choose a story | `StartGameInputBoundary` / `StartGameInteractor` | `listStories()` lists templates without discarding the current game; `resume()` returns to it. `start(templateId)` creates an independent game whose starting-room items have been acquired, replaces context after success, and includes those new inventory names in its first output once. |
| Interact with an object | `InteractInputBoundary` / `InteractInteractor` | `execute(objectId, actionId, itemId)` calls `Game.interact()`; the domain atomically applies the action and acquires its newly appearing room items. |
| Unlock the item door | `UseItemInputBoundary` / `UseItemInteractor` | `execute(lockId)` calls `Game.useItems()`; the door checks all its required IDs against the actual inventory. |
| Answer exit Trivia | `TriviaInputBoundary` / `TriviaInteractor` | `open(lockId)` reuses or initializes the question; `submit(lockId, answer)` calls `Game.submitAnswer()` without fetching again. |
| Move forward or escape | `MoveInputBoundary` / `MoveInteractor` | `execute()` calls `Game.move()`, which checks active status and both room locks, then enters `nextRoomId` and acquires entry-visible items, or sets `ESCAPED` when the link is empty. |
| Save progress | `SaveGameInputBoundary` / `SaveGameInteractor` | `save()` captures an immutable snapshot and persists it through the save port. |
| Load progress | `LoadGameInputBoundary` / `LoadGameInteractor` | `load()` reads a save and compatible template, validates a separate restored candidate, then replaces context. |
| Read selected text | `ReadTextInputBoundary` / `ReadTextInteractor` | `read(text)` retrieves and plays speech for the selection; `stop()` cancels playback and invalidates pending audio. Speech errors use a separate output boundary and view model. |

Gameplay commands return fresh immutable display data through `GameOutputAssembler` and `GameOutputBoundary`, followed by presenter → EDT view-model update → view render. This includes successful actions and automatic acquisition, correct/wrong answers, uninitialized questions, API failures, blocked movement, invalid inputs, and unchanged results. An unavailable operation preserves the affected state while presenting feedback. Post-command inventory and `canMove` are always recomputed; acquiring an item or completing the last gate therefore appears immediately. Start and load work without an existing game; saving requires a current game. Save and load failures preserve the previous game, and failed writing also preserves the previous save.

---

## Minimal Viable Product (MVP)

The planned MVP is a playable text-choice escape story with stateful objects, automatic item acquisition, checks for all required door items, independent exit questions, and manual save/load. Final scope and ownership remain subject to team discussion.

### Work Split

The five packages below are unassigned and available for team members to claim. They aim for a similar total workload across implementation, shared infrastructure, testing, and integration; the estimate is based on complexity rather than class count. Reassess remaining work after the first playable flow. Each package includes its own focused input boundaries, behavior tests, error handling, and documentation.

| Package | Main Feature | Shared Code Included |
|---------|--------------|----------------------|
| 1 | Story templates and new-game setup | Application assembly, build configuration, and serial command dispatch |
| 2 | World state, inventory, and movement | Current-game context, output assembly, response DTOs, and common domain results |
| 3 | Object interactions and actions | Complete Swing view and controller |
| 4 | Item locks and Trivia | Presenter, view model, and Swing EDT updates |
| 5 | Saving and validated restoration | Snapshot types, aggregate state conversion, and shared data-access errors |

#### Package 1: Story Templates, New-Game Setup, and Application Assembly

**Selected by:** TBD

**Feature scope:**

- Implement `StoryTemplate`, its immutable definition types, `RandomizationRule`, `StoryTemplateDataAccessInterface`, and `JsonStoryTemplateDataAccessObject`. Use the Trivia configuration types owned by Package 4.
- Implement `StartGameInputBoundary`, `StartGameInteractor`, and `GameFactory.create()`, including story listing and replacement of the current game only after successful creation.
- Validate unique IDs, references, object/action definitions, own-room appearance IDs, nonempty door-item requirements, and a finite successor chain covering every room exactly once. Required items must be obtainable in the current or an earlier room without passing either current-room gate; review authored puzzles for missed or inaccessible prerequisites.
- Generate configured values once and resolve descriptions, results, and authored answers consistently. Construct independent runtime worlds through Package 2's new-game entry path, then announce the new starting inventory once.

**Shared code and integration:**

- Own `AppBuilder`, the application entry point, and Maven dependency/build configuration. Assemble and inject all five packages, including the same context and save adapter for the relevant interactors.
- Implement `CommandDispatcher` and `SwingCommandDispatcher` with one serial worker for gameplay commands, including online Trivia requests and save/load file operations. Set busy and the admission guard before scheduling; queue their release together on the EDT after the presenter update/render, including on failures. Coordinate the EDT contract with Package 4.
- Own final dependency assembly and the application launch check. Each feature package remains responsible for its own integration behavior.

**Tests and completion:** Reject invalid templates; verify independent sessions, consistent generated clues/answers, and starting-room acquisition before publication. Verify serial execution, repeated-click rejection, responsive UI behavior, and guard release after result rendering. A valid story can be selected and started through the assembled application.

#### Package 2: World State, Inventory, Movement, and Output Assembly

Implementation contracts and test coverage: [Package 2 notes](docs/package-2-implementation.md).

**Selected by:** TBD

**Feature scope:**

- Implement the core structure and queries of `Game` and `Room`, plus `Inventory`, `Collectable`, and `GameContext`. Use `Room.nextRoomId: Optional<String>` and derive final-room status from an empty successor.
- Implement `MoveInputBoundary`, `MoveInteractor`, `Game.canMove()`, `Game.move()`, and private room-entry/acquisition helpers. Require active status and both current-room gates before moving or escaping.
- Maintain exactly one location per item. Preflight every transfer before mutation, transfer the same item instance, skip already-held IDs, and return only newly obtained items for result messages. Expose read-only queries for the other packages.
- Acquire starting-room and newly entered room visible items before presentation; keep later-room items in their rooms until entry. Provide the acquisition helpers used by Package 3's atomic interaction command.

**Shared code and integration:**

- Implement `GameOutputBoundary` and `GameOutputAssembler`, including `fromGame()`, `fromStories()`, and `fromNoGame()`.
- Own all immutable response types: `GameOutputData`, `ItemData`, `ActionData`, `LockData`, `TriviaData`, and `StorySummary`.
- Own `DomainResult`, `ResultCode`, `DomainException`, `GameStatus`, and `ActionOption`.
- Assemble fresh descriptions, inventory, actions, item requirements, held required IDs, gate states, active questions, messages, and movement flags for every success, error, and no-op. Read domain queries without exposing expected answers or answer-bearing snapshots. Menu/no-game output sets both movement flags to false.

**Tests and completion:** Verify unique item ownership, duplicate-free acquisition, unchanged state after failed entry, either incomplete gate blocking movement, final-room completion, and queries that never mutate state. Verify output labels and flags after every outcome. A permitted move acquires the next room's visible items and presents their names with its first description.

#### Package 3: Object Actions, Swing View, and Controller

**Selected by:** TBD

**Feature scope:**

- Implement `Interactable`, `Action`, `ActionPlan`, `Condition`, `ObjectStateCondition`, `AllOfCondition`, `Effect`, and `SetObjectStateEffect`.
- Implement `RoomReadState`, `RoomMutation`, private `Room.StateAccess`, and the room interaction prepare/validate/apply methods.
- Implement `InteractInputBoundary`, `InteractInteractor`, and `Game.interact()`. Resolve tools from the actual inventory, prepare the exact action plan, preflight all effects and acquisitions, then commit state/completion changes and Package 2's transfers as one command.
- Support descriptions by mode, optional required tools, immutable `appearingItemIds`, one-shot completion, and repeatable actions. Effects change object state only. Implement object-level `snapshot()` production for Package 5.

**Shared code and integration:**

- Own the complete `GameView`: story selection, narrative and object descriptions, inventory, action choices, door requirements, Trivia prompt/answer entry, movement, save/load controls, and feedback.
- Own `GameController`, inject the seven gameplay input boundaries, and route gameplay commands through Package 1's `CommandDispatcher`. Read-aloud uses a separate controller and worker.
- Render only `GameViewState` and immutable output. Rebuild controls after each result, send stable IDs, respect busy state, clear old selections after loading, and label the single movement button Next room or Escape using the output flags.
- Keep display/event binding in this package; consume output calculations from Package 2 and model updates from Package 4.

**Tests and completion:** Cover unmet conditions, wrong tools, invalid targets, multiple appearing items, repeated one-shot actions, duplicate-free repeated appearances, and repeatable state effects. Failures must preserve all affected state. Verify each control invokes the correct boundary and refreshes after results. Opening a valid drawer changes its description and displays its newly acquired card immediately.

#### Package 4: Item Locks, Trivia, and Presentation State

**Selected by:** TBD

**Feature scope:**

- Implement `Lock`, `ItemLock`, `TriviaLock`, `Trivia`, `LockKind`, `TriviaSpec`, and `TriviaSource`.
- Implement `UseItemInputBoundary` / `UseItemInteractor` and `TriviaInputBoundary` / `TriviaInteractor`, plus `Game.useItems()` and the domain Trivia entry points.
- Implement `TriviaDataAccessInterface` and `HttpTriviaDataAccessObject`. Fetch an uninitialized API question on open, retain it for retries, and permit retry after retrieval failure. Submitting an answer never fetches a question.
- Check every exact required item ID against the actual inventory and retain items after unlocking. Keep the two gates independent, and return an unchanged result for an already-unlocked gate before checking its inputs.
- Compare trimmed answers case-insensitively while preserving leading zeroes and internal characters. Produce lock/question snapshots for Package 5.

**Shared code and integration:**

- Implement `GamePresenter`, `GameViewModel`, `GameViewState`, `UiDispatcher`, and `SwingUiDispatcher`.
- Construct presentation state inside the EDT callback using the model's current busy value, update the model, and notify Package 3's view. Coordinate render-before-release ordering with Package 1's dispatcher.
- Ensure every Trivia outcome reaches the output/render path: wrong answers retain the initialized prompt; uninitialized submissions and API failures have no active prompt. Keep expected answers out of UI data.

**Tests and completion:** Cover partial/wrong item sets, retained inventory, unlocked no-ops, correct/wrong answers, uninitialized submit, cached questions, API failure/retry, and either gate-completion order. Verify EDT model updates and busy-state preservation. Completing the second gate immediately enables movement through the shared output and view path.

#### Package 5: Saving, Snapshots, and Validated Restoration

**Selected by:** TBD

**Feature scope:**

- Implement `GameSaveDataAccessInterface`, `JsonGameSaveDataAccessObject`, `SaveGameInputBoundary` / `SaveGameInteractor`, and `LoadGameInputBoundary` / `LoadGameInteractor`.
- Implement `GameFactory.restore()` and the saved-state construction path. Reuse pure template construction/validation helpers from Package 1 and consume component state contracts from Packages 2-4.
- Capture and restore every room, item location/revealed flag, object value/completed action, both gates, retained question, generated value, current room, and game status.
- Validate schema 4, compatible template ID/version, complete unique IDs, item ownership, object/action values, lock/question compatibility, and generated values. Every predecessor of the saved current room must have both gates passed; an escaped save must identify the final room with both gates passed. Preserve either gate order in the current room.
- Restore an independent candidate using exact saved locations and questions, without room entry/acquisition, action replay, new randomness, or HTTP. Replace context only after all checks succeed.
- Save to one configured slot through a closed temporary file followed by atomic replacement. Preserve the previous save and clean up temporary files on failure; report unsupported atomic replacement as a failure.

**Shared code and integration:**

- Own `GameSnapshot`, `ItemState`, `ItemLocation`, `ObjectState`, `LockState`, and `TriviaState`, plus shared `DataAccessException`.
- Own `Game.snapshot()` aggregate conversion and the restoration-state contract, using the object/lock snapshot producers from Packages 3 and 4.
- Integrate the save/load flow with Package 1's shared dependencies, Package 2's output, and Package 3's controls. Save/load failures preserve the current context and always produce feedback, including from the menu.

**Tests and completion:** Verify complete snapshot coverage, both gate orders, missing/corrupt/incompatible saves, invalid locations or room progress, and failed writes preserving the old save. Save, restart, and load the same inventory, values, actions, and question without new acquisition or obtained-item notices. Check restoration performs no HTTP or random generation.

The shared snapshot types live in `entity.state`. Use the existing `Interactable.snapshot()` for `ObjectState`. A lock snapshot uses `LockState(String lockId, boolean unlocked, Optional<TriviaState> trivia)`. Item locks supply an empty optional. Trivia locks supply an empty optional until initialized, then retain the question across attempts and after unlocking. Use `TriviaState(String prompt, List<String> choices, String expectedAnswer)` with the original text and choice order. An empty list represents a free-response question. The expected answer belongs in saved state and stays out of UI output. Both the trivia and save adapters report I/O failures with `use_case.DataAccessException`, passing the original cause when available.

#### Shared-File Ownership and Delivery

Method ownership below defines implementation and testing responsibility. The file coordinator keeps changes compatible and does not take over the other packages' methods.

| Shared File | Method Ownership | File Coordinator |
|-------------|------------------|------------------|
| `Game` | Package 2: core construction, queries, active-state checks, acquisition, and movement. Package 3: `interact()`. Package 4: `useItems()` and Trivia methods. Package 5: aggregate `snapshot()` and saved-state construction. | Package 2 |
| `Room` | Package 2: construction, storage, queries, item lookup/removal, navigation, and `canLeave()`. Package 3: interaction preparation/application, plan validation, and private `StateAccess`. | Package 2 |
| `GameFactory` | Package 1: construction, `create()`, random generation, and reusable pure template-building helpers. Package 5: `restore()` and saved-state validation, reusing those helpers with saved values. | Package 1 |

- Before parallel implementation, agree on stable IDs, all eight input boundaries, output/configuration/snapshot types, constructor signatures, and component snapshot/restoration contracts. Define shared types early so other packages can use fakes while implementation continues.
- Keep each package's behavior tests, error paths, documentation, and feature integration with its owner. Package 1 assembles the application; Package 3 connects the controls; each package verifies its own end-to-end flow.
- Follow the review expectations in [TeamContract.md](TeamContract.md). Track remaining implementation and integration work together, and rebalance tasks after the first playable flow if the initial complexity estimates differ from actual effort.

---

## Entities and Architecture

### StoryTemplate, Game, and Room

`StoryTemplate` is immutable configuration. `Game` owns the runtime room map and inventory, tracks the current room and `ACTIVE`/`ESCAPED` status, and coordinates automatic item transfers and room-level commands. Each `Room` owns its remaining collectables, interactables, mandatory `doorLock: ItemLock`, and independent `exitChallenge: TriviaLock`, and stores `nextRoomId: Optional<String>`.

A present `nextRoomId` identifies the next room; an empty value identifies the final room. `Room.isFinal()` derives this fact rather than storing another flag. `Game.canMove() = (status == ACTIVE) && currentRoom.canLeave()`: active status and both room gates are the complete movement conditions. `Game.move()` performs those checks, then privately enters the next room with its prevalidated visible-item transfers, or sets `ESCAPED` in the final room. The template defines one finite forward chain from its starting room through every configured room, with no backward navigation or destination selection. No public unconditional unlock or end-game command bypasses the gate rule.

Private `Game.enterRoom()` validates the room reference and every initially visible item transfer before changing the current room or inventory. `GameFactory.create()` uses the new-game construction path to enter the starting room before exposing the candidate. Since all inventory entries at that point are new starting-room items, `StartGameInteractor` formats their names in its first message once. Movement returns its new entry items in that command's `DomainResult.resultText`. Restoration uses a separate saved-state construction path and does not call `enterRoom()`.

### Inventory and Collectable

`Inventory.items: Map<String, Collectable>` stores held items and provides ID lookup, read-only item queries, and `containsAll(Set<String>)`. `Collectable` stores its ID, name, description, and revealed state. Automatic acquisition marks an item revealed, removes that same instance from its room, and adds it to the inventory. Items already held are skipped by ID without a duplicate transfer or obtained-item notice. Item use leaves ownership unchanged. An ordinary collectable such as a key fragment is simply a held ID that can satisfy an `ItemLock` requirement.

### Interactable and Action

`Interactable` stores `id`, `name`, `descriptionsByMode`, `state`, `completedActionIds`, and `actions`. It selects its description from current state, lists available choices, prepares an action, and records only nonrepeatable completion. It owns no `Lock`.

`Action` stores `id`, `label`, an optional `requiredItemId`, `appearingItemIds: Set<String>`, `resultText`, `repeatable`, conditions, and effects. The appearing-ID set may be empty and contains only items configured to that object's room. `Condition` reads narrow room facts; the supported effect is `SetObjectStateEffect`, which validates and changes an object's state. An immutable `ActionPlan` contains the exact object/action pair, state effects, appearing IDs, and result text.

`Game.interact()` resolves the actual optional tool from inventory and prevalidates all conditions, effects, and transfers of appearing items not already held. Its atomic commit applies state changes, records any nonrepeatable completion, and transfers the new items. Their labels are appended as “Obtained: …” to `DomainResult.resultText`. A failed check changes none of those facts. A repeated permitted action skips held IDs, still applies its other valid effects, and returns its action text. `DomainResult.changed` is false if neither world state, item ownership, nor a completion record changes. No inventory reference or item-transfer operation enters `Condition` or `Effect`.

### Lock, ItemLock, TriviaLock, and Trivia

`Lock` defines shared identity, description, success text, and unlocked status. Its protected transition is available only to validated subtype operations. `ItemLock` owns `requiredItemIds: Set<String>` and checks the actual inventory. `TriviaLock` owns its question specification and optional initialized `Trivia`, installs a question once, and checks submitted answers. Item and answer operations remain in their respective subtypes.

`Trivia` is an immutable value containing `prompt`, `choices`, and private `expectedAnswer`. It exposes the prompt and choices, compares an answer, and creates a pure saved value. Comparison trims surrounding whitespace and ignores case while preserving internal characters and leading zeroes. Expected answers are saved for accurate restoration but never included in UI output.

### Clean Architecture and SOLID

Source dependencies point inward: `GameView → GameController → InputBoundary ← Interactor → entity`. Interactors depend on use-case-owned output and data-access interfaces; the presenter and JSON/HTTP adapters implement those interfaces. `GameOutputAssembler` reads domain queries and produces immutable application output, including inventory, available object actions, required-item labels, held required IDs, door/Trivia state, `canMove`, and `finalRoom`. The existing `message` contains the current command's result text and newly obtained names. The view uses the two movement flags to enable and label its single movement button; menu output sets both to false. It never exposes answer-bearing snapshots to the view.

| Principle | Design responsibility |
|-----------|-----------------------|
| Single Responsibility | Inventory manages membership; objects/actions manage interactions; locks validate their own rules; `Game` coordinates ownership and movement; adapters perform I/O. |
| Open Closed | New conditions, effects, and external providers implement their existing interfaces. Template tags still require deliberate registration. |
| Liskov Substitution | Lock subtypes share valid common identity/status operations; only the item subtype accepts inventory and only the Trivia subtype accepts answers. |
| Interface Segregation | Eight focused input boundaries and separate read-only room facts/mutation capabilities keep clients dependent on the operations they need. |
| Dependency Inversion | Controllers use input interfaces and interactors use their own output/data-access ports. `AppBuilder` constructs and injects concrete implementations. |

Gameplay commands, including online Trivia requests and save/load file operations, run on one serial worker. Every gameplay success, error, and no-op completes the assembler/presenter response path. The presenter constructs its new state inside the Swing EDT callback using the view model's current busy value; property-change notifications render fresh text, inventory, actions, and movement availability. The dispatcher's `finally` queues a final EDT callback after the presenter update, clearing view-model busy and releasing the atomic guard together. The result is rendered before another gameplay input is accepted. Read-aloud uses a separate worker and reports errors through its own presenter and view model on the EDT. Entities and use cases remain independent of Swing, executors, JSON libraries, file paths, and HTTP responses.

---

## API Usage and Persistence

**API Name:** TBD (external trivia API).

**Documentation:** TBD after the team selects a provider.

`TriviaInteractor` obtains API questions through the use-case-owned `TriviaDataAccessInterface`. `HttpTriviaDataAccessObject` converts responses into plain `Trivia` values. A successful first open retains the question for all retries and save/load. Retrieval failure leaves the question uninitialized and permits another open request. Template-authored questions start with their configured question and answer.

Schema-4 `GameSnapshot` is an immutable domain memento. It contains the template ID/version, current room, game status, generated values, every item's `ROOM` or `INVENTORY` location and revealed flag, object values and completed action IDs, and every room's two lock states with retained question data. An unlocked item door must agree with possession of all its required IDs; an unlocked Trivia lock retains its answered question. The two locks otherwise remain independent. Navigation and action appearance configuration come from the matching immutable template: the snapshot stores `currentRoomId` and does not duplicate `nextRoomId` or a final-room flag. The saved value structure remains schema 4. Changes to room successors or appearance configuration require a new template version, and loading rejects a version mismatch. An escaped snapshot must identify a room with empty `nextRoomId` and both gates passed.

One configured manual save file defaults to `data/savegame.json`. The JSON adapter writes and closes a temporary file in the same directory before atomically replacing the previous save. A write or replacement failure preserves the previous file and cleans up the temporary file; unsupported atomic replacement reports a save failure.

Loading works from the menu or during play. It validates schema 4, a compatible template and its complete acyclic room chain, the saved current room, complete unique IDs, item ownership, object/action values, lock/question compatibility, and valid final-room completion. Every room preceding the saved current room must have both gates passed, since forward movement requires them. The current room may still have either gate incomplete, in either order. Older schemas are rejected rather than converted. Restoration reconstructs the exact saved item locations and questions without entering a room, acquiring items, replaying actions, drawing randomness, or calling the API. It generates no new obtained-item notices. Only a complete validated candidate replaces `GameContext`; failures preserve the existing session. Load/save/Trivia messages and ordinary refreshes do not reconstruct acquisition notices from the existing inventory, and no notification ledger or extra notification DTO is stored.

---

## Design Diagrams

The eight UML views describe the same classes and contracts. PlantUML is the editable source; each source has SVG and PNG exports.

| View | SVG | PNG | Source |
|------|-----|-----|--------|
| Domain ownership and gameplay contracts | [Domain UML](docs/diagrams/escape-room-domain.svg) | [PNG](docs/diagrams/escape-room-domain.png) | [PlantUML](docs/diagrams/escape-room-domain.puml) |
| Object actions, conditions, and effects | [Behavior UML](docs/diagrams/escape-room-behavior.svg) | [PNG](docs/diagrams/escape-room-behavior.png) | [PlantUML](docs/diagrams/escape-room-behavior.puml) |
| Swing and Clean Architecture boundaries | [Application UML](docs/diagrams/escape-room-class-diagram.svg) | [PNG](docs/diagrams/escape-room-class-diagram.png) | [PlantUML](docs/diagrams/escape-room-class-diagram.puml) |
| All seven interactors and their dependencies | [Use-case UML](docs/diagrams/escape-room-use-cases.svg) | [PNG](docs/diagrams/escape-room-use-cases.png) | [PlantUML](docs/diagrams/escape-room-use-cases.puml) |
| Templates, data access, and complete saved state | [Data-access UML](docs/diagrams/escape-room-data-access.svg) | [PNG](docs/diagrams/escape-room-data-access.png) | [PlantUML](docs/diagrams/escape-room-data-access.puml) |
| Manual save/load module | [Save-system UML](docs/diagrams/escape-room-save-system.svg) | [PNG](docs/diagrams/escape-room-save-system.png) | [PlantUML](docs/diagrams/escape-room-save-system.puml) |
| Choices, item checks, Trivia, and departure | [Gameplay sequence](docs/diagrams/escape-room-trivia-sequence.svg) | [PNG](docs/diagrams/escape-room-trivia-sequence.png) | [PlantUML](docs/diagrams/escape-room-trivia-sequence.puml) |
| Save/load success and failure paths | [Save/load sequence](docs/diagrams/escape-room-save-sequence.svg) | [PNG](docs/diagrams/escape-room-save-sequence.png) | [PlantUML](docs/diagrams/escape-room-save-sequence.puml) |

![Escape Room Adventure domain class diagram](docs/diagrams/escape-room-domain.svg)

[Complete design contracts, template definitions, acceptance cases, and rendering instructions](docs/diagrams/escape-room-class-diagram.md).

---

## How to Run

With Maven and a JDK 11 or newer, run these commands from the project root. The first command also runs the test suite.

```sh
mvn clean package
java -jar target/escape-room-adventure.jar
```

Choose **Abandoned Laboratory** in the story picker and click **Start story**. Select an object in the Staff Lounge, try an action, and use **Back to room** to investigate another object. Later rooms use items retained from earlier rooms.

The bundled story is in `src/main/resources/stories/laboratory.json`. Each `${key}` in story text refers to a named randomization rule. A new game draws each rule once. The JSON adapter also accepts a story directory through its path constructor. The validator checks item ownership, room order, and reachable combinations of items and object states before publishing a session.

`app.AppBuilder` connects the existing controller and view to one game context and one serial dispatcher. Movement uses `MoveInteractor`, which delegates to the domain and presents fresh output for every outcome. The Save and Load buttons use `SaveGameInteractor` and `LoadGameInteractor` with a shared JSON save adapter. Item checks and authored answers still use temporary domain bindings.

To regenerate every SVG and PNG locally with a separately installed PlantUML JAR:

```sh
JAVA_BIN=/path/to/java PLANTUML_JAR=/path/to/plantuml.jar ./docs/diagrams/render-uml.sh
```

The script renders all eight sources without network requests. PlantUML remains a documentation tool outside the game's Maven dependencies.

### Testing save and load

Run the save/load regression tests from the project root. They use temporary save files. Use `mvn test` to run the full suite.

```sh
mvn "-Dtest=Package1Test,SaveLoadInteractorTest,GameFactoryRestoreTest,JsonGameSaveDataAccessObjectTest" test
```

| Scenario | What the tests check |
| --- | --- |
| Save, restart, and load | The Swing test saves after collecting the brass key, creates a fresh application, and loads from the menu. The key can be used and the feedback contains no repeated `Obtained:` message. The interactor tests check that the inventory contains exactly one key and one wristband. |
| Either gate first | Save after unlocking only the lounge door or answering only its question. Loading restores the saved snapshot, including the generated code, question, and completed actions. Movement becomes available after completing the remaining gate. |
| Invalid room progress | A save claiming the Records Room while either lounge gate is incomplete produces an error and preserves the menu or active session. Restoration also rejects an early escape or escape with an incomplete final gate. |
| Missing or corrupt save | Loading an empty slot or malformed JSON reports a failure at the menu and during play. An active game keeps its progress. |
| Failed write | An interrupted write or unsupported atomic replacement leaves the previous slot byte-for-byte intact and removes the temporary file. A save error during play leaves the current game available. |

---

## Notes

- This README is a planning draft for team discussion.
- Confirm the proposed work split, template schema, and external API provider with the team.
- See [TeamContract.md](TeamContract.md) for the team's collaboration expectations.
