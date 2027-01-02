package com.example.batnavminesx;

import com.example.batnavminesx.model.Board;
import com.example.batnavminesx.model.Cell;
import com.example.batnavminesx.model.Mine;
import com.example.batnavminesx.model.Player;
import com.example.batnavminesx.model.Ship;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Random;

public class GameEngine {

    public static final int EMPTY = Cell.EMPTY;
    public static final int SHIP = Cell.SHIP;
    public static final int MINE = Cell.MINE;

    public enum Outcome {
        WATER, HIT, SUNK, MINE, MINE_DETECTED, ALREADY_REVEALED
    }

    public static class ShotResult {
        public final Outcome outcome;
        public final int deltaScore;
        public final int playerIndex;
        public final String message;
        public final boolean isShot;
        public final int row;
        public final int col;

        public ShotResult(Outcome outcome, int deltaScore, int playerIndex, String message, boolean isShot, int row, int col) {
            this.outcome = outcome;
            this.deltaScore = deltaScore;
            this.playerIndex = playerIndex;
            this.message = message;
            this.isShot = isShot;
            this.row = row;
            this.col = col;
        }
    }

    public static class DailyStat {
        public int shots;
        public int shipsSunk;
        public int minesHit;
        public int totalPoints;
    }

    private final GameConfig config;
    private final Board board;

    // Encapsulation des données et métriques de chaque joueur dans la classe Player
    private final List<Player> players = new ArrayList<>();
    private final Map<String, DailyStat> dailyStats = new HashMap<>();

    private long turnStartTimeMs = -1L;
    private int currentPlayer = 0;
    private boolean awaitingReserveChoice = false;
    private int totalShips = 0;
    private int totalShipsSunk = 0;
    private ShotResult lastResult;

    private Random rand;
    private long currentSeed;

    public GameEngine(GameConfig config) {
        this(config, System.currentTimeMillis());
    }

    public GameEngine(GameConfig config, long seed) {
        this.config = Objects.requireNonNull(config, "GameConfig cannot be null");
        this.currentSeed = seed;
        this.rand = new Random(seed);

        int gw = Math.max(1, config.gridWidth);
        int gh = Math.max(1, config.gridHeight);
        this.board = new Board(gw, gh);

        int nbPlayers = (config.playerNames != null && config.playerNames.length > 0) ? config.playerNames.length : 1;
        int maxLen = getMaxShipLength(config);

        players.clear();
        for (int i = 0; i < nbPlayers; i++) {
            String pName = (config.playerNames != null && i < config.playerNames.length) ? config.playerNames[i] : "Joueur " + (i + 1);
            players.add(new Player(i, pName, config.initialReserve, maxLen));
        }

        newGameInternal();
    }

    private static int getMaxShipLength(GameConfig config) {
        if (config == null || config.shipFleet == null || config.shipFleet.isEmpty()) {
            return 5;
        }
        int fleetMax = config.shipFleet.keySet().stream().mapToInt(Integer::intValue).max().orElse(5);
        return Math.max(5, fleetMax);
    }

    public Player getPlayer(int index) {
        if (index >= 0 && index < players.size()) {
            return players.get(index);
        }
        return null;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public void newGame() {
        this.currentSeed = System.currentTimeMillis();
        this.rand = new Random(currentSeed);
        newGameInternal();
    }

    public void newGame(long seed) {
        this.currentSeed = seed;
        this.rand = new Random(currentSeed);
        newGameInternal();
    }

    public long getCurrentSeed() {
        return currentSeed;
    }

    private void newGameInternal() {
        board.reset();

        int maxLen = getMaxShipLength(config);
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            String pName = (config.playerNames != null && i < config.playerNames.length) ? config.playerNames[i] : "Joueur " + (i + 1);
            p.setName(pName);
            p.reset(config.initialReserve, maxLen);
        }

        turnStartTimeMs = -1L;
        currentPlayer = 0;
        awaitingReserveChoice = false;
        totalShips = 0;
        totalShipsSunk = 0;
        lastResult = null;

        int nextShipId = 1;
        if (config.shipFleet != null) {
            for (Map.Entry<Integer, Integer> entry : config.shipFleet.entrySet()) {
                int length = entry.getKey();
                int count = entry.getValue();
                for (int k = 0; k < count; k++) {
                    if (board.placeShip(length, nextShipId, rand)) {
                        totalShips++;
                        nextShipId++;
                    }
                }
            }
        }

        board.placeMines(config.numMines, rand);

        if (config.radar) {
            executeDiscoveryInternal(false, false);
        }
    }

    public void updateTimers() {
        if (isGameOver()) {
            turnStartTimeMs = -1L;
            awaitingReserveChoice = false;
            return;
        }
        long now = System.currentTimeMillis();
        Player curP = getPlayer(currentPlayer);

        if (turnStartTimeMs > 0 && curP != null && !curP.isEliminated()) {
            long diff = Math.max(0L, now - turnStartTimeMs);
            curP.addAccumulatedTimeMs(diff);
            turnStartTimeMs = now;
        }

        if (config.maxGameDurationSeconds > 0) {
            long maxMs = config.maxGameDurationSeconds * 1000L;
            for (Player p : players) {
                if (!p.isEliminated() && p.isTimerStarted()) {
                    long elapsed = getPlayerElapsedTimeMs(p.getIndex());
                    if (elapsed >= maxMs) {
                        p.setEliminated(true);
                        if (p.getIndex() == currentPlayer) {
                            turnStartTimeMs = -1L;
                            awaitingReserveChoice = false;
                            switchNextAvailablePlayer();
                        }
                    }
                }
            }
        }
    }

    public long getPlayerElapsedTimeMs(int playerIdx) {
        Player p = getPlayer(playerIdx);
        if (p == null) return 0L;
        long elapsed = p.getAccumulatedTimeMs();
        if (playerIdx == currentPlayer && turnStartTimeMs > 0 && !p.isEliminated() && !isGameOver()) {
            elapsed += Math.max(0L, System.currentTimeMillis() - turnStartTimeMs);
        }
        return elapsed;
    }

    public long getPlayerRemainingTimeMs(int playerIdx) {
        if (config.maxGameDurationSeconds <= 0) return 0L;
        long maxMs = config.maxGameDurationSeconds * 1000L;
        long elapsed = getPlayerElapsedTimeMs(playerIdx);
        return Math.max(0L, maxMs - elapsed);
    }

    public int countActivePlayers() {
        int count = 0;
        for (Player p : players) {
            if (!p.isEliminated()) count++;
        }
        return count;
    }

    public int cascadeZeroCells(int startR, int startC) {
        int revealedCount = 0;
        Queue<int[]> queue = new LinkedList<>();
        queue.add(new int[]{startR, startC});

        while (!queue.isEmpty()) {
            int[] pos = queue.poll();
            int r = pos[0];
            int c = pos[1];

            if (board.getGrid().countAdjacentHazards(r, c) == 0) {
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) continue;
                        int rr = r + dr;
                        int cc = c + dc;
                        Cell neighbor = board.getGrid().getCell(rr, cc);
                        if (neighbor != null && !neighbor.isRevealed() && neighbor.isEmpty()) {
                            neighbor.setRevealed(true);
                            revealedCount++;
                            if (board.getGrid().countAdjacentHazards(rr, cc) == 0) {
                                queue.add(new int[]{rr, cc});
                            }
                        }
                    }
                }
            }
        }
        return revealedCount;
    }

    private int revealDiagonalEmptyCells(int r, int c) {
        int revealedCount = 0;
        int[] drs = {-1, -1, 1, 1};
        int[] dcs = {-1, 1, -1, 1};
        for (int i = 0; i < 4; i++) {
            int rr = r + drs[i];
            int cc = c + dcs[i];
            Cell neighbor = board.getGrid().getCell(rr, cc);
            if (neighbor != null && !neighbor.isRevealed() && neighbor.isEmpty()) {
                neighbor.setRevealed(true);
                revealedCount++;
            }
        }
        return revealedCount;
    }

    public ShotResult shoot(int r, int c) {
        updateTimers();

        int gw = config.gridWidth;
        int gh = config.gridHeight;
        if (r < 0 || r >= gh || c < 0 || c >= gw || awaitingReserveChoice || isGameOver()) {
            return null;
        }

        Player curP = getPlayer(currentPlayer);
        if (curP != null && curP.isEliminated()) {
            switchNextAvailablePlayer();
            if (isGameOver()) return null;
            curP = getPlayer(currentPlayer);
        }

        Cell targetCell = board.getGrid().getCell(r, c);
        if (targetCell == null) {
            return null;
        }

        int actor = currentPlayer;
        Player actorP = getPlayer(actor);
        String name = (actorP != null) ? actorP.getName() : "Joueur " + (actor + 1);

        if (targetCell.isRevealed()) {
            lastResult = new ShotResult(Outcome.ALREADY_REVEALED, 0, currentPlayer, "Case déjà jouée", false, r, c);
            return lastResult;
        }

        if (actorP != null && !actorP.isTimerStarted()) {
            actorP.setTimerStarted(true);
        }
        if (turnStartTimeMs < 0) {
            turnStartTimeMs = System.currentTimeMillis();
        }

        targetCell.setRevealed(true);
        DailyStat stat = getTodayStat();
        stat.shots++;

        if (actorP != null) {
            actorP.incrementShots();
        }

        Outcome outcome;
        int delta;
        boolean freeReplay;
        String msg;

        if (targetCell.hasShip()) {
            Ship ship = board.getShipAt(r, c);
            int rem = (ship != null) ? ship.hit() : 0;

            if (rem <= 0) {
                int len = (ship != null) ? ship.length : 1;
                outcome = Outcome.SUNK;
                delta = config.getScoreSunkForLength(len);
                freeReplay = config.replayOnSunk;
                if (actorP != null) {
                    actorP.incrementShipsSunk();
                    actorP.incrementShipsSunkForLength(len);
                }
                totalShipsSunk++;
                stat.shipsSunk++;
                int shipId = targetCell.getArtifactId();
                board.getSunkShipIds().add(shipId);
                board.revealShipCells(shipId);
                msg = name + " coule un bateau (" + len + " cases) ! (+" + delta + ")";
            } else {
                outcome = Outcome.HIT;
                delta = config.scoreHit;
                freeReplay = config.replayOnHit;
                msg = name + " touche un bateau ! (+" + delta + ")";
            }
        } else if (targetCell.hasMine()) {
            outcome = Outcome.MINE;
            delta = config.scoreMine;
            freeReplay = config.replayOnMine;
            stat.minesHit++;
            if (actorP != null) {
                actorP.incrementMinesHit();
            }
            Mine mine = board.getMinesMap().get(targetCell.getArtifactId());
            if (mine != null) {
                mine.trigger();
            }
            msg = name + " déclenche une mine ! (" + delta + ")";
        } else {
            outcome = Outcome.WATER;
            delta = config.scoreWater;
            freeReplay = config.replayOnWater;
            msg = name + " : dans l'eau (" + delta + ")";
        }

        if (config.playerNames != null && config.playerNames.length == 1) {
            freeReplay = true;
        }

        if (actorP != null) {
            actorP.addScore(delta);
        }
        stat.totalPoints += delta;

        updateTimers();

        if (isGameOver()) {
            turnStartTimeMs = -1L;
            awaitingReserveChoice = false;
        } else if (!freeReplay) {
            if (countActivePlayers() > 1) {
                if (actorP != null && actorP.getReserveMoves() > 0) {
                    awaitingReserveChoice = true;
                } else {
                    endTurnInternal();
                }
            } else {
                awaitingReserveChoice = false;
            }
        }

        lastResult = new ShotResult(outcome, delta, actor, msg, true, r, c);
        if (config.radar) {
            executeDiscoveryInternal(false, false);
        }
        return lastResult;
    }

    public ShotResult detectMine(int r, int c) {
        updateTimers();

        int gw = config.gridWidth;
        int gh = config.gridHeight;
        if (r < 0 || r >= gh || c < 0 || c >= gw || awaitingReserveChoice || isGameOver()) {
            return null;
        }

        Player curP = getPlayer(currentPlayer);
        if (curP != null && curP.isEliminated()) {
            switchNextAvailablePlayer();
            if (isGameOver()) return null;
            curP = getPlayer(currentPlayer);
        }

        Cell targetCell = board.getGrid().getCell(r, c);
        if (targetCell == null) {
            return null;
        }

        if (targetCell.isRevealed()) {
            lastResult = new ShotResult(Outcome.ALREADY_REVEALED, 0, currentPlayer, "Case déjà jouée", false, r, c);
            return lastResult;
        }

        int actor = currentPlayer;
        Player actorP = getPlayer(actor);

        if (actorP != null && !actorP.isTimerStarted()) {
            actorP.setTimerStarted(true);
        }
        if (turnStartTimeMs < 0) {
            turnStartTimeMs = System.currentTimeMillis();
        }

        if (actorP != null) {
            actorP.incrementShots();
        }

        String name = (actorP != null) ? actorP.getName() : "Joueur " + (actor + 1);

        Outcome outcome;
        int delta;
        String msg;
        boolean freeReplay;

        if (targetCell.hasMine()) {
            targetCell.setRevealed(true);
            outcome = Outcome.MINE_DETECTED;
            delta = config.scoreMineDetected;
            freeReplay = true;
            if (actorP != null) {
                actorP.incrementMinesDetected();
            }
            msg = name + " détecte une mine ! (" + (delta >= 0 ? "+" : "") + delta + " pts) - Rejoue !";
        } else {
            outcome = Outcome.WATER;
            delta = config.scoreMineDetectFailed;
            freeReplay = false;
            msg = name + " : échec détection mine (" + (delta >= 0 ? "+" : "") + delta + " pts)";
        }

        if (config.playerNames != null && config.playerNames.length == 1) {
            freeReplay = true;
        }

        if (actorP != null) {
            actorP.addScore(delta);
        }
        getTodayStat().totalPoints += delta;

        updateTimers();

        if (isGameOver()) {
            turnStartTimeMs = -1L;
            awaitingReserveChoice = false;
        } else if (!freeReplay) {
            if (countActivePlayers() > 1) {
                if (actorP != null && actorP.getReserveMoves() > 0) {
                    awaitingReserveChoice = true;
                } else {
                    endTurnInternal();
                }
            } else {
                awaitingReserveChoice = false;
            }
        }

        lastResult = new ShotResult(outcome, delta, actor, msg, true, r, c);
        if (config.radar) {
            executeDiscoveryInternal(false, false);
        }
        return lastResult;
    }

    public boolean executeDiscovery() {
        return executeDiscoveryInternal(!config.radar, true);
    }

    public boolean executeDiscoveryInternal(boolean applyPenalty, boolean updateLastResult) {
        updateTimers();
        Player curP = getPlayer(currentPlayer);
        if (isGameOver() || (applyPenalty && awaitingReserveChoice) || (curP != null && curP.isEliminated())) {
            return false;
        }

        int actor = currentPlayer;
        Player actorP = getPlayer(actor);
        String name = (actorP != null) ? actorP.getName() : "Joueur " + (actor + 1);
        int newlyRevealedCount = 0;
        int gw = config.gridWidth;
        int gh = config.gridHeight;

        boolean changed = true;
        while (changed) {
            changed = false;

            // 1. Règle A : Pour toute case touchée/révélée contenant un navire ou mine, dévoiler les 4 coins en diagonale
            for (int r = 0; r < gh; r++) {
                for (int c = 0; c < gw; c++) {
                    Cell cell = board.getGrid().getCell(r, c);
                    if (cell != null && cell.isRevealed() && (cell.hasShip() || cell.hasMine())) {
                        int added = revealDiagonalEmptyCells(r, c);
                        if (added > 0) {
                            newlyRevealedCount += added;
                            changed = true;
                        }
                    }
                }
            }

            // 2. Règle B & C : Déduction de l'orientation des navires et navires coulés
            for (Ship ship : board.getShipsMap().values()) {
                boolean isSunk = board.getSunkShipIds().contains(ship.getId());
                int revealedCellsCount = 0;
                for (Cell sc : ship.getOccupiedCells()) {
                    if (sc.isRevealed()) revealedCellsCount++;
                }

                if (isSunk) {
                    for (Cell sc : ship.getOccupiedCells()) {
                        int added = board.getGrid().revealAdjacentEmptyCells(sc.getRow(), sc.getCol());
                        if (added > 0) {
                            newlyRevealedCount += added;
                            changed = true;
                        }
                    }
                } else if (revealedCellsCount >= 2) {
                    for (Cell sc : ship.getOccupiedCells()) {
                        if (!sc.isRevealed()) continue;
                        int sr = sc.getRow();
                        int scol = sc.getCol();
                        if (ship.horizontal) {
                            for (int dr : new int[]{-1, 1}) {
                                Cell n = board.getGrid().getCell(sr + dr, scol);
                                if (n != null && !n.isRevealed() && n.isEmpty()) {
                                    n.setRevealed(true);
                                    newlyRevealedCount++;
                                    changed = true;
                                }
                            }
                        } else {
                            for (int dc : new int[]{-1, 1}) {
                                Cell n = board.getGrid().getCell(sr, scol + dc);
                                if (n != null && !n.isRevealed() && n.isEmpty()) {
                                    n.setRevealed(true);
                                    newlyRevealedCount++;
                                    changed = true;
                                }
                            }
                        }
                    }
                }
            }

            // 3. Règle D : Déductions sur cases vides
            for (int r = 0; r < gh; r++) {
                for (int c = 0; c < gw; c++) {
                    Cell cell = board.getGrid().getCell(r, c);
                    if (cell == null || !cell.isRevealed() || !cell.isEmpty()) continue;

                    int hazardCount = board.getGrid().countAdjacentHazards(r, c);
                    int knownHazards = board.getGrid().countKnownHazards(r, c);

                    if (hazardCount > 0 && knownHazards == hazardCount) {
                        int added = board.getGrid().revealAdjacentEmptyCells(r, c);
                        if (added > 0) {
                            newlyRevealedCount += added;
                            changed = true;
                        }
                    } else if (hazardCount == 0) {
                        int added = cascadeZeroCells(r, c);
                        if (added > 0) {
                            newlyRevealedCount += added;
                            changed = true;
                        }
                    }
                }
            }
        }

        if (applyPenalty) {
            int delta = config.scoreDiscovery;
            if (actorP != null) {
                actorP.addScore(delta);
            }
            getTodayStat().totalPoints += delta;

            if (updateLastResult) {
                lastResult = new ShotResult(
                        Outcome.WATER,
                        delta,
                        actor,
                        name + " utilise Découverte (" + newlyRevealedCount + " case(s) dévoilée(s), " + delta + " pts)",
                        false,
                        -1,
                        -1
                );
            }
        } else if (updateLastResult) {
            lastResult = new ShotResult(
                    Outcome.WATER,
                    0,
                    actor,
                    name + " utilise Découverte (" + newlyRevealedCount + " case(s) dévoilée(s))",
                    false,
                    -1,
                    -1
            );
        }

        return true;
    }

    public boolean isShipSunkAt(int r, int c) {
        return board.isShipSunkAt(r, c);
    }

    public Map<Integer, Ship> getShipsMap() {
        return board.getShipsMap();
    }

    public Ship getShipAt(int r, int c) {
        return board.getShipAt(r, c);
    }

    public ShotResult getLastResult() {
        return lastResult;
    }

    public boolean useReserveToReplay() {
        updateTimers();
        Player p = getPlayer(currentPlayer);
        if (isGameOver() || !awaitingReserveChoice || p == null || !p.decrementReserve()) {
            return false;
        }
        awaitingReserveChoice = false;
        turnStartTimeMs = System.currentTimeMillis();

        String name = p.getName();

        lastResult = new ShotResult(
                lastResult != null ? lastResult.outcome : Outcome.WATER,
                0,
                currentPlayer,
                name + " utilise 1 réserve (reste " + p.getReserveMoves() + ")",
                false,
                -1,
                -1
        );
        return true;
    }

    public void endTurn() {
        if (!awaitingReserveChoice) return;
        endTurnInternal();
    }

    private void endTurnInternal() {
        updateTimers();
        turnStartTimeMs = -1L;
        awaitingReserveChoice = false;
        switchNextAvailablePlayer();
    }

    private void switchNextAvailablePlayer() {
        if (countActivePlayers() == 0 || players.isEmpty()) return;
        int numPlayers = players.size();

        int next = (currentPlayer + 1) % numPlayers;
        for (int i = 0; i < numPlayers; i++) {
            Player p = getPlayer(next);
            if (p != null && !p.isEliminated()) {
                currentPlayer = next;
                if (p.isTimerStarted()) {
                    turnStartTimeMs = System.currentTimeMillis();
                } else {
                    turnStartTimeMs = -1L;
                }
                return;
            }
            next = (next + 1) % numPlayers;
        }
    }

    public boolean isGameOver() {
        if (totalShips > 0 && totalShipsSunk >= totalShips) {
            return true;
        }
        return countActivePlayers() == 0;
    }

    public boolean isPlayerEliminated(int idx) {
        Player p = getPlayer(idx);
        return p != null && p.isEliminated();
    }

    public int getShotsByPlayer(int idx) {
        Player p = getPlayer(idx);
        return p != null ? p.getShotsCount() : 0;
    }

    @SuppressWarnings("unused")
    public int getShipsSunkByPlayer(int idx) {
        Player p = getPlayer(idx);
        return p != null ? p.getShipsSunkCount() : 0;
    }

    public int getMinesHitByPlayer(int idx) {
        Player p = getPlayer(idx);
        return p != null ? p.getMinesHitCount() : 0;
    }

    public int getMinesDetectedByPlayer(int idx) {
        Player p = getPlayer(idx);
        return p != null ? p.getMinesDetectedCount() : 0;
    }

    public int getShipsSunkByPlayerPerLength(int idx, int length) {
        Player p = getPlayer(idx);
        return p != null ? p.getShipsSunkForLength(length) : 0;
    }

    public int getTotalShipsByLength(int length) {
        if (config.shipFleet == null) return 0;
        Integer count = config.shipFleet.get(length);
        return count != null ? count : 0;
    }

    public int getRemainingShipsByLength(int length) {
        int total = getTotalShipsByLength(length);
        int sunk = 0;
        for (Player p : players) {
            sunk += p.getShipsSunkForLength(length);
        }
        return Math.max(0, total - sunk);
    }

    @SuppressWarnings("unused")
    public int getTotalShips() { return totalShips; }
    @SuppressWarnings("unused")
    public int getTotalShipsSunk() { return totalShipsSunk; }

    public boolean isAwaitingReserveChoice() { return awaitingReserveChoice; }
    public GameConfig getConfig() { return config; }
    public Board getBoard() { return board; }

    public int getCell(int r, int c) {
        Cell cell = board.getGrid().getCell(r, c);
        return cell != null ? cell.getType() : EMPTY;
    }

    public boolean isRevealed(int r, int c) {
        Cell cell = board.getGrid().getCell(r, c);
        return cell != null && cell.isRevealed();
    }

    public int getCurrentPlayer() { return currentPlayer; }

    public int getReserve(int idx) {
        Player p = getPlayer(idx);
        return p != null ? p.getReserveMoves() : 0;
    }

    public int getScore(int idx) {
        Player p = getPlayer(idx);
        return p != null ? p.getScore() : 0;
    }

    public DailyStat getTodayStat() {
        return dailyStats.computeIfAbsent(todayKey(), k -> new DailyStat());
    }

    private String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public String formatTime(long ms) {
        long sec = Math.max(0, ms / 1000);
        long m = sec / 60;
        long s = sec % 60;
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    private String calculateWinnerString() {
        if (players.isEmpty()) {
            return "🏆 Fin de partie !";
        }
        if (players.size() == 1) {
            return "🏆 Score final : " + players.get(0).getScore() + " pts";
        }
        int maxScore = Integer.MIN_VALUE;
        List<Player> winners = new ArrayList<>();
        for (Player p : players) {
            if (p.getScore() > maxScore) {
                maxScore = p.getScore();
                winners.clear();
                winners.add(p);
            } else if (p.getScore() == maxScore) {
                winners.add(p);
            }
        }
        if (winners.size() == 1) {
            Player w = winners.get(0);
            return "🏆 Victoire : " + w.getName() + " (" + maxScore + " pts)";
        }
        return "🏆 Égalité (" + maxScore + " pts) !";
    }

    public List<String> getSummaryLines() {
        updateTimers();
        List<String> lines = new ArrayList<>();

        if (isGameOver()) {
            turnStartTimeMs = -1L;
            awaitingReserveChoice = false;

            boolean allSunk = (totalShips > 0 && totalShipsSunk >= totalShips);
            String reason = allSunk
                    ? "Tous les bateaux sont coulés !"
                    : "Temps écoulé (" + totalShipsSunk + "/" + totalShips + " bateaux coulés)";

            lines.add("PARTIE FINIE — " + reason);

            String winnerStr = calculateWinnerString();
            lines.add(winnerStr);

            return lines;
        }

        Player curP = getPlayer(currentPlayer);
        String curName = (curP != null) ? curP.getName() : "Joueur " + (currentPlayer + 1);

        lines.add(curName
                + (awaitingReserveChoice ? " (Rejouer ou Joueur suivant ?)" : ""));

        int p = currentPlayer;
        StringBuilder activeStr = new StringBuilder();
        activeStr.append("Score : ").append(getScore(p)).append(" pts")
                 .append("  |  Réserve : ").append(getReserve(p));

        if (isPlayerEliminated(p)) {
            activeStr.append(" (HORS TEMPS)");
        } else if (config.maxGameDurationSeconds > 0) {
            activeStr.append("  |  Temps : ").append(formatTime(getPlayerRemainingTimeMs(p)));
        } else {
            activeStr.append("  |  Temps : ").append(formatTime(getPlayerElapsedTimeMs(p)));
        }
        lines.add(activeStr.toString());

        lines.add("Bateaux coulés : " + totalShipsSunk + "/" + totalShips);

        if (lastResult != null) {
            lines.add(lastResult.message);
        }
        return lines;
    }

    public Map<String, DailyStat> getDailyStatsSnapshot() {
        return dailyStats;
    }

    public void loadDailyStats(Map<String, DailyStat> loadedStats) {
        dailyStats.clear();
        if (loadedStats != null) {
            dailyStats.putAll(loadedStats);
        }
    }

    public int getAdjacentHazardCount(int r, int c) {
        return board.getGrid().countAdjacentHazards(r, c);
    }

    public int countKnownHazards(int r, int c) {
        return board.getGrid().countKnownHazards(r, c);
    }

    public boolean canUseReserveToReplay() {
        Player p = getPlayer(currentPlayer);
        return !isGameOver() && awaitingReserveChoice
                && p != null && p.getReserveMoves() > 0 && !p.isEliminated();
    }
}