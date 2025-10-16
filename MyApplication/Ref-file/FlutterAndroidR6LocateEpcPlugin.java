package com.herdx.herdview;

import android.util.Log;

import androidx.annotation.NonNull;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.plugin.common.EventChannel;

public class FlutterAndroidR6LocateEpcPlugin implements FlutterPlugin, EventChannel.StreamHandler {
    public static EventChannel channel;
    public static EventChannel.EventSink r6eventSink;
    private static final String CHANNEL_STREAM = "r6_locationStream";

    @Override
    public void onAttachedToEngine(@NonNull FlutterPluginBinding flutterPluginBinding) {
        channel = new EventChannel(flutterPluginBinding.getBinaryMessenger(), CHANNEL_STREAM);
        channel.setStreamHandler(this);
    }

    @Override
    public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
        channel.setStreamHandler(null);
    }

    @Override
    public void onListen(Object arguments, EventChannel.EventSink events) {
        r6eventSink = events;
    }

    @Override
    public void onCancel(Object arguments) {
        r6eventSink = null;
    }

}
