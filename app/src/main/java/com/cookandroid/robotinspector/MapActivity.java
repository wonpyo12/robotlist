package com.cookandroid.robotinspector;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.cookandroid.robotinspector.db.RobotDBHelper;
import com.cookandroid.robotinspector.model.Robot;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapFragment;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.GroundOverlayOptions;
import com.google.android.gms.maps.model.LatLng;

import java.util.List;

/**
 * CookMap의 MapFragment + GroundOverlayOptions + 이전/다음 버튼 패턴을 따릅니다.
 * 차이점: CSV 대신 RobotDBHelper.getAllRobots() 로 데이터를 가져옵니다.
 */
public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    GoogleMap gMap;

    MapFragment mapFrag;

    GroundOverlayOptions placeMark;

    Button btnPrev, btnNext;

    List<Robot> robotList;

    int robotCount = 0;

    @Override

    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_map);

        setTitle("로봇 위치 지도");

        mapFrag = (MapFragment) getFragmentManager().findFragmentById(R.id.map);

        mapFrag.getMapAsync(this);

        btnPrev = (Button) findViewById(R.id.btnPrev);

        btnNext = (Button) findViewById(R.id.btnNext);

        // TODO ⑤: DB에서 로봇 목록 불러오기 (CookMap의 readCSV 자리)

        RobotDBHelper dbHelper = new RobotDBHelper(this);

        robotList = dbHelper.getAllRobots();

        android.util.Log.i("로봇지도", "지도용 로봇 수: " + robotList.size());

        btnNext.setOnClickListener(new View.OnClickListener() {

            @Override

            public void onClick(View view) {

                Robot robot = robotList.get(robotCount++);

                if (robotCount > robotList.size() - 1)

                    robotCount = 0;

                android.util.Log.d("로봇지도", "다음 → " + robot.getName()

                        + " (" + robot.getLatitude() + ", " + robot.getLongitude() + ")");

                LatLng point = new LatLng(robot.getLatitude(), robot.getLongitude());

                gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 13));

                placeMark = new GroundOverlayOptions().image(

                                BitmapDescriptorFactory.fromResource(R.drawable.robot))

                        .position(point, 500f, 500f);

                gMap.addGroundOverlay(placeMark);

                Toast.makeText(getApplicationContext(),

                        robot.getName() + " | " + robot.getStatus(),

                        Toast.LENGTH_LONG).show();

            }

        });

        btnPrev.setOnClickListener(new View.OnClickListener() {

            @Override

            public void onClick(View view) {

                Robot robot = robotList.get(robotCount--);

                if (robotCount < 0)

                    robotCount = robotList.size() - 1;

                android.util.Log.d("로봇지도", "이전 → " + robot.getName());

                LatLng point = new LatLng(robot.getLatitude(), robot.getLongitude());

                gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 13));

                placeMark = new GroundOverlayOptions().image(

                                BitmapDescriptorFactory.fromResource(R.drawable.robot))

                        .position(point, 500f, 500f);

                gMap.addGroundOverlay(placeMark);

                Toast.makeText(getApplicationContext(),

                        robot.getName() + " | " + robot.getStatus(),

                        Toast.LENGTH_LONG).show();

            }

        });

    }

    @Override

    public void onMapReady(GoogleMap map) {

        android.util.Log.i("로봇지도", "onMapReady() — GoogleMap 준비 완료");

        gMap = map;

        gMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(

                new LatLng(37.5665, 126.9780), 13));

        gMap.getUiSettings().setZoomControlsEnabled(true);

    }

}


