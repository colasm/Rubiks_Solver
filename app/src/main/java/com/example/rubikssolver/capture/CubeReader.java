package com.example.rubikssolver.capture;

import static android.content.Context.CAMERA_SERVICE;
import static android.content.Context.WINDOW_SERVICE;
import static android.graphics.Bitmap.createBitmap;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.PointF;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.util.Log;
import android.util.Size;
import android.view.Display;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.WindowManager;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * A camera configurator and session holder for cube capture.
 *
 */
public class CubeReader {

    private static CubeReader singleton = null; // cubeReader single instance keeper

    private static final String TAG = "TEST";
    private static int DESIRED_DEFAULT_CAPTURE_WIDTH = 640;         // preferred dimensions of camera capture
    private static int DESIRED_DEFAULT_CAPTURE_HEIGHT = 480;

    private Context mContext;                       // context (used for System service retreval)
    private CameraManager mCameraManager;           // used to get Camera characteristics
    private CameraDevice mCamera;                   // used to open or close Camera
    private CameraCaptureSession mCaptureSession;   // used to set acquisitions
    private String mCameraId;                       // identify the rear Camera (just one time at CubeReader construction)
    private Surface mSurface;                       // retain the connected surface

    private CameraDevice.StateCallback mCameraStateListener;            // retain the listener as camera can be closed and reopened
    private CameraCaptureSession.StateCallback mCaptureSessionListener; // retain the SessionListener
    private Size mCaptureSurfaceSize;                                   // Camera preview effective dimension (relative to vertically oriented device)
    private CubeReaderListener mListener;                               // listener for camera producing images
    private Size mCaptureViewSize;

    private Point[] mCubeVertices = null;
    private float[] mHomographyMatrix = null;
    private Bitmap mBitmapTarget;
    private int[] mColorIndex;

    private static final int TARGET_W = 100;    // Size of target bitmap
    private static final int TARGET_H = 100;
    private static PointF[] TARGET_FACETS_VERTICES = new PointF[]{
            new PointF(0,0),
            new PointF(0,1/3f),
            new PointF(0,2/3f),
            new PointF(0,1),
            new PointF(1/3f,0),
            new PointF(1/3f,1/3f),
            new PointF(1/3f,2/3f),
            new PointF(1/3f,1),
            new PointF(2/3f,0),
            new PointF(2/3f,1/3f),
            new PointF(2/3f,2/3f),
            new PointF(2/3f,1),
            new PointF(1,0),
            new PointF(1,1/3f),
            new PointF(1,2/3f),
            new PointF(1,1)};



    /**
     * interface with CubeReaderListener
     */
    public interface CubeReaderListener {
        void onProductionStarted();            // indicate that con image production began
        void onProductionStopped();            //  indicate that con image production stopped
    }


    /**
     * Get or create the CubeReader
     * @param context
     * @return
     */
    public static CubeReader getCubeReader(Context context){
        if(singleton == null)
            singleton = new CubeReader(context);
        return singleton;
    }


    /**
     * Constructor
     *
     * @param context : activity hosting the CubeViewer
     */
    private CubeReader(Context context) {
        mContext = context;

        // 1 - get camera ID
        mCameraId = getRearCameraId();

        // 2 - init callbacks for camera device
        mCameraStateListener = new CameraDevice.StateCallback() {
            @Override
            public void onOpened(@NonNull CameraDevice camera) {
                Log.i(TAG, "Opening camera : success !");
                mCamera = camera;
                reconfigureCapture();               // la caméra est reconfigurée après chaque ouverture
            }

            @Override
            public void onDisconnected(@NonNull CameraDevice camera) {
                Log.e(TAG, "Camera disconnected");
                mCamera = null;
            }

            @Override
            public void onError(@NonNull CameraDevice camera, int error) {
                Log.i(TAG, "Camera error !");
                mCamera = null;
            }
        };

        // 3 - init callbacks for capture session
        mCaptureSessionListener = new CameraCaptureSession.StateCallback() {
            @Override
            public void onConfigured(@NonNull CameraCaptureSession session) {
                Log.i(TAG, "Session created !"+session.toString());
                mCaptureSession = session;

                if (mSurface != null) {                 // launch request if surface exists
                    CaptureRequest.Builder requestBuilder = null;
                    try {
                        requestBuilder = mCamera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                        requestBuilder.set(CaptureRequest.FLASH_MODE,CaptureRequest.FLASH_MODE_TORCH);
                    } catch (CameraAccessException e) {
                        e.printStackTrace();
                    }
                    requestBuilder.addTarget(mSurface);
                    CaptureRequest previewRequest = requestBuilder.build();
                    try {
                        mCaptureSession.setRepeatingRequest(previewRequest, null, null);

                        if(mListener !=null) {                  // inform listener that image production began...
                            mListener.onProductionStarted();
                        }
                    } catch (CameraAccessException e) {
                        e.printStackTrace();
                    }
                }
            }

            @Override
            public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                Log.i(TAG, "Camera configuration failed");
                mCamera = null;

            }

            @Override
            public void onClosed(CameraCaptureSession session) {
                Log.i(TAG, "Session closed : "+session.toString());

                if(session == mCaptureSession) mCaptureSession = null;  // As session close is asynchronous and session reconfiguration kills
                // a previous one one must reset reference only on really killed sessions

            }
        };

        // 4 - init bitmap for cube projection
        mBitmapTarget = createBitmap(TARGET_W, TARGET_H, Bitmap.Config.ARGB_8888);
        mColorIndex = new int[9];
        mHomographyMatrix = new float[8];
    }

    /**
     * default constructor (only to prevent its use)
     */
    private CubeReader(){}

    /**
     * Register listener of CubeReader
     * @param cubeReaderlistener
     */
    public void setCubeReaderListener(CubeReaderListener cubeReaderlistener) {
        mListener = cubeReaderlistener;
    }

    /**
     * @brief Unregister listener of CubeReader.
     *
     * This is required as CubeListener instance is never destroyed so reference must be released to prevent memory leaks
     *
     */
    public void unregisterListener(){
        mListener = null;
    }





    /*************************************************************************************************
     *
     *  Methods for camera config
     *
     ************************************************************************************************/

    /**
     * @param size : desired size for the camera surface. Choosen dimensions will depend
     *             on camera available sizes
     */
    public void setDesiredCaptureSize(Size size) {
        setEffectiveCaptureSize(size);
    }

    /**
     * Récupération de l'identifiant de la caméra dorsale
     * @return chaine permettant d'identifier la caméra dorsale
     */
    public String getRearCameraId(){
        mCameraManager = (CameraManager) mContext.getSystemService(CAMERA_SERVICE);
        try {
            for (String cameraId : mCameraManager.getCameraIdList()) {
                CameraCharacteristics cameraCharacteristics = mCameraManager.getCameraCharacteristics(cameraId);
                if (cameraCharacteristics.get(cameraCharacteristics.LENS_FACING) == cameraCharacteristics.LENS_FACING_BACK) {
                    Log.i(TAG, "Read camera found !");
                    return cameraId;
                }
            }
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Get the selected Capture size
     * @return selected capture size
     */
    public Size getCaptureSize(){
        return mCaptureSurfaceSize;
    }

    /**
     * Surface comparator
     */
    Comparator<Size> bySurface = new Comparator<Size>() {
        @Override
        public int compare(Size o1, Size o2) {
            return Long.signum(o1.getHeight() * o1.getWidth() - o2.getHeight() * o2.getWidth());
        }
    };

    /**
     * Clockwise angle between cam sensor and device
     *
     * @return
     */
    public int getCamVsDeviceAngle() {
        CameraCharacteristics cameraCharacteristics;
        int sensorOrientation = 0;
        try {
            cameraCharacteristics = mCameraManager.getCameraCharacteristics(mCameraId);
            sensorOrientation = cameraCharacteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
        return sensorOrientation;
    }

    /**
     * Clockwise angle between cam sensor and view
     *
     * @return
     */
    public int getCamVsViewAngle() {
        CameraCharacteristics cameraCharacteristics;
        int sensorOrientation = 0;
        int displayRotation = 0;
        try {
            cameraCharacteristics = mCameraManager.getCameraCharacteristics(mCameraId);
            Display display = ((WindowManager) mContext.getSystemService(WINDOW_SERVICE)).getDefaultDisplay();
            sensorOrientation = cameraCharacteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
            displayRotation = display.getRotation();
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
        int res = sensorOrientation - 90 * displayRotation;
        if (res < 0) res += 360;
        if (res >= 360) res -= 360;
        return res;
    }

    /**
     * @brief Clockwise angle between device and vertical
     *
     * @return
     */
    public int getDeviceAngle() {
        CameraCharacteristics cameraCharacteristics;
        int sensorOrientation = 0;
        int displayRotation = 0;
        Display display = ((WindowManager) mContext.getSystemService(WINDOW_SERVICE)).getDefaultDisplay();
        return (360 - display.getRotation() * 90);
    }

    /**
     * @brief Get the camera format greater or equal to requested or such that surface is the first greater than expected
     *
     * @param sizes  : options
     * @param width  : largeur minimale
     * @param height : hauteur minimale
     * @return
     */
    private Size chooseAdaptedSize(Size[] sizes, int width, int height) {
        List<Size> sizeList = new ArrayList<Size>();
        for (Size option : sizes) {
            if (option.getHeight() >= height && option.getWidth() >= width) {
                sizeList.add(option);
            }
        }
        if (sizeList.size() > 0) {
            return Collections.min(sizeList, bySurface);
        } else {
            Log.e(TAG, "No suitable preview size found.");
            return sizes[0];
        }
    }

    /**
     * find the rear camera, and choose the best preview based on requested
     * values given by setDesiredCaptureSize
     *
     * @return
     */
    private void setEffectiveCaptureSize(Size desiredCaptureSize) {

        CameraCharacteristics cameraCharacteristics = null;
        try {
            cameraCharacteristics = mCameraManager.getCameraCharacteristics(mCameraId);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
        StreamConfigurationMap info = cameraCharacteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        Size[] sizes = info.getOutputSizes(SurfaceHolder.class);


        int rotatedPreviewWidth = desiredCaptureSize.getWidth();
        int rotatedPreviewHeight = desiredCaptureSize.getHeight();
        int angle = getCamVsViewAngle();

        if (angle == 90 || angle == 270) {
            rotatedPreviewWidth = desiredCaptureSize.getHeight();
            rotatedPreviewHeight = desiredCaptureSize.getWidth();
        }


        mCaptureSurfaceSize = chooseAdaptedSize(sizes, rotatedPreviewWidth, rotatedPreviewHeight);
        Log.i(TAG, "Taille optimale des previews : " + mCaptureSurfaceSize);


    }


    /**
     * Ask for camera open
     */
    @SuppressLint("MissingPermission")
    private void openCamera() {
        Log.i("TEST","open camera");
        try {
            mCameraManager.openCamera(mCameraId, mCameraStateListener, null);
            Log.i("TEST","torch on");
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    /**
     * Close the cam
     */
    public void stopCapture() {
        if(mCaptureSession !=null) {
            mCaptureSession.close();

            Log.i(TAG, "Session close request !");
        }

    }

    public void closeCamera(){
        if(mCamera != null) {
            mCamera.close();
            mCamera = null;
        }
    }


    /**
     * mise en place d'une session de capture. Si la caméra était close, elle est d'abord ouverte
     * @param surface
     */
    public void setupCapture(final Surface surface){
        mSurface = surface;     // set the destination surface
        if(mCamera == null)
            openCamera();       // open camera and reconfigure
        else
            reconfigureCapture();
    }

    /**
     * Open a new session. Previews CameraSession est automatically replaced
     */
    private void reconfigureCapture() {
        // Camera must be opened
        if(mCamera == null){
            return;
        }
        Log.i(TAG, "Creating new session !");
        // définition des sorties et création session
        List<Surface> outputs = Arrays.asList(mSurface);
        try {
            mCamera.createCaptureSession(outputs, mCaptureSessionListener, null);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    /*************************************************************************************************
     *
     *  Methods for colors estimation
     *
     ************************************************************************************************/

    /**
     * get the Face Color Indexes ordered
     * @return
     */
    public int[] getColorIndex() {
        int colorIndex[]=new int[9];
        int[] reordered = {7,6,5,0,8,4,1,2,3};
        for(int k=0;k<9;k++) colorIndex[reordered[k]]=mColorIndex[k];
        return colorIndex;
    }


    public int[] captureFacetsColors(){
        for (int r=0; r<3; r++) {
            for (int c=0; c<3; c++) {
                int j = 3*c+r;
                mColorIndex[j] = ColorDetection.meanOfArea(mBitmapTarget, r, c);
            }
        }
        return mColorIndex;
    }



    /*************************************************************************************************
     *
     *  Methods for image projection
     *
     ************************************************************************************************/


    /**
     * Project the grid content into a square bitmap used for facet color detection
     * @param canvasWidth : width of the canvas containing the grid
     * @param canvasHeight: height of the canvas containing the grid
     * @param sourceBitmap : cube picture bitmap
     * @throws IllegalArgumentException
     */
    public void project(int canvasWidth,int canvasHeight,Bitmap sourceBitmap,boolean angleCorrection) throws IllegalArgumentException {
        float q;
        int angle = getDeviceAngle();
        if(!angleCorrection) {
            angle = angle + 90;
            if(angle>=360) angle-=360;
        }
        for (int y = 0; y < TARGET_H; y++) {
            for (int x = 0; x < TARGET_W; x++) {
                // homography transform
                PointF P = ColorDetection.getTransformedCoordinates(new PointF(((float) x) / TARGET_W, ((float) y) / TARGET_H), mHomographyMatrix);
                switch (angle) {
                    case 90:
                        q = P.y / canvasWidth * sourceBitmap.getHeight();
                        P.y = (canvasWidth - P.x) / canvasWidth * sourceBitmap.getHeight();
                        P.x = q;
                        break;
                    case 180:
                        q = (canvasHeight - P.y) / canvasWidth * sourceBitmap.getWidth();
                        P.y = (canvasWidth - P.x) / canvasWidth * sourceBitmap.getWidth();
                        P.x = q;
                        break;
                    case 270:
                        q = (canvasHeight - P.y) / canvasWidth * sourceBitmap.getHeight();
                        P.y = P.x / canvasWidth * sourceBitmap.getHeight();
                        P.x = q;
                        break;

                    default:
                        P.y = P.y / canvasWidth * sourceBitmap.getWidth();
                        P.x = P.x / canvasWidth * sourceBitmap.getWidth();

                }



                // copy pixel color to target Bitmap
                int px = Math.round(P.x);
                int py = Math.round(P.y);
                mBitmapTarget.setPixel(x, y, sourceBitmap.getPixel(px, py));
            }
        }
    }



    /**
     * Gives the initial Face vertices and store width and height of the canvas.
     * @param width
     * @param height
     * @return
     */
    public Point[] initFaceCubeVertices(int width, int height) {

        mCaptureViewSize = new Size(width,height);
        int middleW = width / 2;
        int middleH = height / 2;
        int L = Math.min(width, height) / 5;
        int x0, y0, x1, y1, x2, y2, x3, y3;

        x0 = middleW - L;
        y0 = middleH - L;
        x1 = middleW + L;
        y1 = middleH - L;
        x2 = middleW + L;
        y2 = middleH + L;
        x3 = middleW - L;
        y3 = middleH + L;

        mCubeVertices = new Point[4];
        for (int i = 0; i < 4; i++) {
            mCubeVertices[i] = new Point();
        }
        mCubeVertices[0].set(x0, y0);
        mCubeVertices[1].set(x1, y1);
        mCubeVertices[2].set(x2, y2);
        mCubeVertices[3].set(x3, y3);

        // update HomographyMatrix
        mHomographyMatrix = ColorDetection.getHomographyMatrix(mCubeVertices);

        return mCubeVertices;
    }


    /**
     *  update source Facet Vertices positions
     */
    public Point[] updateFacetVerticesPositions(){
        mHomographyMatrix = ColorDetection.getHomographyMatrix(mCubeVertices);
        Point[] sf = new Point[16];
        for (int j=0; j<16; j++){
            PointF source = ColorDetection.getTransformedCoordinates(TARGET_FACETS_VERTICES[j], mHomographyMatrix);
            sf[j] = new Point((int) source.x, (int) source.y);
        }
        return sf;
    }


    public void setCubeCaptureGeometry(Point [] p) {
        mCubeVertices = new Point[4];
        for(int k=0;k<4;k++)
            mCubeVertices[k]=new Point(p[k]);
        // update Homography
        mHomographyMatrix = ColorDetection.getHomographyMatrix(mCubeVertices);
    }



    public Point[] getFaceCubeVertices() {
        return mCubeVertices;
    }

    public Size getCaptureViewSize(){
        return mCaptureViewSize;
    }

    public float[] getCubeHomographyState() {
        return mHomographyMatrix;
    }

    public void forgetCubeVerticesState(){
        mCubeVertices = null;
    }
}
