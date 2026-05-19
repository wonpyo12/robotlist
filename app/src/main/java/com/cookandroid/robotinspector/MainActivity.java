package com.cookandroid.robotinspector;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import com.cookandroid.robotinspector.db.RobotDBHelper;
import com.cookandroid.robotinspector.model.Robot;
import com.cookandroid.robotinspector.service.AlertService;

import java.util.ArrayList;
import java.util.List;
import android.Manifest;

public class MainActivity extends AppCompatActivity {

    // TODO ②: detailLauncher 를 멤버 필드로 선언 (Project10_3 스타일)
    //   registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
    //       result -> {
    //           if (result.getResultCode() == RESULT_OK && result.getData() != null) {
    //               String savedName = result.getData().getStringExtra("saved_robot_name");
    //               // Toast 로 "{savedName} 저장 완료" 표시
    //           }
    //       });
    private ActivityResultLauncher<Intent> detailLauncher =

            registerForActivityResult(

                    new ActivityResultContracts.StartActivityForResult(),

                    result -> {

                        // 결과 처리 콜백 — 상세 화면에서 메모를 저장하고 돌아왔을 때 실행

                        android.util.Log.i("로봇목록", "detailLauncher 콜백 resultCode=" + result.getResultCode());

                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {

                            String savedName = result.getData().getStringExtra("saved_robot_name");

                            android.util.Log.d("로봇목록", "저장 완료된 로봇: " + savedName);

                            Toast.makeText(getApplicationContext(),

                                    savedName + " 점검 기록 저장 완료", Toast.LENGTH_SHORT).show();

                            // 필요 시 목록 새로고침

                            // List<Robot> refreshed = dbHelper.getAllRobots();

                            // adapter.notifyDataSetChanged();

                        } else {

                            android.util.Log.w("로봇목록", "메모 저장 없이 복귀 (취소 또는 실패)");

                        }

                    });

    private BroadcastReceiver batteryReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("로봇 점검 일지");

        // TODO ⑦: Android 13(API 33) 이상이라면 POST_NOTIFICATIONS 권한 요청
        //   if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        //       && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
        //          != PackageManager.PERMISSION_GRANTED) {
        //       requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        //   }

        ListView listView = findViewById(R.id.listViewRobots);
        Button btnShowMap = findViewById(R.id.btnShowMap);
        Button btnAlertTest = findViewById(R.id.btnAlertTest);

        RobotDBHelper dbHelper = new RobotDBHelper(this);

        List<Robot> robotList = dbHelper.getAllRobots();

        android.util.Log.i("로봇목록", "DB에서 로드한 로봇 수: " + robotList.size());

// 표시용 문자열 목록 만들기 (예: "로봇-A1 | ONLINE | 배터리 85%")

        List<String> displayList = new ArrayList<>();

        for (Robot r : robotList) {

            displayList.add(r.getName() + " | " + r.getStatus() + " | 배터리 " + r.getBattery() + "%");

        }


        btnShowMap.setOnClickListener(v -> {
            Intent mapIntent = new Intent(MainActivity.this, MapActivity.class);
            startActivity(mapIntent);
            android.util.Log.i("로봇지도", "지도보기 버튼 클릭됨");
        });

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,

                android.R.layout.simple_list_item_1, displayList);

        listView.setAdapter(adapter);

        android.util.Log.i("로봇목록", "ListView 어댑터 바인딩 완료");
        listView.setOnItemClickListener((parent, view, position, id) -> {

            Robot selected = robotList.get(position);

            android.util.Log.i("로봇목록", "항목 클릭 position=" + position + " name=" + selected.getName());

            Intent intent = new Intent(MainActivity.this, RobotDetailActivity.class);

            intent.putExtra("robot_id", selected.getId());

            intent.putExtra("robot_name", selected.getName());

            intent.putExtra("robot_status", selected.getStatus());

            intent.putExtra("robot_battery", selected.getBattery());

            // [현대적 방법 2] startActivity / startActivityForResult 대신 launcher.launch 사용

            detailLauncher.launch(intent);

        });
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)

                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);

            }

        }

// 테스트용 "알림 띄우기" 버튼 — Project14_1의 btnStart 자리



        btnAlertTest.setOnClickListener(v -> {

            Intent svc = new Intent(this, AlertService.class);

            svc.putExtra("title", "테스트 알림");

            svc.putExtra("message", "AlertService가 정상 동작합니다");

            startService(svc);

            android.util.Log.i("로봇알림", "startService() 호출 (테스트 버튼)");

        });

    }




    @Override

    protected void onResume() {

        super.onResume();

        // TODO ⑧: 배터리 LOW 브로드캐스트 수신 시

        //         DB에서 배터리 부족 로봇 목록을 조회하여 AlertService에 전달

        batteryReceiver = new BroadcastReceiver() {

            @Override

            public void onReceive(Context context, Intent intent) {

                android.util.Log.w("로봇배터리", "ACTION_BATTERY_LOW 수신 — DB 조회 시작");

                // 1) DB에서 배터리 < 20% 로봇 조회

                RobotDBHelper dbHelper = new RobotDBHelper(context);

                List<Robot> lowRobots = dbHelper.getLowBatteryRobots(20);

                // 2) 알림 메시지 조립

                StringBuilder msg = new StringBuilder();

                if (lowRobots.isEmpty()) {

                    msg.append("폰 배터리가 부족합니다. 현재 점검 필요 로봇 없음.");

                } else {

                    msg.append("폰 배터리 부족 + 점검 필요 로봇 ")

                            .append(lowRobots.size()).append("대\n");

                    for (Robot r : lowRobots) {

                        msg.append("- ").append(r.getName())

                                .append(" (배터리 ").append(r.getBattery()).append("%)\n");

                    }

                }

                // 3) AlertService에 메시지 전달 — 시스템 알림 팝업 표시

                Intent svc = new Intent(context, AlertService.class);

                svc.putExtra("title", "로봇 점검 알림");

                svc.putExtra("message", msg.toString());

                context.startService(svc);

                android.util.Log.i("로봇배터리", "AlertService 호출 완료");

            }

        };

        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_LOW);

        registerReceiver(batteryReceiver, filter);

        android.util.Log.i("로봇배터리", "BroadcastReceiver 등록 완료");

    }

    @Override

    protected void onPause() {

        super.onPause();

        if (batteryReceiver != null) {

            unregisterReceiver(batteryReceiver);

            android.util.Log.i("로봇배터리", "BroadcastReceiver 해제");

        }

    }


}
