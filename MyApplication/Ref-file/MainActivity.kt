package com.herdx.herdviewnewapp

//import android.media.SoundPool
import android.util.Log
import android.view.KeyEvent
import com.herdx.herdview.FlutterAndroidLocateEpcPlugin
import com.herdx.herdview.FlutterAndroidLocateEpcPlugin.eventSink
import com.herdx.herdview.FlutterAndroidR6LocateEpcPlugin
import com.herdx.herdview.FlutterAndroidR6LocateEpcPlugin.r6eventSink
import com.herdx.herdview.FlutterAndroidR6TagPlugin
import com.herdx.herdview.FlutterAndroidTagPlugin
import com.herdx.herdview.FlutterTriggerPlugin
import com.herdx.herdview.FlutterTriggerPlugin.triggerSink
import com.herdx.herdview.FlutterTriggerUpPlugin
import com.herdx.herdview.FlutterTriggerUpPlugin.triggerSinkUp
import com.herdx.herdview.Flutterr6TriggerDownPlugin
import com.herdx.herdview.Flutterr6TriggerUpPlugin
import com.herdx.herdview.R6UHFHelper
import com.herdx.herdview.UHFHelper
import com.herdx.herdview.UHFListener
import com.rscja.deviceapi.RFIDWithUHFBLE
import com.rscja.deviceapi.RFIDWithUHFUART
import com.rscja.deviceapi.interfaces.IUHF
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.FlutterPlugin.FlutterPluginBinding
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugins.GeneratedPluginRegistrant
import io.reactivex.subjects.PublishSubject

/// running on ui thread need to fix so that wont freez

class MainActivity : FlutterActivity(), MethodChannel.MethodCallHandler, FlutterPlugin {

    private val METHOD_CHANNEL = "uhf_devices"
    private val CHANNEL = "getLocation"
    private val CHANNEL_STREAM = "dart-tools.dev/flutter_android_volume"
    private val R6CHANNEL_STREAM="r6_locationStream"
    private val TRIGGER_STREAM = "dart-tools.dev/trigger"
    private val TRIGGER_STREAM_UP = "dart-tools.dev/triggerUp"
    private val TAG_STREAM = "dart-tools.dev/tag"
    private val R6_TAG_STREAM = "r6_tagStream"
    private val R6_TRIGGER_UP = "r6_triggerUp"
    private val R6_TRIGGER_DOWN = "r6_triggerDown"
//    private var isStart = false
    var mReader: RFIDWithUHFUART? = null
    private var uhfListener: UHFListener? = null
    private val flutterAndroidLocateEpcPlugin: FlutterAndroidLocateEpcPlugin =
        FlutterAndroidLocateEpcPlugin()
    private val flutterAndroidR6LocateEpcPlugin: FlutterAndroidR6LocateEpcPlugin=FlutterAndroidR6LocateEpcPlugin()
    private val flutterAndroidTagPlugin: FlutterAndroidTagPlugin = FlutterAndroidTagPlugin()
    private val flutterAndroidR6TagPlugin: FlutterAndroidR6TagPlugin = FlutterAndroidR6TagPlugin()
    private val flutterTriggerPlugin: FlutterTriggerPlugin = FlutterTriggerPlugin()
    private val flutterTriggerUpPlugin: FlutterTriggerUpPlugin = FlutterTriggerUpPlugin()
    private val flutterr6TriggerUpPlugin: Flutterr6TriggerUpPlugin = Flutterr6TriggerUpPlugin()
    private val flutterr6TriggerDownPlugin: Flutterr6TriggerDownPlugin =
        Flutterr6TriggerDownPlugin()
    var uhf = RFIDWithUHFBLE.getInstance()


    //    private val tagList: HashMap<String, EPC>? = null
    private val tagsStatus: PublishSubject<String> = PublishSubject.create<String>()

    override fun onAttachedToEngine(flutterPluginBinding: FlutterPluginBinding) {
        val channel = MethodChannel(flutterPluginBinding.binaryMessenger, "uhf_devices")
        channel.setMethodCallHandler(this)
        this.initUHF()
        this.setUhfListener(object : UHFListener {
            override fun onRead(tagsJson: String?) {
                if (tagsJson != null) tagsStatus.onNext(tagsJson)
            }

            override fun onConnect(isConnected: Boolean, powerLevel: Int) {

            }
        })
    }

    override fun onDetachedFromEngine(binding: FlutterPluginBinding) {

    }

    private fun setUhfListener(uhfListener: UHFListener) {
        this.uhfListener = uhfListener
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == 293 && triggerSink != null) {
            triggerSink.success(true)
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == 293 && triggerSinkUp != null) {
            triggerSinkUp.success(true)
        }
        return super.onKeyUp(keyCode, event)
    }


    fun initUHF(): Boolean {
        mReader = try {
            RFIDWithUHFUART.getInstance()
        } catch (ex: Exception) {
            return false
        }
        if (mReader != null) {
            isStart = false
            mReader!!.free()
            return mReader!!.init()
        }
        return true
    }


    private fun startLocation(epc: String?): Boolean {
        UHFHelper.getInstance().mReader!!.setPower(29)
        val result: Boolean = UHFHelper.getInstance().mReader!!.startLocation(
            applicationContext,
            epc,
            IUHF.Bank_EPC,
            32
        ) { Value: Int, b: Boolean ->
            if (eventSink != null) {

                eventSink.success(Value)
            }
        }
        return result
    }

    private fun r6startLocation(epc: String?): Boolean {
        R6UHFHelper.getInstance().uhf!!.setPower(29)
        val result: Boolean = R6UHFHelper.getInstance().uhf!!.startLocation(
            applicationContext,
            epc,
            IUHF.Bank_EPC,
            32
        ) { Value: Int, b: Boolean ->
            if (r6eventSink != null) {
                r6eventSink.success(Value)
            }
        }
        return result
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        GeneratedPluginRegistrant.registerWith(flutterEngine);
        MethodChannel(
            flutterEngine.dartExecutor,
            METHOD_CHANNEL
        ).setMethodCallHandler { call, result ->
            UHFHelper.getInstance().init()
            RFIDWithUHFBLE.getInstance().init(context)
            R6UHFHelper.getInstance().init()
            Log.d("METHODDDDDDDDDDDDDD", call.method)
            Log.d("METHODDDDDDDDDDDDDD", R6UHFHelper.getInstance().connectionStatus())
            if (call.method == "connect") {
                EventChannel(
                    flutterEngine.dartExecutor.binaryMessenger,
                    TRIGGER_STREAM
                ).setStreamHandler(flutterTriggerPlugin)
                result.success(UHFHelper.getInstance().connect())
            } else if (call.method == "connectR6UHF") {
                val name = call.argument<String>("DeviceId")
                RFIDWithUHFBLE.getInstance().connect(name)
                EventChannel(
                    flutterEngine.dartExecutor.binaryMessenger,
                    R6_TRIGGER_DOWN
                ).setStreamHandler(flutterr6TriggerDownPlugin)
                result.success(true)
            } else if (call.method == "isConnected") {
                RFIDWithUHFBLE.getInstance().isWorking()
            } 
            else if (call.method == "isWorking") {
                result.success(RFIDWithUHFBLE.getInstance().isWorking)
                result.success(result);
            }
            else if(call.method == "r6_isConnected"){
                result.success(R6UHFHelper.getInstance().isWorking())
            }
            else if (call.method == "r6_disconnected") {
                R6UHFHelper.getInstance().disconnect();
            }
            else if (call.method == "disconnect") {
                RFIDWithUHFBLE.getInstance().isWorking()
            } else if (call.method == "getLocation") {
                val powerLevel = call.argument<String>("value")
                result.success(startLocation(powerLevel))
            } else if (call.method == "r6_connectedStatus"){
                result.success(R6UHFHelper.getInstance().connectionStatus())
            }else if (call.method == "r6_getLocation") {
                val epcValue = call.argument<String>("tagValue")
                result.success(r6startLocation(epcValue))
            } else if (call.method == "stopLocation") {
                result.success(UHFHelper.getInstance().stopLocation())
            } else if (call.method == "r6_stopLocation") {
                result.success(R6UHFHelper.getInstance().r6stopLocation())
            } else if (call.method == "startTags") {
                result.success(UHFHelper.getInstance().start(false))
            } else if (call.method == "r6_startTags") {
                result.success(R6UHFHelper.getInstance().r6ContinuousStart(true))
            } else if (call.method == "startSingle") {
                result.success(UHFHelper.getInstance().start(true))
            } else if (call.method == "stopTags") {
                isStart = false
                result.success(UHFHelper.getInstance().stop())
            } else if (call.method == "r6_startSingle") {
                result.success(R6UHFHelper.getInstance().r6SingleStart(true))
            } else if (call.method == "r6_stopTags") {
                result.success(R6UHFHelper.getInstance().stopInventory())
            } else if (call.method == "setPower") {
                val powerLevel = call.argument<Int>("value")
                UHFHelper.getInstance().setPowerLevel(powerLevel.toString())
                result.success(true)
            } else if (call.method == "r6_setPower") {
                val r6powerLevel = call.argument<Int>("r6PowerValue")
                R6UHFHelper.getInstance().r6setPowerLevel(r6powerLevel.toString())
                result.success(true)
            } else if (call.method == "stop") {
                result.success(UHFHelper.getInstance().close())
            } else if (call.method == "close") {
                R6UHFHelper.getInstance().close()
            } else if (call.method == "r6_getBatteryLevel") {
                var btstatus = uhf.getBattery()
                result.success(btstatus)
            }
            else if (call.method == "setConnectionStatusCallback") {
                val name = call.argument<String>("DeviceId")
                R6UHFHelper.getInstance().setConnectionStatusCallback(name)
            }
            else if(call.method=="r6_getTemperatureLevel"){
            var tempValue=uhf.temperature
                result.success(tempValue)
            }else if(call.method=="r6GetFirmwareVersion"){
          var firmware=  uhf.version?.trim()?.replace(Regex("[^\\x20-\\x7E]"), "");
                result.success(firmware)
            } else if(call.method=="r6_soundDisable"){
                val soundDisable=uhf.setBeep(false);
              result.success(soundDisable);
            }else if(call.method=="r6_soundEnable"){
                val soundEnabled=uhf.setBeep(true)
               result.success(soundEnabled);
            }

            EventChannel(
                flutterEngine.dartExecutor.binaryMessenger,
                CHANNEL_STREAM
            ).setStreamHandler(flutterAndroidLocateEpcPlugin)
            EventChannel(
                flutterEngine.dartExecutor.binaryMessenger,
                R6CHANNEL_STREAM
            ).setStreamHandler(flutterAndroidR6LocateEpcPlugin)
            EventChannel(flutterEngine.dartExecutor.binaryMessenger, TAG_STREAM).setStreamHandler(
                flutterAndroidTagPlugin
            )
            EventChannel(
                flutterEngine.dartExecutor.binaryMessenger,
                R6_TAG_STREAM
            ).setStreamHandler(
                flutterAndroidR6TagPlugin
            )

            EventChannel(
                flutterEngine.dartExecutor.binaryMessenger,
                TRIGGER_STREAM_UP
            ).setStreamHandler(flutterTriggerUpPlugin)
            EventChannel(
                flutterEngine.dartExecutor.binaryMessenger,
                R6_TRIGGER_UP
            ).setStreamHandler(flutterr6TriggerUpPlugin)

        }
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
    }

}

private operator fun <K, V> HashMap<K, V>.set(v: V, value: V) {

}
