package com.herdx.herdview;

import android.util.Log;

import androidx.annotation.NonNull;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.plugin.common.EventChannel;


/** FlutterAndroidVolumeKeydownPlugin */
public class FlutterAndroidR6TagPlugin implements FlutterPlugin, EventChannel.StreamHandler {
    /// The MethodChannel that will the communication between Flutter and native Android
    ///
    /// This local reference serves to register the plugin with the Flutter Engine and unregister it
    /// when the Flutter Engine is detached from the Activity
    public static EventChannel channel;
    public static EventChannel.EventSink r6tagSink;
    private static final String CHANNEL_STREAM = "r6_tagStream";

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
        r6tagSink = events;
    }

    @Override
    public void onCancel(Object arguments) {
        r6tagSink = null;
    }
}
