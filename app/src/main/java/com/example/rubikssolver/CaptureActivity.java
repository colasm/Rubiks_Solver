package com.example.rubikssolver;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.view.SurfaceHolder;

import com.example.rubikssolver.capture.CubeCaptureSurfaceView;
import com.example.rubikssolver.capture.CubeReader;


/**
 * Face acquisition setup activity using camera
 *
 * Events string are given by :
 * surfaceChanged-> openCamera -> CameraListener
 * onOpened-> createCaptureSession ->CaptureSessionListener
 * onConfigured -> createCaptureRequest -> addTarget -> build ->setRepeatingRequest
 */
public class CaptureActivity extends AppCompatActivity implements CubeReader.CubeReaderListener{

    private CubeReader cubeReader;                              // camera configurator
    private CubeCaptureSurfaceView mPreviewView;                // surface for the preview
    private SurfaceHolder.Callback mSurfaceHolderListener;      // accessor to surface
    private final String TAG = "TEST";
    private int cmpt = 0;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_capture);
        mPreviewView=findViewById(R.id.surfaceview);
        cubeReader = CubeReader.getCubeReader(this); // default capture size is 640x480
        cubeReader.setCubeReaderListener(this);

        mSurfaceHolderListener = new SurfaceHolder.Callback() {

            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                cubeReader.setDesiredCaptureSize(new Size(640,480));
                //As setFixedSize also recall onMeasure, aspect ratio is taken into account.
                mPreviewView.keepAspectRatio(cubeReader.getCaptureSize());
                holder.setFixedSize(cubeReader.getCaptureSize().getWidth(),cubeReader.getCaptureSize().getHeight());
            }

            /**
             * Called when a structural change (format) occurs
             * @param holder
             * @param format
             * @param width
             * @param height
             */
            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                cmpt++;
                Log.i(TAG,"Compteur : "+cmpt);
                if((cubeReader.getCaptureSize().getWidth()==width) &&(cubeReader.getCaptureSize().getHeight()==height)) {
                    Log.i(TAG, "Surface is W=" + holder.getSurfaceFrame().width() + ",H=" + holder.getSurfaceFrame().height());
                    Log.i(TAG, "Canvas is W=" + mPreviewView.getWidth() + ",H=" + mPreviewView.getHeight());
                    cubeReader.setupCapture(holder.getSurface());
                }
            }


            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                Log.i(TAG, "Surface destroyed, holder :"+holder.toString());
                mPreviewView.onSurfaceDestroyed();
                holder.removeCallback(this);
            }
        };
        mPreviewView.getHolder().addCallback(mSurfaceHolderListener);   // set surface listener
    }

    @Override
    public void onProductionStarted() {
        mPreviewView.launchProcessing();
    }

    @Override
    public void onProductionStopped() {}


    // TODO : améliorer la prise en charge de la session (requete)
    // si ça ne fonctionne pas : fermer la caméra à chaque sortie (isFinishing + onPause).
    @Override
    public void onBackPressed() {
        Log.i(TAG,"Back button pressed...");

        mPreviewView.stopProcessing();       // stop cubies acquisition
        if(cubeReader != null) {
            cubeReader.unregisterListener();     // unregister listener
            cubeReader.stopCapture();           // close the session
            cubeReader.closeCamera();
        }

        finish();
    }


    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        Log.i("TEST","Rotation !!!!!");
        cubeReader.forgetCubeVerticesState();
        super.onConfigurationChanged(newConfig);
        startActivity(getIntent());
        mPreviewView.stopProcessing();       // stop cubies acquisition
        if(cubeReader != null) {
            cubeReader.unregisterListener();     // unregister listener
            cubeReader.stopCapture();           // close the session
            cubeReader.closeCamera();
        }
        finish();
        overridePendingTransition(0, 0);
    }
}