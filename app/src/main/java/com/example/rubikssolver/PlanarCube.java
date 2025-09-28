package com.example.rubikssolver;



import static com.example.rubikssolver.CubePosition.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.Log;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Arrays;


public class PlanarCube extends View {

    private static final int FACES = 54;
    private static final int COLORS = 7;



    // définition des couleurs du cube (JAUNE,BLANC,ROUGE,ORANGE,VERT,BLEU, GRIS ie unknown)
    private static final int[] FACESCOLOR = {0xFFFFFF00, 0xFFFFFFFF, 0xFFFF0000, 0xFFED7F0F, 0XFF00FF00, 0xFF0000FF, 0xFFAAAAAA};

    // définition des positions physiques des faces selon Singmaster
    private static final int[][] FACESPOS = {
            {4, 2}, {4, 3}, {5, 1}, {7, 3}, {4, 0}, {10, 3}, {3, 1}, {1, 3}, {4, 6}, {4, 5},
            {5, 7}, {7, 5}, {4, 8}, {10, 5}, {3, 7}, {1, 5}, {5, 4}, {6, 4}, {3, 4}, {2, 4},
            {9, 4}, {8, 4}, {11, 4}, {0, 4}, {5, 2}, {5, 3}, {6, 3}, {5, 0}, {8, 3}, {9, 3},
            {3, 0}, {11, 3}, {0, 3}, {3, 2}, {2, 3}, {3, 3}, {5, 6}, {6, 5}, {5, 5}, {3, 6},
            {3, 5}, {2, 5}, {3, 8}, {0, 5}, {11, 5}, {5, 8}, {9, 5}, {8, 5}, {4, 7}, {4, 1},
            {4, 4}, {10, 4}, {1, 4}, {7, 4}};


    // indice des Cubies périphériques lu dans le sens horaire en partant de 12h.
    // Chaque ligne correspond à une face dans l'ordre FBLRTD
    private static final int[][]  CUBIESINDEX = {
            { 8,36,10,45,12,42,14,39},
            { 4,27, 2,24, 0,33, 6,30},
            { 1,25,16,38, 9,40,18,35},
            { 5,31,22,44,13,46,20,29},
            { 7,34,19,41,15,43,23,32},
            { 3,28,21,47,11,37,17,26}};



    //attribution des couleurs de faces selon Singmaster
    private static final int[] DEFAULTCOLOR = {
            1, 2, 1, 5, 1, 3, 1, 4, 0, 2,
            0, 5, 0, 3, 0, 4, 2, 5, 2, 4,
            3, 5, 3, 4, 1, 2, 5, 1, 5, 3,
            1, 3, 4, 1, 4, 2, 0, 5, 2, 0,
            2, 4, 0, 4, 3, 0, 3, 5, 0, 1,
            2, 3, 4, 5};


    // correspondance entre num de face et position
    private static final int[][] FACENB = {
            {-1,-1,-1,30, 4,27,-1,-1,-1,-1,-1,-1},
            {-1,-1,-1, 6,48, 2,-1,-1,-1,-1,-1,-1},
            {-1,-1,-1,33, 0,24,-1,-1,-1,-1,-1,-1},
            {32, 7,34,35, 1,25,26, 3,28,29, 5,31},
            {23,49,19,18,50,16,17,51,21,20,52,22},
            {43,15,41,40, 9,38,37,11,47,46,13,44},
            {-1,-1,-1,39, 8,36,-1,-1,-1,-1,-1,-1},
            {-1,-1,-1,14,53,10,-1,-1,-1,-1,-1,-1},
            {-1,-1,-1,42,12,45,-1,-1,-1,-1,-1,-1}};


    // correspondance entre num de face, direction et mouvement
    private static final int[][] MOVE = {
            {Um, -1, -1, U1}, {F1, -1, -1, Fm}, {-1, Um, U1, -1}, {R1, -1, -1, Rm},
            {U1, -1, -1, Um}, {B1, -1, -1, Bm}, {-1, U1, Um, -1}, {L1, -1, -1, Lm},
            {D1, -1, -1, Dm}, {Fm, -1, -1, F1}, {-1, Dm, D1, -1}, {Rm, -1, -1, R1},
            {Dm, -1, -1, D1}, {Bm, -1, -1, B1}, {-1, D1, Dm, -1}, {Lm, -1, -1, L1},
            {-1, Fm, F1, -1}, {-1, R1, Rm, -1}, {-1, F1, Fm, -1}, {-1, Lm, L1, -1},
            {-1, B1, Bm, -1}, {-1, Rm, R1, -1}, {-1, Bm, B1, -1}, {-1, L1, Lm, -1},
            {Um, Um, U1, U1}, {F1, Fm, F1, Fm}, {R1, R1, Rm, Rm}, {U1, Um, U1, Um},
            {R1, Rm, R1, Rm}, {B1, B1, Bm, Bm}, {U1, U1, Um, Um}, {B1, Bm, B1, Bm},
            {L1, L1, Lm, Lm}, {Um, U1, Um, U1}, {L1, Lm, L1, Lm}, {F1, F1, Fm, Fm},
            {D1, Dm, D1, Dm}, {Rm, R1, Rm, R1}, {Fm, Fm, F1, F1}, {D1, D1, Dm, Dm},
            {Fm, F1, Fm, F1}, {Lm, Lm, L1, L1}, {Dm, D1, Dm, D1}, {Lm, L1, Lm, L1},
            {Bm, Bm, B1, B1}, {Dm, Dm, D1, D1}, {Bm, B1, B1, Bm}, {Rm, Rm, R1, R1},
            {-1, -1, -1, -1}, {-1, -1, -1, -1}, {-1, -1, -1, -1}, {-1, -1, -1, -1}, {-1, -1, -1, -1}, {-1, -1, -1, -1}};





    private PlanarCubeListener mPlanarCubeListener;
    private Paint[] mPaints;
    private Paint mCubiePaint;
    private int[] mStickers;

    private GestureDetector mGestureDetector;


    /************************************************************************************
     *
     *                           Listener d'action sur le cube
     *
     ***********************************************************************************/
    /**
     * Positionne le listener
     *
     * @param planarCubeListener
     */
    public void setmPlanarCubeListener(PlanarCubeListener planarCubeListener) {
        mPlanarCubeListener = planarCubeListener;
    }

    /**
     * Interface d'écoute du Cube
     */
    public interface PlanarCubeListener {
        /**
         * Détection d'une demande de mouvement du cube
         *
         * @param move : mouvement demandé
         */
        void onMove(int move);
    }


    /************************************************************************************
     *
     *                           Constructeurs
     *
     ***********************************************************************************/


    /**
     * Constructeur dynamique
     *
     * @param context
     */
    public PlanarCube(Context context) {
        super(context);
        init(context, null);
    }

    /**
     * Constructeur XML
     *
     * @param context
     * @param attrs
     */
    public PlanarCube(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    /**
     * Initialisation des éléments graphiques du cube et de la gestion des gestes
     *
     * @param context
     * @param attrs
     */
    private void init(Context context, @Nullable AttributeSet attrs) {
        mStickers = new int[FACES];
        mPaints = new Paint[COLORS];
        mCubiePaint = new Paint();
        mCubiePaint.setStyle(Paint.Style.STROKE);
        mCubiePaint.setColor(0xFF000000);
        mCubiePaint.setAntiAlias(true);

        for (int i = 0; i < COLORS; i++) {
            mPaints[i] = new Paint();
            mPaints[i].setStyle(Paint.Style.FILL);
            mPaints[i].setColor(FACESCOLOR[i]);
            mPaints[i].setAntiAlias(true);

        }

        for (int i = 0; i < FACES; i++) {
            mStickers = DEFAULTCOLOR.clone();
        }
        mGestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {

            public boolean onDown(MotionEvent event) {
                Log.d("DEBUG", "onDown: " + event.toString());
                return true;
            }

            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                Log.d("DEBUG", "onFling: " + e1.toString() + e2.toString());

                int direction = 0;
                double angle = Math.atan2(velocityY, velocityX);

                if (Math.abs(angle) < Math.PI / 4) {
                    direction = 0;
                } else if (Math.abs(angle + Math.PI / 2) < Math.PI / 4) {
                    direction = 1;
                } else if (Math.abs(angle - Math.PI / 2) < Math.PI / 4) {
                    direction = 2;
                } else {
                    direction = 3;
                }
                int cube = getPlanarNum(new Point((int) e1.getX(), (int) e1.getY()));
                if (mPlanarCubeListener != null && (cube != -1)) {
                    mPlanarCubeListener.onMove(MOVE[cube][direction]);
                }
                return true;
            }
        });
    }

    /************************************************************************************
     *
     *                           Getters
     *
     ***********************************************************************************/

    public int[] getStickers(){
        return mStickers;
    }

/************************************************************************************
 *
 *                           Public methods
 *
 ***********************************************************************************/

    /**
     * colore une face du cube
     * L'initialisation d'une ou plusieurs faces de cette manière ne permet pas ensuite d'appliquer
     * un mouvement.
     * Pour remplir un cube ainsi, il faut l'avoir préalablement vidé via la méthode <b>cancel()</b>.
     * @param fillOffset : quadrant pour débuter le remplissage 0, 1, 2, ou 3
     * @param colors : table contenant les indexes des couleurs pour les 9 cubies à colorer
     * @param test : if true, a test is made to know if face was already filled (cube reading error detection)
     * @return false si la face était déjà remplie
     */
    public boolean fillFace(int fillOffset, int colors[], boolean test){

        for(int i=0;i<8;i++) {
            if (test && (mStickers[CUBIESINDEX[colors[8]][i]] != 6)) return false;
            if (i + fillOffset * 2 < 8) {
                mStickers[CUBIESINDEX[colors[8]][i + fillOffset * 2]] = colors[i];
            } else {
                mStickers[CUBIESINDEX[colors[8]][i + fillOffset * 2 - 8]] = colors[i];
            }
        }
        invalidate();
        return true;
    }

    /**
     * Applique une rotation de <b>rotationOffset<b/> quandrants horaires aux éléments affichés sur la face <b>face<b/>
     * @param face
     * @param rotationOffset
     */
    public void rotateFace(int face,int rotationOffset){
        int colors[]=new int[9];
        //read
        colors[8] = face;
        for(int i=0;i<8;i++)
            colors[i] = mStickers[CUBIESINDEX[face][i]];
        //write
        fillFace(rotationOffset, colors,false);
    }






    /**
     * Trace l'ensemble du cube en gris
     */
    public void cancel(){
        for (int i = 0; i < 48; i++)
            mStickers[i] = 6;     // gris
        for (int i = 48; i < 54; i++)
            mStickers[i] = i-48;     // centres

    }


    /**
     * Mise à jour du cube
     *
     * @param cubePosition : description de Singmaster du cube
     */
    public void update(CubePosition cubePosition) {
        if (cubePosition != null) {
            int j = 0;
            for (int i = 0; i < 12; i++) {
                mStickers[j++] = DEFAULTCOLOR[2 * cubePosition.getCubie(i).getPos() + cubePosition.getCubie(i).getOri()];
                mStickers[j++] = DEFAULTCOLOR[2 * cubePosition.getCubie(i).getPos() + 1 - cubePosition.getCubie(i).getOri()];
            }


            for (int i = 12; i < 20; i++) {
                mStickers[j++] = DEFAULTCOLOR[24 + 3 * (cubePosition.getCubie(i).getPos() - 12) + cubePosition.getCubie(i).getOri()];
                mStickers[j++] = DEFAULTCOLOR[24 + 3 * (cubePosition.getCubie(i).getPos() - 12) + (cubePosition.getCubie(i).getOri() + 1) % 3];
                mStickers[j++] = DEFAULTCOLOR[24 + 3 * (cubePosition.getCubie(i).getPos() - 12) + (cubePosition.getCubie(i).getOri() + 2) % 3];
            }
        }
        invalidate();
    }


    /**
     * Dessin du cube
     *
     * @param canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        //canvas.drawARGB(0, 225, 225, 255);
        super.onDraw(canvas);
        int cubeWidth = (getWidth() * 9 > getHeight() * 12) ? getHeight() / 9 : getWidth() / 12;
        int verticalPadding = (getHeight() - 9 * cubeWidth) / 2;
        int horizontalPadding = (getWidth() - 12 * cubeWidth) / 2;
        setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding);
        Rect r = new Rect();
        for (int i = 0; i < FACES; i++) {
            canvas.drawRect(getPaddingLeft() + cubeWidth * FACESPOS[i][0], getPaddingTop() + cubeWidth * FACESPOS[i][1],
                    getPaddingLeft() + cubeWidth * (FACESPOS[i][0] + 1), getPaddingTop() + cubeWidth * (FACESPOS[i][1] + 1), mPaints[mStickers[i]]);
            canvas.drawRect(getPaddingLeft() + cubeWidth * FACESPOS[i][0], getPaddingTop() + cubeWidth * FACESPOS[i][1],
                    getPaddingLeft() + cubeWidth * (FACESPOS[i][0] + 1), getPaddingTop() + cubeWidth * (FACESPOS[i][1] + 1), mCubiePaint);
        }

    }


    /**
     * Gestion de l'interaction avec le cube
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mGestureDetector.onTouchEvent(event)) {
            return true;
        }
        return super.onTouchEvent(event);
    }


    /**
     * Gestion du layout
     * @param widthMeasureSpec
     * @param heightMeasureSpec
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int specWidth = MeasureSpec.getSize(widthMeasureSpec);
        int specHeight = MeasureSpec.getSize(heightMeasureSpec);

        // prendre le minimum entre widthSize/12 et heightSize/9
        // ajuster l'autre
        float unitCubeSize = Math.min((float)specWidth/12,(float)specHeight/9);
        int desiredWidth = (int)(unitCubeSize* 12);
        int desiredHeight = (int)(unitCubeSize* 9);

        // par défaut, ne rien changer
        int width=specWidth;
        int height=specHeight;

        // si on peut, limiter à l'espace nécessaire uniquement
        if(widthMode == MeasureSpec.AT_MOST){
            width = Math.min(desiredWidth,specWidth);
        }
        if(heightMode == MeasureSpec.AT_MOST){
            height = Math.min(desiredHeight,specHeight);
        }

        setMeasuredDimension(width,height);

    }




/************************************************************************************
 *
 *                           Méthodes privées
 *
 ***********************************************************************************/

    /**
     * indique le numéro de la face correspondant à la coordonnée fournie
     *
     * @param point : coordonnées du cube
     * @return indice de la face sélectionnée
     */
    private int getPlanarNum(Point point) {
        int faceIndex, idx, idy;
        int width = getWidth() - getPaddingLeft() - getPaddingRight();
        int height = getHeight() - getPaddingBottom() - getPaddingTop();

        idx = (width != 0) ? (int) Math.floor(((float) (point.x - getPaddingLeft()) / width * 12f)) : 0;
        idy = (height != 0) ? (int) Math.floor(((float) (point.y - getPaddingTop()) / height * 9f)) : 0;
        if ((idx < 0) || (idx > 11)) idx = 0;
        if ((idy < 0) || (idy > 8)) idy = 0;

        return FACENB[idy][idx];
    }


}
