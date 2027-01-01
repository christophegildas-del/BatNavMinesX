# Implementation Plan - Fix Multiplayer Mine Detection & Synchronization

Fix synchronization issues in multiplayer modes (Bluetooth & Internet/Firebase) where failed mine detections were incorrectly transmitted as normal shots (`SHOOT`), causing engine state divergence and turn blocage.

## User Review Required

> [!IMPORTANT]
> This plan ensures that both Bluetooth and Internet (Firebase) modes use the exact same message protocol and correctly transmit mine detection actions even when a detection fails (returns water instead of detecting a mine).

## Proposed Changes

### Network & Gameplay Synchronization

#### [MODIFY] [RenderView.java](file:///C:/AndroidStudioProjects/BatNavMinesX/app/src/main/java/com/example/batnavminesx/RenderView.java)
- Update touch handling for grid taps: when `isDetectMineMode` is active, invoke `viewModel.sendDetectMine(m.row, m.col)` if the action was a mine detection attempt, rather than checking `res.outcome == MINE_DETECTED` to decide between `sendDetectMine` and `sendShoot`.

#### [MODIFY] [GameViewModel.java](file:///C:/AndroidStudioProjects/BatNavMinesX/app/src/main/java/com/example/batnavminesx/GameViewModel.java)
- Verify and ensure `SHOOT`, `DETECT_MINE`, `DISCOVERY`, `REPLAY`, `END_TURN`, `START_GAME`, `NEW_GAME`, and `CONFIG` actions are correctly dispatched and handled identically across both Bluetooth and Firebase transports.

## Verification Plan

### Automated Tests
- Run unit tests and Gradle build (`app:assembleDebug`).

### Manual Verification
- Test multiplayer game flow in Bluetooth / simulated online mode to verify that `DETECT_MINE` (both successful and failed attempts) correctly syncs states and turns between players without blocking.
