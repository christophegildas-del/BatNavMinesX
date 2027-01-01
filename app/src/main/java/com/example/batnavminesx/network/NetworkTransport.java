package com.example.batnavminesx.network;

public interface NetworkTransport {

    int STATE_NONE = 0;
    int STATE_LISTEN = 1;
    int STATE_CONNECTING = 2;
    int STATE_CONNECTED = 3;

    interface Listener {
        void onStateChanged(int state);
        void onPeerConnected(String peerName);
        void onMessageReceived(String message);
        void onError(String errorMessage);
    }

    void setListener(Listener listener);

    int getState();

    void sendMessage(String message);

    void stop();
}