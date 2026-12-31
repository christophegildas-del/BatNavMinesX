package com.example.batnavminesx;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.batnavminesx.bluetooth.BluetoothManagerService;
import com.example.batnavminesx.model.Cell;
import com.example.batnavminesx.model.GameParams;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class GameViewModel extends ViewModel {
    private static final String TAG = "BT_SYNC";

    private final MutableLiveData<Long> configVersion = new MutableLiveData<>(0L);
    private final MutableLiveData<Integer> bluetoothState = new MutableLiveData<>(BluetoothManagerService.STATE_NONE);
    private final MutableLiveData<String> bluetoothError = new MutableLiveData<>(null);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private GameEngine engine;
    private GameConfig remoteSessionConfig; // En mémoire uniquement (jamais sauvegardé sur disque)
    private long pendingRemoteSeed = -1L;
    private boolean hasPendingRemoteConfig = false;

    private final BluetoothManagerService bluetoothService = new BluetoothManagerService();
    private boolean isBluetoothMode = false;
    private int localPlayerIndex = -1; // -1 = local, 0 = Hôte (J1), 1 = Client (J2)

    public interface BluetoothUiListener {
        void onStateChanged(int state);
        void onDeviceConnected(String deviceName);
        void onError(String errorMessage);
    }

    private BluetoothUiListener uiListener;

    public GameViewModel() {
        bluetoothService.setListener(new BluetoothManagerService.BluetoothEventListener() {
            @Override
            public void onStateChanged(int state) {
                Log.d(TAG, "onStateChanged state=" + state + " role=" + localPlayerIndex);
                bluetoothState.setValue(state);
                if (uiListener != null) {
                    uiListener.onStateChanged(state);
                }
                notifyConfigUpdated();
            }

            @Override
            public void onDeviceConnected(String deviceName) {
                Log.d(TAG, "onDeviceConnected device=" + deviceName + " role=" + localPlayerIndex);
                if (localPlayerIndex == 0 && engine != null) {
                    sendConfig(engine.getCurrentSeed());
                }
                if (uiListener != null) {
                    uiListener.onDeviceConnected(deviceName);
                }
                notifyConfigUpdated();
            }

            @Override
            public void onMessageReceived(String message) {
                handleBluetoothMessage(message);
            }

            @Override
            public void onError(String errorMessage) {
                Log.e(TAG, "onError msg=" + errorMessage + " role=" + localPlayerIndex);
                bluetoothError.setValue(errorMessage);
                if (uiListener != null) {
                    uiListener.onError(errorMessage);
                }
                notifyConfigUpdated();
            }
        });
    }

    public void setBluetoothUiListener(BluetoothUiListener listener) {
        this.uiListener = listener;
    }

    public LiveData<Integer> getBluetoothState() {
        return bluetoothState;
    }

    public LiveData<String> getBluetoothError() {
        return bluetoothError;
    }

    private String describeCell(int r, int c) {
        if (engine == null) return "engine=null";
        try {
            if (engine.getBoard() == null || engine.getBoard().getGrid() == null) return "grid=null";
            Cell cell = engine.getBoard().getGrid().getCell(r, c);
            if (cell == null) return "cell=null";
            return "type=" + cell.getType()
                    + ",revealed=" + cell.isRevealed()
                    + ",artId=" + cell.getArtifactId();
        } catch (Throwable t) {
            return "err=" + t.getMessage();
        }
    }

    private String describeEngineState() {
        if (engine == null) return "engine=null";
        try {
            GameConfig cfg = engine.getConfig();
            String dims = (cfg != null) ? (cfg.gridWidth + "x" + cfg.gridHeight) : "?";
            return "seed=" + engine.getCurrentSeed()
                    + ",player=" + engine.getCurrentPlayer()
                    + ",dims=" + dims
                    + ",lastRes=" + engine.getLastResult();
        } catch (Throwable t) {
            return "stateErr=" + t.getMessage();
        }
    }

    private void handleBluetoothMessage(String message) {
        if (message == null || message.trim().isEmpty()) return;
        Log.d(TAG, "RX role=" + localPlayerIndex + " raw=" + message);
        try {
            JSONObject obj = new JSONObject(message);
            String action = obj.optString("action", "");

            switch (action) {
                case "CONFIG": {
                    long seed = obj.optLong("seed", System.currentTimeMillis());
                    String p1 = obj.optString("p1", "Joueur 1");
                    String p2 = obj.optString("p2", "Joueur 2");
                    JSONObject paramsObj = obj.optJSONObject("params");
                    JSONArray colorsArr = obj.optJSONArray("colors");
                    Log.d(TAG, "RX CONFIG seed=" + seed + " p1=" + p1 + " p2=" + p2
                            + " params=" + (paramsObj != null ? paramsObj.toString() : "null"));
                    applyRemoteConfig(seed, p1, p2, paramsObj, colorsArr);
                    Log.d(TAG, "AFTER CONFIG " + describeEngineState());
                    break;
                }

                case "START_GAME":
                case "NEW_GAME": {
                    long seed = obj.optLong("seed", System.currentTimeMillis());
                    if (engine != null) {
                        engine.newGame(seed);
                    }
                    Log.d(TAG, "RX " + action + " seed=" + seed + " -> " + describeEngineState());
                    notifyConfigUpdated();
                    break;
                }

                case "SHOOT": {
                    int r = obj.optInt("r", -1);
                    int c = obj.optInt("c", -1);
                    String before = describeCell(r, c);
                    if (engine != null && r >= 0 && c >= 0) {
                        engine.shoot(r, c);
                    }
                    String after = describeCell(r, c);
                    Log.d(TAG, "RX SHOOT (" + r + "," + c + ") role=" + localPlayerIndex
                            + " before=[" + before + "] after=[" + after + "] " + describeEngineState());
                    notifyConfigUpdated();
                    break;
                }

                case "REPLAY": {
                    if (engine != null) {
                        engine.useReserveToReplay();
                    }
                    Log.d(TAG, "RX REPLAY -> " + describeEngineState());
                    notifyConfigUpdated();
                    break;
                }

                case "END_TURN": {
                    if (engine != null) {
                        engine.endTurn();
                    }
                    Log.d(TAG, "RX END_TURN -> " + describeEngineState());
                    notifyConfigUpdated();
                    break;
                }

                case "DISCOVERY": {
                    if (engine != null) {
                        engine.executeDiscovery();
                    }
                    Log.d(TAG, "RX DISCOVERY -> " + describeEngineState());
                    notifyConfigUpdated();
                    break;
                }

                case "DETECT_MINE": {
                    int r = obj.optInt("r", -1);
                    int c = obj.optInt("c", -1);
                    String before = describeCell(r, c);
                    if (engine != null && r >= 0 && c >= 0) {
                        engine.detectMine(r, c);
                    }
                    String after = describeCell(r, c);
                    Log.d(TAG, "RX DETECT_MINE (" + r + "," + c + ") role=" + localPlayerIndex
                            + " before=[" + before + "] after=[" + after + "] " + describeEngineState());
                    notifyConfigUpdated();
                    break;
                }
            }
        } catch (JSONException e) {
            Log.e(TAG, "RX JSON error: " + e.getMessage(), e);
        }
    }

    private void applyRemoteConfig(long seed, String p1, String p2,
                                   JSONObject paramsObj, JSONArray colorsArr) {
        GameConfig base = (engine != null) ? engine.getConfig() : GameConfig.createDefault();
        GameConfig sessionCfg = new GameConfig();
        sessionCfg.numPlayers = 2;
        sessionCfg.silent = base.silent;
        sessionCfg.trialMode = base.trialMode;
        sessionCfg.showGridAxis = base.showGridAxis;

        if (paramsObj != null) {
            sessionCfg.params = GameParams.fromJson(paramsObj);
        } else {
            base.syncParamsFromFields();
            try {
                sessionCfg.params = GameParams.fromJson(base.params.toJson());
            } catch (JSONException e) {
                sessionCfg.params = GameParams.createDefault();
            }
        }
        sessionCfg.syncFieldsFromParams();

        String safeP1 = (p1 == null || p1.trim().isEmpty()) ? "Joueur 1" : p1.trim();
        String safeP2 = (p2 == null || p2.trim().isEmpty()) ? "Joueur 2" : p2.trim();
        sessionCfg.playerNames = new String[]{safeP1, safeP2};

        if (colorsArr != null && colorsArr.length() >= 2) {
            sessionCfg.playerColors = new int[]{
                    colorsArr.optInt(0, Color.rgb(14, 165, 233)),
                    colorsArr.optInt(1, Color.rgb(220, 38, 38))
            };
        } else if (base.playerColors != null && base.playerColors.length >= 2) {
            sessionCfg.playerColors = new int[]{base.playerColors[0], base.playerColors[1]};
        }

        this.remoteSessionConfig = sessionCfg;
        this.pendingRemoteSeed = seed;
        this.hasPendingRemoteConfig = true;

        this.engine = new GameEngine(sessionCfg);
        this.engine.newGame(seed);
        Log.d(TAG, "applyRemoteConfig memory-only dims=" + sessionCfg.gridWidth + "x" + sessionCfg.gridHeight
                + " seed=" + seed + " names=" + safeP1 + "/" + safeP2);
        notifyConfigUpdated();
    }

    public LiveData<Long> getConfigVersion() {
        return configVersion;
    }

    public synchronized GameEngine getEngine(Context context) {
        if (engine == null) {
            GameConfig cfg = (hasPendingRemoteConfig && remoteSessionConfig != null)
                    ? remoteSessionConfig
                    : GameConfig.load(context);
            engine = new GameEngine(cfg);
            engine.loadDailyStats(StatsStorage.load(context));
            if (hasPendingRemoteConfig && pendingRemoteSeed != -1L) {
                engine.newGame(pendingRemoteSeed);
                hasPendingRemoteConfig = false;
                pendingRemoteSeed = -1L;
            }
            Log.d(TAG, "getEngine created -> " + describeEngineState());
        }
        return engine;
    }

    public synchronized void reloadGame(Context context) {
        if (isBluetoothMode && localPlayerIndex == 1 && remoteSessionConfig != null) {
            engine = new GameEngine(remoteSessionConfig);
            if (pendingRemoteSeed != -1L) {
                engine.newGame(pendingRemoteSeed);
            }
            Log.d(TAG, "reloadGame client kept remote session -> " + describeEngineState());
            notifyConfigUpdated();
            return;
        }

        remoteSessionConfig = null;
        hasPendingRemoteConfig = false;
        pendingRemoteSeed = -1L;

        GameConfig cfg = GameConfig.load(context);
        engine = new GameEngine(cfg);
        engine.loadDailyStats(StatsStorage.load(context));
        Log.d(TAG, "reloadGame local -> " + describeEngineState());
        notifyConfigUpdated();

        if (isBluetoothMode && localPlayerIndex == 0
                && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            sendConfig(engine.getCurrentSeed());
        }
    }

    public BluetoothManagerService getBluetoothService() {
        return bluetoothService;
    }

    public boolean isBluetoothMode() {
        return isBluetoothMode;
    }

    public void setBluetoothMode(boolean isBt) {
        this.isBluetoothMode = isBt;
        if (!isBt) {
            remoteSessionConfig = null;
            hasPendingRemoteConfig = false;
            pendingRemoteSeed = -1L;
            bluetoothService.stop();
            localPlayerIndex = -1;
        }
    }

    public int getLocalPlayerIndex() {
        return isBluetoothMode ? localPlayerIndex : -1;
    }

    public void setLocalPlayerIndex(int index) {
        this.localPlayerIndex = index;
    }

    public void sendShoot(int r, int c) {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "SHOOT");
                obj.put("r", r);
                obj.put("c", c);
                String payload = obj.toString();
                Log.d(TAG, "TX SHOOT (" + r + "," + c + ") role=" + localPlayerIndex
                        + " cell=[" + describeCell(r, c) + "] " + describeEngineState());
                bluetoothService.sendMessage(payload);
            } catch (JSONException ignored) {}
        }
    }

    public void sendReplay() {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "REPLAY");
                Log.d(TAG, "TX REPLAY role=" + localPlayerIndex + " " + describeEngineState());
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendEndTurn() {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "END_TURN");
                Log.d(TAG, "TX END_TURN role=" + localPlayerIndex + " " + describeEngineState());
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendDiscovery() {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "DISCOVERY");
                Log.d(TAG, "TX DISCOVERY role=" + localPlayerIndex + " " + describeEngineState());
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendDetectMine(int r, int c) {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "DETECT_MINE");
                obj.put("r", r);
                obj.put("c", c);
                String payload = obj.toString();
                Log.d(TAG, "TX DETECT_MINE (" + r + "," + c + ") role=" + localPlayerIndex
                        + " cell=[" + describeCell(r, c) + "] " + describeEngineState());
                bluetoothService.sendMessage(payload);
            } catch (JSONException ignored) {}
        }
    }

    public void sendNewGame(long seed) {
        if (isBluetoothMode && localPlayerIndex == 0
                && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            sendConfig(seed);
        }
    }

    private void sendConfig(long seed) {
        if (engine == null) return;
        try {
            GameConfig cfg = engine.getConfig();
            cfg.syncParamsFromFields();
            JSONObject obj = new JSONObject();
            obj.put("action", "CONFIG");
            obj.put("seed", seed);
            obj.put("params", cfg.params.toJson());
            obj.put("p1", (cfg.playerNames != null && cfg.playerNames.length > 0) ? cfg.playerNames[0] : "Joueur 1");
            obj.put("p2", (cfg.playerNames != null && cfg.playerNames.length > 1) ? cfg.playerNames[1] : "Joueur 2");
            JSONArray colorsArr = new JSONArray();
            if (cfg.playerColors != null) {
                for (int col : cfg.playerColors) colorsArr.put(col);
            }
            obj.put("colors", colorsArr);
            String payload = obj.toString();
            Log.d(TAG, "TX CONFIG seed=" + seed + " dims=" + cfg.gridWidth + "x" + cfg.gridHeight + " raw=" + payload);
            bluetoothService.sendMessage(payload);
        } catch (JSONException ignored) {}
    }

    public void sendStartGame(long seed) {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "START_GAME");
                obj.put("seed", seed);
                Log.d(TAG, "TX START_GAME seed=" + seed + " role=" + localPlayerIndex);
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void notifyConfigUpdated() {
        Long current = configVersion.getValue();
        long next = (current == null ? 0L : current) + 1L;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            configVersion.setValue(next);
        } else {
            mainHandler.post(() -> configVersion.setValue(next));
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        bluetoothService.stop();
    }
}