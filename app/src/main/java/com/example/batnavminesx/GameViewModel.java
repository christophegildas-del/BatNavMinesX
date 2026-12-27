package com.example.batnavminesx;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.batnavminesx.bluetooth.BluetoothManagerService;
import com.example.batnavminesx.model.GameParams;

import org.json.JSONException;
import org.json.JSONObject;

public class GameViewModel extends ViewModel {
    private final MutableLiveData<Long> configVersion = new MutableLiveData<>(0L);
    private GameEngine engine;

    private final BluetoothManagerService bluetoothService = new BluetoothManagerService();
    private boolean isBluetoothMode = false;
    private int localPlayerIndex = -1; // -1 = 1 seul tel, 0 = Hôte (J1), 1 = Client (J2)

    public GameViewModel() {
        bluetoothService.setListener(new BluetoothManagerService.BluetoothEventListener() {
            @Override
            public void onStateChanged(int state) {
                notifyConfigUpdated();
            }

            @Override
            public void onDeviceConnected(String deviceName) {
                if (localPlayerIndex == 0 && engine != null) {
                    // Send initial configuration from Host (P1) to Client (P2)
                    GameConfig cfg = engine.getConfig();
                    cfg.syncParamsFromFields();
                    try {
                        JSONObject obj = new JSONObject();
                        obj.put("action", "CONFIG");
                        obj.put("seed", engine.getCurrentSeed());
                        obj.put("params", cfg.params.toJson());
                        obj.put("p1", cfg.playerNames[0]);
                        obj.put("p2", (cfg.playerNames.length > 1) ? cfg.playerNames[1] : "Joueur 2");
                        bluetoothService.sendMessage(obj.toString());
                    } catch (JSONException ignored) {}
                }
                notifyConfigUpdated();
            }

            @Override
            public void onMessageReceived(String message) {
                handleBluetoothMessage(message);
            }

            @Override
            public void onError(String errorMessage) {
                notifyConfigUpdated();
            }
        });
    }

    private void handleBluetoothMessage(String message) {
        if (message == null || message.trim().isEmpty()) return;
        try {
            JSONObject obj = new JSONObject(message);
            String action = obj.optString("action", "");

            switch(action) {
                case "CONFIG" : {
                    long seed = obj.optLong("seed", System.currentTimeMillis());
                    String p1 = obj.optString("p1", "Joueur 1");
                    String p2 = obj.optString("p2", "Joueur 2");
                    JSONObject paramsObj = obj.optJSONObject("params");

                    if (engine != null) {
                        GameConfig cfg = engine.getConfig();
                        if (paramsObj != null) {
                            cfg.params = GameParams.fromJson(paramsObj);
                            cfg.syncFieldsFromParams();
                        }
                        if (cfg.playerNames != null && cfg.playerNames.length > 1) {
                            cfg.playerNames[0] = p1;
                            cfg.playerNames[1] = p2;
                        } else {
                            cfg.playerNames = new String[]{p1, p2};
                            cfg.numPlayers = 2;
                        }
                        engine.newGame(seed);
                    }
                    notifyConfigUpdated();}
                    break;

                case "SHOOT" : {
                    int r = obj.optInt("r", -1);
                    int c = obj.optInt("c", -1);
                    if (engine != null && r >= 0 && c >= 0) {
                        engine.shoot(r, c);
                    }
                    notifyConfigUpdated();}
                    break;

                case "REPLAY" : {
                    if (engine != null) {
                        engine.useReserveToReplay();
                    }
                    notifyConfigUpdated();}
                    break;

                case "END_TURN" : {
                    if (engine != null) {
                        engine.endTurn();
                    }
                    notifyConfigUpdated(); }
                    break;

                case "DISCOVERY" : {
                    if (engine != null) {
                        engine.executeDiscovery();
                    }
                    notifyConfigUpdated(); }
                    break;

                case "DETECT_MINE" : {
                    int r = obj.optInt("r", -1);
                    int c = obj.optInt("c", -1);
                    if (engine != null && r >= 0 && c >= 0) {
                        engine.detectMine(r, c);
                    }
                    notifyConfigUpdated(); }
                    break;

                case "NEW_GAME" : {
                    long seed = obj.optLong("seed", System.currentTimeMillis());
                    if (engine != null) {
                        engine.newGame(seed);
                    }
                    notifyConfigUpdated(); }
                    break;
            }
        } catch (JSONException ignored) {}
    }

    public LiveData<Long> getConfigVersion() {
        return configVersion;
    }

    public synchronized GameEngine getEngine(Context context) {
        if (engine == null) {
            GameConfig cfg = GameConfig.load(context);
            engine = new GameEngine(cfg);
            engine.loadDailyStats(com.example.batnavminesx.StatsStorage.load(context));
        }
        return engine;
    }

    public synchronized void reloadGame(Context context) {
        GameConfig cfg = GameConfig.load(context);
        engine = new GameEngine(cfg);
        engine.loadDailyStats(com.example.batnavminesx.StatsStorage.load(context));
        notifyConfigUpdated();

        if (isBluetoothMode && localPlayerIndex == 0 && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            sendNewGame(engine.getCurrentSeed());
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
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendReplay() {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "REPLAY");
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendEndTurn() {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "END_TURN");
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendDiscovery() {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "DISCOVERY");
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
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void sendNewGame(long seed) {
        if (isBluetoothMode && bluetoothService.getState() == BluetoothManagerService.STATE_CONNECTED) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("action", "NEW_GAME");
                obj.put("seed", seed);
                bluetoothService.sendMessage(obj.toString());
            } catch (JSONException ignored) {}
        }
    }

    public void notifyConfigUpdated() {
        Long current = configVersion.getValue();
        configVersion.setValue((current == null ? 0L : current) + 1L);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        bluetoothService.stop();
    }
}