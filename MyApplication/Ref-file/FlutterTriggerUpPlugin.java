package com.herdx.herdview;
import android.util.Log;
import androidx.annotation.NonNull;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.plugin.common.EventChannel;

/** FlutterAndroidVolumeKeyUPPlugin */
public class FlutterTriggerUpPlugin implements FlutterPlugin,EventChannel.StreamHandler {
    public static EventChannel channel;
    public static EventChannel.EventSink triggerSinkUp;
    private static final String CHANNEL_STREAM = "dart-tools.dev/triggerUp";

    @Override
    public void onAttachedToEngine(@NonNull FlutterPluginBinding flutterPluginBinding) {
        channel=new EventChannel(flutterPluginBinding.getBinaryMessenger(),CHANNEL_STREAM);
        channel.setStreamHandler(this);
    }

    @Override
    public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
        channel.setStreamHandler(null);
    }

    @Override
    public void onListen(Object arguments, EventChannel.EventSink events) {
        triggerSinkUp=events;
    }

    @Override
    public void onCancel(Object arguments) {
        triggerSinkUp=null;
    }
}