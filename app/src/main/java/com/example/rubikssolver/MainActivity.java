package com.example.rubikssolver;

import android.os.Bundle;

import static android.os.Build.VERSION.SDK_INT;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;


import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.text.SpannableString;
import android.text.method.ScrollingMovementMethod;
import android.text.style.RelativeSizeSpan;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.rubikssolver.capture.CubeReader;
import com.example.rubikssolver.resolution.Solver;

public class MainActivity extends AppCompatActivity implements Sequencer.SequencerListener {

    //    private Button btUp;
//    private Button btDown;
    private Button btCamera;
    private Button btGo;
    private Button btPrez;
    private TextView mTvCount;
    private TextView mDebug;
    private PlanarCube pc;

    private boolean socketConnected = false;
    private static final int PERMISSIONS_REQUEST_CODE = 0;
    private static final String[] CAMERA_DANGEROUS_PERMISSIONS = new String[]{Manifest.permission.CAMERA};
    private static final String TAG="TEST";

    // cubeReader utilisé pour la capture des faces
    private CubeReader cubeReader = null;


    private Sequencer mSequencer;

    /******************************************************************************
     *
     *                         Image acquisition Callback
     *
     *****************************************************************************/




    private void verifyCameraPermission() {

        if(!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA)) {
            Toast.makeText(this,"Cette application nécessite la présence d'une camera",Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if(SDK_INT >= Build.VERSION_CODES.M) {
            if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_DENIED)
                requestPermissions(CAMERA_DANGEROUS_PERMISSIONS,PERMISSIONS_REQUEST_CODE);
        }

    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if ((requestCode == PERMISSIONS_REQUEST_CODE) && grantResults[0] == PackageManager.PERMISSION_DENIED) {
            Toast.makeText(this, "L'utilisation de l'application requiert les droits d'accès à la caméra", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        pc = findViewById(R.id.planarcube);
        pc.cancel();
        btGo = findViewById(R.id.go);
        btPrez = findViewById(R.id.prez);


        btCamera = findViewById(R.id.camera_config);
        mTvCount = findViewById(R.id.count);
        mDebug = findViewById(R.id.debugwindows);
        mDebug.setMovementMethod(new ScrollingMovementMethod());
        cubeReader = CubeReader.getCubeReader(this);
        mSequencer = new Sequencer(this, this);
        mSequencer.setCaptureListener(pc);
        mSequencer.startSequencer();

        verifyCameraPermission();

        btGo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mSequencer.resetSequencer();
                mSequencer.putSequence(new String[]{
                        "ACQUISITION:ON",
                        "SHOW:1", "ACQUIRE:1",
                        "SHOW:2", "ACQUIRE:2",
                        "SHOW:3", "ACQUIRE:3",
                        "SHOW:4", "ACQUIRE:4",
                        "SHOW:5", "ACQUIRE:5",
                        "SHOW:6", "ACQUIRE:6",
                        "SHOW:7", "ACQUISITION:OFF"
                });

            }

        });


        btPrez.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (btPrez.getText().equals("Présenter")) {
                    mSequencer.putCommand("SHOW:1");
                    btPrez.setText("Reposer");
                } else {
                    mSequencer.putCommand("RELEASE");
                    btPrez.setText("Présenter");
                }

            }
        });


        btCamera.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, CaptureActivity.class);
                startActivity(intent);


            }
        });


        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Log.i(TAG, "backpressed");

                if (cubeReader != null) {
                    cubeReader.unregisterListener(); // unregister listener
                    cubeReader.stopCapture();
                }
                finish(); // termine l'activité
            }
        });




    }

    @Override
    public void onSocketConnected() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                socketConnected = true;
                btPrez.setEnabled(true);
                btGo.setEnabled(mSequencer.getSolverState().ordinal()>= Solver.State.TABLES_OK.ordinal());
            }
        });
    }


    @Override
    public void onExecutingCmd(String cmd,int countLeft) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {

                mDebug.append(cmd+"\n");

            }

        });
    }

    @Override
    public void onCmdExecuted(CubePosition cp,int countLeft) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                pc.update(cp);
                SpannableString ss = new SpannableString(cp.toString()+"\n");
                ss.setSpan(new RelativeSizeSpan(.75f), 0,cp.toString().length(), 0);
                mDebug.append(ss);
                //mDebug.append(mSequencer.mPhysicalCube.toString()+"\n");
                Log.i("TEST","Orientation : "+mSequencer.mPhysicalCube.toString());

                if(countLeft==0)
                    mTvCount.setText("All done !");
                else
                    mTvCount.setText(String.valueOf(countLeft));
            }
        });

    }

    @Override
    public void onSolverStateChanged(Solver.State s, Bundle b) {
        //btGo.setEnabled(s.ordinal()>= Solver.State.READY_TO_SOLVE.ordinal());
        switch(s){
            case SOLVING:
                if(b != null) {
                    int state = b.getInt("stage");
                    int count = b.getInt("searchCount");
                    mDebug.append("Solving stage " + state + " : " + count + " itérations\n");
                }
                break;
            case GROUP_DONE:
                if(b.getInt("stage")==4){
                    int count = b.getInt("solvingCount");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            mTvCount.setText(String.valueOf(count));
                        }
                    });

                }
                break;
            case TABLES_OK:
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        btGo.setEnabled(socketConnected);
                    }
                });
                break;
            default :
                break;
        }
    }









    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {

        Log.i("TEST","Forgetting Vertices...");
        CubeReader.getCubeReader(MainActivity.this).forgetCubeVerticesState();
        super.onConfigurationChanged(newConfig);

    }
}