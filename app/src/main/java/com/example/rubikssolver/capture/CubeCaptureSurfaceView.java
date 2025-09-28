package com.example.rubikssolver.capture;

import static android.graphics.Bitmap.createBitmap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.util.Size;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.rubikssolver.R;

/**
 * SurfaceView receiving the camera preview and detecting facets colors
 */
public class CubeCaptureSurfaceView extends SurfaceView implements SurfaceHolder.Callback, PixelCopy.OnPixelCopyFinishedListener  {

    private static final String TAG ="TEST";
    // cube colors definition (Y,W,R,O,G,B)
    private static final int[] FACESCOLOR = {0xFFFFFF00, 0xFFFFFFFF, 0xFFFF0000, 0xFFED7F0F, 0XFF00FF00, 0xFF0000FF};

    private Paint[] mPaints;
    private Point[] mSourceFaceVertices;      // cube corners
    private Point[] mSourceFacetVertices;     // facets corners
    public boolean mGridInitialize;          // true when face outline needs to be reinitialized
    private SurfaceHolder mSurfaceHolder;    // acces to the surface content
    HandlerThread mCopyThread;              //Thread used for bitmap retriever and processing
    Handler mCopyHandler;                   // Handler for posting runnables on the thread

    private Bitmap mBitmapSource;           // Contains the preview
    private float mDesiredRatio = -1;       // picture W/H associated with the choosen camera size mode
    private CubeReader cr = CubeReader.getCubeReader(getContext());

    /**
     * Constructor for GridSurfaceView
     * @param context
     * @param attrs
     */
    public CubeCaptureSurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    /**
     * Initializes the SurfaceView with Paints and Points
     */
    private void init(Context context) {

        mPaints = new Paint[10];
        mSourceFaceVertices = new Point[4];
        mSourceFacetVertices = new Point[16];

        mGridInitialize = true;
        mSurfaceHolder = this.getHolder(); // get SurfaceHolder object
        mSurfaceHolder.addCallback(this); // add current object as the callback listener

        // init grid edges
        for (int i = 0; i < 9; i++) {
            mPaints[i] = new Paint();
            mPaints[i].setStrokeWidth(10);
            mPaints[i].setColor(ContextCompat.getColor(context, com.google.android.material.R.color.design_default_color_on_primary));
            mPaints[i].setStyle(Paint.Style.STROKE);
        }

        // init grid vertices
        mPaints[9] = new Paint();
        mPaints[9].setStrokeWidth(20);
        mPaints[9].setColor(ContextCompat.getColor(context, com.google.android.material.R.color.design_default_color_on_primary ));
        mPaints[9].setStyle(Paint.Style.STROKE);


        // onDraw calls in the program
        setWillNotDraw(false);
    }

    /**
     * Draws the grid on canvas
     * @param canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // separated case for the initialization
        // must be done here and not in init() because when init() is called the canvas is not
        // created yet
        CubeReader cr = CubeReader.getCubeReader(getContext());
        if (mGridInitialize) {
            int width = canvas.getWidth();
            int height = canvas.getHeight();
            mSourceFaceVertices = cr.getFaceCubeVertices();
            if(mSourceFaceVertices == null)
                mSourceFaceVertices = cr.initFaceCubeVertices(width,height);
            mSourceFacetVertices = cr.updateFacetVerticesPositions();
            mGridInitialize = false; // exit init case for the next calls
        }
        drawFacets(canvas);
    }

    /**
     * Trace facets edges
     * @param canvas
     */
    private void drawFacets(Canvas canvas){
        // trace lines and dots according to the current position of the points
        int x0 = mSourceFaceVertices[0].x;
        int y0 = mSourceFaceVertices[0].y;
        int x1 = mSourceFaceVertices[1].x;
        int y1 = mSourceFaceVertices[1].y;
        int x2 = mSourceFaceVertices[2].x;
        int y2 = mSourceFaceVertices[2].y;
        int x3 = mSourceFaceVertices[3].x;
        int y3 = mSourceFaceVertices[3].y;

        canvas.drawCircle(x0, y0, 10, mPaints[9]);
        canvas.drawCircle(x1, y1, 10, mPaints[9]);
        canvas.drawCircle(x2, y2, 10, mPaints[9]);
        canvas.drawCircle(x3, y3, 10, mPaints[9]);

        outlineFacetEdge(mSourceFacetVertices[0], mSourceFacetVertices[4], mSourceFacetVertices[5], mSourceFacetVertices[1], canvas, mPaints[0]);
        outlineFacetEdge(mSourceFacetVertices[1], mSourceFacetVertices[5], mSourceFacetVertices[6], mSourceFacetVertices[2], canvas, mPaints[1]);
        outlineFacetEdge(mSourceFacetVertices[2], mSourceFacetVertices[6], mSourceFacetVertices[7], mSourceFacetVertices[3], canvas, mPaints[2]);
        outlineFacetEdge(mSourceFacetVertices[4], mSourceFacetVertices[8], mSourceFacetVertices[9], mSourceFacetVertices[5], canvas, mPaints[3]);
        outlineFacetEdge(mSourceFacetVertices[5], mSourceFacetVertices[9], mSourceFacetVertices[10], mSourceFacetVertices[6], canvas, mPaints[4]);
        outlineFacetEdge(mSourceFacetVertices[6], mSourceFacetVertices[10], mSourceFacetVertices[11], mSourceFacetVertices[7], canvas, mPaints[5]);
        outlineFacetEdge(mSourceFacetVertices[8], mSourceFacetVertices[12], mSourceFacetVertices[13], mSourceFacetVertices[9], canvas, mPaints[6]);
        outlineFacetEdge(mSourceFacetVertices[9], mSourceFacetVertices[13], mSourceFacetVertices[14], mSourceFacetVertices[10], canvas, mPaints[7]);
        outlineFacetEdge(mSourceFacetVertices[10], mSourceFacetVertices[14], mSourceFacetVertices[15], mSourceFacetVertices[11], canvas, mPaints[8]);
    }


    /**
     * Draws a quadrilatere given its vertices p1, p2, p3 and p4
     */
    private void outlineFacetEdge(Point p1, Point p2, Point p3, Point p4, Canvas c, Paint p) {
        int space = 5; //1/2 linewidth
        c.drawLine(p1.x + space, p1.y + space, p2.x - space, p2.y + space, p);
        c.drawLine(p2.x - space, p2.y + space, p3.x - space, p3.y - space, p);
        c.drawLine(p3.x - space, p3.y - space, p4.x + space, p4.y - space, p);
        c.drawLine(p4.x + space, p4.y - space, p1.x + space, p1.y + space, p);
    }

    /**
     * Actions made when the user touches the screen
     * Basically moves the point chosen by the user
     * @param event
     * @return true
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int eventAction = event.getAction();

        int X = (int) event.getX();
        int Y = (int) event.getY();
        int[] dists = {0, 0, 0, 0};

        switch (eventAction) {

            case MotionEvent.ACTION_DOWN: // user touch the screen
                break;

            case MotionEvent.ACTION_MOVE: // touch drag with the dots
                for (int i = 0; i < 4; i++) {
                    dists[i] = (int) Math.sqrt(Math.pow(mSourceFaceVertices[i].x - X, 2) + Math.pow(mSourceFaceVertices[i].y - Y, 2));
                }
                int dmin = Math.min(Math.min(Math.min(dists[0], dists[1]), dists[2]), dists[3]);

                if (dmin < 200) {
                    for (int i = 0; i < 4; i++) {
                        if (dmin == dists[i])
                            mSourceFaceVertices[i].set(X, Y);
                    }
                }
                break;

            case MotionEvent.ACTION_UP: // touch drop
                Log.i("CAMTEST","position point : "+mSourceFaceVertices[1]);
                cr.setCubeCaptureGeometry(mSourceFaceVertices);
                mSourceFacetVertices = cr.updateFacetVerticesPositions();
                break;
        }

        invalidate();
        return true;
    }

    /**
     * Starts background thread when the surface is created
     * @param holder
     */
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder surfaceHolder, int i, int i1, int i2) {
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder surfaceHolder) {
    }

    /**
     * Gets the Bitmap form the SurfaceView using a small thread and the PixelCopy API
     */
    private void requestBitmapFromView() {
        // Make the request to copy.
        //Log.i("TEST","Launch Copy");
        PixelCopy.request(this, mBitmapSource, this, mCopyHandler);
    }



    @Override
    public void onPixelCopyFinished(int i) {
        int [] colorIndex = new int[9];
        // projection on target picture
        try {
            cr.project(getWidth(), getHeight(), mBitmapSource,true);
        }catch(IllegalArgumentException e) {
            cr.forgetCubeVerticesState();
            mGridInitialize = true;
            e.printStackTrace();
        }

        colorIndex = cr.captureFacetsColors();
        // set the paints for drawing Facets edges
        for (int j=0;j<9;j++)
            mPaints[j].setColor(FACESCOLOR[colorIndex[j]]);

        // redraw the canvas
        postInvalidate();

        // launch again if surface is already there...
        if(mCopyThread !=null) {
            requestBitmapFromView();
        }

    }


    /**
     * Called when the buffer for preview is ready
     * Color detection is launched here...
     */
    public void launchProcessing(){
        int width,height,swap;

        // surface width
        width = mSurfaceHolder.getSurfaceFrame().width();
        // surface height
        height = mSurfaceHolder.getSurfaceFrame().height();

        // when copied to buffer, no picture rotation is performed, that is if the camera is 90 degrees with respect to device, height and width need to be swapped
        // else aspect ratio will changed
        int camDeviceAngle = CubeReader.getCubeReader(getContext()).getCamVsDeviceAngle();
        if(camDeviceAngle == 90 ||camDeviceAngle == 270) {
            swap = width;
            width = height;
            height = swap;
        }
        mBitmapSource = createBitmap( width,height, Bitmap.Config.ARGB_8888);

        // Create a handler thread to offload the processing of the image.
        mCopyThread = new HandlerThread("PixelCopier");
        mCopyThread.start();
        mCopyHandler = new Handler(mCopyThread.getLooper());
        requestBitmapFromView();
    }


    public void stopProcessing(){
        if (mCopyThread != null) {
            Log.i(TAG,"Stop processing thread");
            mCopyThread.quit();
            mCopyThread = null;
        }
    }


    /**
     * Called when surface is destroyed : computation thread must be stopped as the target buffer
     * is also destroyed
     */
    public void onSurfaceDestroyed(){
        stopProcessing();
    }



    /**
     * request the view to keep aspect ratio given by the surface buffer when performing layout.
     * Requested View dimensions can be changed by reducing width or height to fit the ratio.
     * @param size : buffer size to conform with
     */
    public void keepAspectRatio(Size size){

        mDesiredRatio = ((float) size.getHeight())/size.getWidth();
    }

    /**
     * View dimensions management
     * @param widthMeasureSpec
     * @param heightMeasureSpec
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        Log.i("TEST","in onmeasure, Ratio :"+mDesiredRatio);
        if(mDesiredRatio !=-1) {
            float actualRatio = ((float) height) / width;
            if (mDesiredRatio > actualRatio) {
                width = (int) (width * actualRatio / mDesiredRatio);
            } else {
                height = (int) (height / actualRatio * mDesiredRatio);
            }
        }
        setMeasuredDimension(width, height);

    }
}

