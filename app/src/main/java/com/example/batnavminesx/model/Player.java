package com.example.batnavminesx.model;

import java.io.Serializable;

public class Player implements Serializable {

    private final int index;
    private String name;
    private int score;
    private int reserveMoves;
    private int shotsCount;
    private int minesHitCount;
    private int minesDetectedCount;
    private int shipsSunkCount;
    private int[] shipsSunkPerLength;
    private long accumulatedTimeMs;
    private boolean timerStarted;
    private boolean eliminated;

    public Player(int index, String name, int initialReserve, int maxShipLength) {
        this.index = index;
        this.name = (name != null && !name.trim().isEmpty()) ? name : "Joueur " + (index + 1);
        reset(initialReserve, maxShipLength);
    }

    public void reset(int initialReserve, int maxShipLength) {
        this.score = 0;
        this.reserveMoves = initialReserve;
        this.shotsCount = 0;
        this.minesHitCount = 0;
        this.minesDetectedCount = 0;
        this.shipsSunkCount = 0;
        this.shipsSunkPerLength = new int[Math.max(6, maxShipLength + 1)];
        this.accumulatedTimeMs = 0L;
        this.timerStarted = false;
        this.eliminated = false;
    }

    public int getIndex() {
        return index;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = (name != null && !name.trim().isEmpty()) ? name : "Joueur " + (index + 1);
    }

    public int getScore() {
        return score;
    }

    public void addScore(int delta) {
        this.score += delta;
    }

    public int getReserveMoves() {
        return reserveMoves;
    }

    public void setReserveMoves(int reserveMoves) {
        this.reserveMoves = reserveMoves;
    }

    public boolean decrementReserve() {
        if (reserveMoves > 0) {
            reserveMoves--;
            return true;
        }
        return false;
    }

    public int getShotsCount() {
        return shotsCount;
    }

    public void incrementShots() {
        this.shotsCount++;
    }

    public int getMinesHitCount() {
        return minesHitCount;
    }

    public void incrementMinesHit() {
        this.minesHitCount++;
    }

    public int getMinesDetectedCount() {
        return minesDetectedCount;
    }

    public void incrementMinesDetected() {
        this.minesDetectedCount++;
    }

    public int getShipsSunkCount() {
        return shipsSunkCount;
    }

    public void incrementShipsSunk() {
        this.shipsSunkCount++;
    }

    public int getShipsSunkForLength(int length) {
        if (length < 0 || length >= shipsSunkPerLength.length) return 0;
        return shipsSunkPerLength[length];
    }

    public void incrementShipsSunkForLength(int length) {
        if (length >= 0 && length < shipsSunkPerLength.length) {
            shipsSunkPerLength[length]++;
        }
    }

    public long getAccumulatedTimeMs() {
        return accumulatedTimeMs;
    }

    public void addAccumulatedTimeMs(long deltaMs) {
        this.accumulatedTimeMs += deltaMs;
    }

    public boolean isTimerStarted() {
        return timerStarted;
    }

    public void setTimerStarted(boolean timerStarted) {
        this.timerStarted = timerStarted;
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }
}