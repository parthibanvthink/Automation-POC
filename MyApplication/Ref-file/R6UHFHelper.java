package com.herdx.herdview;

import static com.herdx.herdview.FlutterAndroidR6TagPlugin.r6tagSink;
import static com.herdx.herdview.Flutterr6TriggerDownPlugin.r6triggerDownSink;
import static com.herdx.herdview.Flutterr6TriggerUpPlugin.r6triggerUpSink;

import android.os.Handler;
import android.os.Message;
import android.telecom.DisconnectCause;
import android.text.TextUtils;
import android.util.Log;

import com.rscja.deviceapi.RFIDWithUHFBLE;
import com.rscja.deviceapi.entity.UHFTAGInfo;
import com.rscja.deviceapi.interfaces.KeyEventCallback;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public class R6UHFHelper {
    public RFIDWithUHFBLE uhf = RFIDWithUHFBLE.getInstance();
    private boolean isScanning = false;
    private boolean isSupportRssi = false;
    private static R6UHFHelper instance;
    Handler handler;
    private HashMap<String, EPC> tagList;
    public static R6UHFHelper getInstance() {
        if (instance == null)
            instance = new R6UHFHelper();
        return instance;
    }

    public void init() {
        tagList = new HashMap<>();
        clearData();
        ini();
        handler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                String result = msg.obj + "";
                String[] strs = result.split("@");
                addEPCToList(strs[0], strs[1]);
            }
        };
    }

    public void ini() {
        uhf.setKeyEventCallback(new KeyEventCallback() {
            @Override
            public void onKeyDown(int keycode) {
                    if (keycode == 1 && r6triggerDownSink != null) {
                        r6triggerDownSink.success(true);
                }
            }

            @Override
            public void onKeyUp(int keycode) {
                if (keycode == 1 && r6triggerUpSink != null) {
                    r6triggerUpSink.success(true);
                }
            }
        });
    }

    public void disconnect(){
        uhf.disconnect();
    }



    public String connectionStatus() {
        return  uhf.getConnectStatus().toString();
    }

    private void addEPCToList(String epc, String rssi) {
        if (!TextUtils.isEmpty(epc)) {
            EPC tag = new EPC();

            tag.setId("");
            tag.setEpc(epc);
            tag.setCount(String.valueOf(1));
            tag.setRssi(rssi);

            if (tagList.containsKey(epc)) {
                int tagCount = Integer.parseInt(Objects.requireNonNull(tagList.get(epc)).getCount()) + 1;
                tag.setCount(String.valueOf(tagCount));
            }

            tagList.put(epc, tag);

            final JSONArray jsonArray = new JSONArray();

            for (EPC epcTag : tagList.values()) {
                JSONObject json = new JSONObject();
                try {
                    json.put(TagKey.ID, Objects.requireNonNull(epcTag).getId());
                    json.put(TagKey.EPC, epcTag.getEpc());
                    json.put(TagKey.RSSI, epcTag.getRssi());
                    json.put(TagKey.COUNT, epcTag.getCount());
                    jsonArray.put(json);
                } catch (JSONException e) {
                    e.printStackTrace();
                }

            }
            r6tagSink.success(jsonArray.toString());
        }
    }

    public void clearData() {
        tagList.clear();
    }

    public boolean r6SingleStart(boolean isR6SingleRead) {
        isScanning = true;
        uhf.inventorySingleTag();
        new R6UHFHelper.R6SingleTagThread().start();
        return true;
    }

    class R6SingleTagThread extends Thread {
        public void run() {
            UHFTAGInfo uhftagInfo = uhf.inventorySingleTag();
            String strResult = "";
            if (uhftagInfo != null) {
                String epc = uhftagInfo.getEPC();
                Message msg = handler.obtainMessage();
                msg.obj = strResult + "EPC:" + epc + "@" + uhftagInfo.getRssi();
                handler.sendMessage(msg);

            }
        }
    }

    public boolean r6ContinuousStart(boolean isR6SingleRead) {
        isScanning = true;
        uhf.startInventoryTag();
        new R6UHFHelper.R6TagThread().start();
        return true;
    }

    class R6TagThread extends Thread {

        public void run() {

            while (isScanning) {
                List<UHFTAGInfo> list = getUHFInfo();
                if (list != null) {
                    UHFTAGInfo res = null;
                    for (int k = 0; k < list.size(); k++) {
                        res = list.get(k);
                        String strTid;
                        String strResult;

                        if (res != null) {
                            strTid = "";
                            if (strTid.length() != 0 && !strTid.equals("0000000" +
                                    "000000000") && !strTid.equals("000000000000000000000000")) {
                                strResult = "TID:" + strTid + "\n";
                            } else {
                                strResult = "";
                            }
                            String epc = res.getEPC();
                            String trimmedEPC = epc.substring(4);
                            String finalEPC = trimmedEPC.substring(0, trimmedEPC.length() - 4);
                            epc = finalEPC;
                            Message msg = handler.obtainMessage();
                            msg.obj = strResult + "EPC:" + epc + "@" + res.getRssi();
                            handler.sendMessage(msg);
                        }
                    }
                } else {
                }

            }
            stopInventory();
        }
    }

    public boolean r6setPowerLevel(String level) {
        //5 dBm : 30 dBm
        if (uhf != null) {
            return uhf.setPower(Integer.parseInt(level));
        }
        return false;
    }

    public boolean r6stopLocation() {
        //5 dBm : 30 dBm
        if (uhf != null) {
            return uhf.stopLocation();
        }
        return false;
    }

    private synchronized List<UHFTAGInfo> getUHFInfo() {
        List<UHFTAGInfo> list = null;
        if (isSupportRssi) {
            //旧主板才需要调用readTagFromBufferList_EpcTidUser 输出 RSSI
            list = uhf.readTagFromBufferList_EpcTidUser();
            String firstElement = list.get(0).toString();
        } else {
            //读写器主板版本 2.20-2.29 readTagFromBufferList 函数支持输出Rssi，无需调用readTagFromBufferList_EpcTidUser
            list = uhf.readTagFromBufferList();
        }
        return list;
    }


    public boolean close() {
      //  if (uhf != null) {

        return uhf.free();
        //}
      //  return true;
    }

    public boolean isWorking() {
        boolean result = uhf.isWorking();
        return result;
    }

    public void setConnectionStatusCallback(String name) {
//        uhf.connect(name,
//             (connectionStatus, o) -> disconnect()
//        );

        uhf.connect(name,
                (connectionStatus, o) -> connectionStatuss()
        );



    }


    public void connectionStatuss() {
        uhf.getConnectStatus();
    }

    public boolean stopInventory() {
        isScanning = false;
        return uhf.stopInventory();
    }
}
