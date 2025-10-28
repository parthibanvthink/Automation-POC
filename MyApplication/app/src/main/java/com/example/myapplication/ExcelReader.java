package com.example.myapplication;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

class HerdViewTag {
    public String RSSID;
    public  String EPC;

    HerdViewTag(String epc, String rssid) {
        this.RSSID = rssid;
        this.EPC = epc;
    }
}
public class ExcelReader {

    // Single background thread for network + parsing
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    List<HerdViewTag> tagList;
    public void readExcelFile(InputStream stream) {
        tagList = new ArrayList<HerdViewTag>();
        try {
                    Workbook workbook = new XSSFWorkbook(stream);

                    Sheet sheet = workbook.getSheetAt(0);

                    for (Row row : sheet) {
                        if(row.getRowNum() > 0) {
                            StringBuilder sb = new StringBuilder();
                            row.getCell(0);
                            tagList.add(new HerdViewTag(row.getCell(0) != null ? row.getCell(0).toString() : null, row.getCell(1) != null ? row.getCell(1).toString() : null));
                        }
                    }
            System.out.println(tagList);
        } catch (Exception e) {
            Log.e("ExcelReader", "Error reading Excel from URL", e);
        } finally {
        }
    }

    public void readExcelFromOneDrive(Context context, Uri url) {

        try (InputStream inputStream = context.getContentResolver().openInputStream(url)) {
            readExcelFile(inputStream);
        } catch (Exception e) {
            e.printStackTrace();
        }
//        String fileUrl = "https://vthinkdeveloper-my.sharepoint.com/:x:/g/personal/ramkumar_vthink_co_in/EShA4Jus93VEg-XIl5YW4vgBt37rs0Hu-8wWqlKwEqAbHg?e=XSot5p"; // your direct link

//        OkHttpClient client = new OkHttpClient();
//
//        Request request = new Request.Builder()
//                .url(fileUrl)
//                .build();
//
//        client.newCall(request).enqueue(new Callback() {
//            @Override
//            public void onFailure(Call call, IOException e) {
//                Log.e("readExcelFromOneDrive", "Download failed: " + e.getMessage());
//            }
//
//            @Override
//            public void onResponse(Call call, Response response) throws IOException {
//                if (response.isSuccessful() && response.body() != null) {
//                    InputStream inputStream = response.body().byteStream();
//                    readExcelFile(inputStream);
//                } else {
//                    Log.e("readExcelFromOneDrive", "Response failed: " + response.code());
//                }
//            }
//        });
    }
}
