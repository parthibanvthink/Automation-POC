package com.herdx.herdview;


public interface UHFListener {
    void onRead(String tagsJson);

    void onConnect(boolean isConnected, int powerLevel);

}