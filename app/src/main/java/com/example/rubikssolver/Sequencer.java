package com.example.rubikssolver;


import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;
import android.view.Surface;
import android.widget.Toast;

import com.example.rubikssolver.capture.CubeReader;
import com.example.rubikssolver.resolution.Solver;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;

/**
 * Implémente la queue de commandes à transmettre au robot UR
 * Une seule commande est transmise à la fois.
 * <p>
 * Note : Les commandes suivent la syntaxe suivante :
 * Cmd:Arg1,Arg2 ...
 * Les commandes comprises sont les suivantes
 * <ul>
 *    <li>Down (arguments 1,m,2) : mouvement de couronne inférieure </li>
 *    <li>Up (arguments 1,m,2) : mouvement de couronne supérieure</li>
 *    <li>Front (arguments 1,m,2) : ...</li>
 *    <li>Back (arguments 1,m,2)</li>
 *    <li>Left (arguments 1,m,2)</li>
 *    <li>Right (arguments 1,m,2)</li>
  * <li>Show (argument 1 à 6) : mouvement de présentation caméra (1 : front, 2 back, 3 left, 4 right,
 * 5 up, 6 down)</li>
 * <li>Wait (argument ms)</li>
 * <li>Acquire : commande non transmise mais exécutée en local</li>
 * <li>Acquisition (ON/OFF) : ouvre ou ferme la caméra</li>
 * </ul>
 *
 * Chaque commande transmise donne lieu à un acquittement (echo de la commande transmise)
 */


public class Sequencer implements ImageReader.OnImageAvailableListener,TCPServer.TCPServerListener, Solver.SolverListener {

    private StringQueue mCmdQueue = new StringQueue();  // Pile de stockage des commandes à transmettre
    private TCPServer mTCPServer;
    private SequencerThread mSequencerThread;           // Thread de transmission des commandes
    private boolean mAck = false;                       // Acquittement de commande
    private int totalSolvingCount = 0;
    private HandlerThread mImageProcessingThread;       // Thread d'acquisition des couleurs du cube
    private Handler mImageProcessingHandler;            // Messagerie du Thread
    private CubeReader cubeReader;                      // Instance de gestion camera et d'acquisition des faces du cube
    private ImageReader imageReader;                    // Décodeur d'acquisition caméra et mise à disposition d'une surface
    // TODO : pass back to private
    public PhysicalCube mPhysicalCube;                 // Gestion du cube physique (principalement son orientation)
    // cube graphique
    private PlanarCube mPlanarCube;                     // représentation planaire du cube (dit virtuel)
    // algorithme de résolution (contient la position initiale du cube)
    private Solver mSolver;                             // instance de résolution du cube
    private CubePosition mCubePosition;                 // position du cube (des facets)
    private int mCurrentVirtualMove;                    // mouvement virtuel (référentiel virtuel)

    private SequencerListener mSequencerListener;   // Listener du séquenceur

    final static private String[] MOVE_COMMAND = {"UP:1", "DOWN:1", "FRONT:1", "BACK:1", "LEFT:1", "RIGHT:1",
            "UP:m", "DOWN:m", "FRONT:m", "BACK:m", "LEFT:m", "RIGHT:m",
            "UP:2", "DOWN:2", "FRONT:2", "BACK:2", "LEFT:2", "RIGHT:2"};

    /******************************************************************************************
    *
    *                                  Interface publique
    *
    *****************************************************************************************/


    /**
     * Constructeur
     *
     * Associe les listener et lance le serveur TCP.
     * @param context
     * @param listener
     */
    public Sequencer(Context context, SequencerListener listener) {
        cubeReader = CubeReader.getCubeReader(context);
        mTCPServer = new TCPServer(5005);
        mTCPServer.setTCPServerListener(this);
        mSequencerListener = listener;
        mPhysicalCube = new PhysicalCube();
        mSolver = new Solver();
        mSolver.setSolverListener(this);
        mCubePosition = new CubePosition();
        mSolver.launchTableBuilding();  // Lancement du Thread de construction de table
        mTCPServer.launch();            // lancement du Thread Serveur TCP
            }

    /**
     * Lance de Thread de Séquencement
     */
    public void startSequencer() {

        mSequencerThread = new SequencerThread();
        mSequencerThread.setRunningState(true);
        mSequencerThread.start();
        Log.i("TEST","Sequencer Thread Started !");
    }

    /**
     * Stoppe le séquencement
     */
    public void stopSequencer() {
        mSequencerThread.setRunningState(false);
        mSequencerThread = null;
    }

    /**
     * prepare sequencer to new challenge
     */
    public void resetSequencer(){
        mSolver.reset();
        totalSolvingCount = 0;
    }

    /**
     * Add list of cmds.
     *
     * @param cmdList
     */
    public void putSequence(String[] cmdList) {
        for(String str:cmdList){
            mCmdQueue.addStr(str);
        }
    }

    /**
     * Ajout d'une commande dans la file
     *
     * @param cmd
     */
    public void putCommand(String cmd) {
        mCmdQueue.addStr(cmd);
    }

public Solver.State getSolverState(){
        return mSolver.getState();
}

    public void setCaptureListener(PlanarCube pc){
        mPlanarCube = pc;
    }

    /******************************************************************************************
     *
     *                                  Méthodes privées
     *
     *****************************************************************************************/


    /**
     * Exécution de la prochaine commande dans la pile
     * Exécute un parser sommaire puis lance les méthodes associées
     */
    private void executeNextCmd() {
        Log.i("TEST","Une commande lue !");
        // lecture d'une commande
        String action = mCmdQueue.removeStr();
        Log.i("TEST",action);


        String cmd=parse(action,"CMD");

        switch(cmd){
            case "ACQUISITION" :
                acquisition(parse(action,"ARG1").equals("ON"));
                mAck = true;    //Auto-Ack local functions (here, Ack of asynchronous action but should be ok)
                break;
            case "ACQUIRE" :
                acquire(Integer.parseInt(parse(action,"ARG1")));
                mAck = true;   //Auto-Ack local functions
                break;
            case "SHOW":
                mSequencerListener.onExecutingCmd(action,mCmdQueue.size());
                mTCPServer.write(">"+action+"<");
                break;
            case "RELEASE":
                mSequencerListener.onExecutingCmd(action,mCmdQueue.size());
                mTCPServer.write(">"+action+"<");
                break;
            default:
                // test whether move is referenced to virtual (V) or physical (P) cube
                String [] token = action.split("-");
                mCurrentVirtualMove = Arrays.asList(MOVE_COMMAND).indexOf(token[1]);
                if(token[0].equals("V")){

                    Log.i("MOVES","Position : "+mPhysicalCube.toString()+"\n"+
                            "VirtualMove : " + token[1]+"\n");
                    // traduction to a move to be applied on physical cube
                    mSequencerListener.onExecutingCmd(mPhysicalCube.toString()+"Virtual : "+token[1],mCmdQueue.size());
                    action = MOVE_COMMAND[mPhysicalCube.toPhysicalMove(mCurrentVirtualMove)];
                    Log.i("MOVES","PhysicalMove : " + action +"\n");
                } else{
                    mSequencerListener.onExecutingCmd("Physical : "+token[1],mCmdQueue.size());
                    action =  MOVE_COMMAND[mCurrentVirtualMove];
                }

                mTCPServer.write(">"+action+"<");
                break;
        }

    }


    private String parse(String action,String part) throws NoSuchFieldError{
        String [] vals=action.split("[:,]");
        if (part.equals("CMD")) return vals[0];
        if(part.substring(0,3).equals("ARG"))
            return vals[Character.getNumericValue(part.charAt(3))];
        else throw new NoSuchFieldError();
    }


    /******************************************************************************************
     *
     *                             Classes internes
     *
     *****************************************************************************************/

    // needed for synchronization on class Sequencer
     static public String lockingObject="test";
    /**
     * Thread d'execution des commandes
     */
     private class SequencerThread extends Thread{


        private boolean sequencerRunning = false;


        /**
         * Action du thread de séquencement
         */
        @Override
        public void run() {
            while(sequencerRunning){
                synchronized(lockingObject){
                    if(! mCmdQueue.isEmpty()) {
                        Log.i("SEQUENCER","nb items"+String.valueOf(mCmdQueue.size()));
                        mAck = false;
                        executeNextCmd();
                        while (!mAck) ;
                    }
                }
            }
        }


        /**
         * demande d'arrêt du thread de séquencement
         * @param running
         */
        public void setRunningState(boolean running){
            sequencerRunning = running;
        }

    }


    private class StringQueue extends LinkedList<String> {

        public boolean isEmpty() {
            return (size() == 0);
        }

        public void addStr(String string) {
            addLast(string);
        }

        public String removeStr() {
            return removeFirst();
        }

    }
    /******************************************************************************************
    *
    *                             Actions locales
    *
    *****************************************************************************************/
    /**
     * activation ou desactivation de la production d'image par la caméra. La part la plus importante
     * de cette méthode est lancée dans le Thread principal car camera2 a besoin d'un Looper
     * @param enable
     */
    private void acquisition(boolean enable){
        if(enable){
            Handler cameraHandler = new Handler(Looper.getMainLooper());
            cameraHandler.post(new Runnable() {
                                   @Override
                                   public void run() {
                                       mImageProcessingThread = new HandlerThread("ImageProcessing");
                                       mImageProcessingThread.start();
                                       mImageProcessingHandler = new Handler(mImageProcessingThread.getLooper());

                                       // création du support destination des images
                                       imageReader = ImageReader.newInstance(cubeReader.getCaptureSize().getWidth(),cubeReader.getCaptureSize().getHeight(), ImageFormat.JPEG,2);
                                       imageReader.setOnImageAvailableListener(Sequencer.this,mImageProcessingHandler);
                                       Surface m = imageReader.getSurface();
                                       cubeReader.setupCapture(m);
                                   }
                               });

        }else{
            cubeReader.stopCapture();
            //FIX
            cubeReader.closeCamera();
            imageReader.setOnImageAvailableListener(null,null);
            mImageProcessingThread.quitSafely();
            mImageProcessingHandler = null;
            imageReader = null;

        }
        Log.i("TEST","Quit acquisition");
    }

    /**
     * Acquisition des faces du cube
     */

    private void acquire(int faceIndex) {
        int[] facetColors = cubeReader.getColorIndex();
        // attention, doit être fait sur l'UI Thread
        mPlanarCube.post(new Runnable() {
            @Override
            public void run() { // all done in UI Thread to update UI and keep synchro
                if(faceIndex == 1) {
                    mPlanarCube.cancel();
                }

                if(!mPlanarCube.fillFace(0, facetColors,true)){
                    Toast.makeText(mPlanarCube.getContext(),"Cube mal lu : réglez l'acquisition.",Toast.LENGTH_LONG).show();
                    // empty command stack
                    mCmdQueue.clear();
                    // TODO : send UR to home position
                    putCommand("RELEASE");
                }
                int f[];

                switch(faceIndex){
                    case 1:
                        mPhysicalCube.storeRef1(facetColors);
                        break;
                    case 2 :

                        break;
                    case 3 :
                        mPhysicalCube.storeRef2andSetOrientation(facetColors);
                        f=mPhysicalCube.getCurrentVirtualOrientation();
                        // rotation face frontale du cube virtuel
                        mPlanarCube.rotateFace(f[2], mPhysicalCube.orientationToRotation(f)); // correction F
                        f=mPhysicalCube.rotateCube(1).getCurrentVirtualOrientation(); // U2
                        mPlanarCube.rotateFace(f[2], mPhysicalCube.orientationToRotation(f)); // correction B
                        f=mPhysicalCube.rotateCube(2).getCurrentVirtualOrientation();  // U
                        mPlanarCube.rotateFace(f[2], mPhysicalCube.orientationToRotation(f)); // correction L
                        break;
                    case 4 :
                        f=mPhysicalCube.rotateCube(3).getCurrentVirtualOrientation();  // U2
                        mPlanarCube.rotateFace(f[2], mPhysicalCube.orientationToRotation(f));
                        break;
                    case 5 :
                        f=mPhysicalCube.rotateCube(4).getCurrentVirtualOrientation();  // U2+TWIST
                        mPlanarCube.rotateFace(f[2], mPhysicalCube.orientationToRotation(f)); // correction R / D
                        break;
                    case 6 :
                        f=mPhysicalCube.rotateCube(5).getCurrentVirtualOrientation();  // U2
                        mPlanarCube.rotateFace(f[2], mPhysicalCube.orientationToRotation(f)); // correction U
                        f=mPhysicalCube.rotateCube(5).getCurrentVirtualOrientation();  // U2
                        // first test cube validity
                        if(mCubePosition.setStickers(mPlanarCube.getStickers())) {
                            mSolver.setInitialCubePosition(mCubePosition);
                        } else {
                            // invalid cube
                            Toast.makeText(mPlanarCube.getContext(),"Cube mal lu : réglez l'acquisition.",Toast.LENGTH_LONG).show();
                        }
                        break;

                }

            }});
    }




    //TODO : gérer la desinscription du listener du cubeReader lors de la sortie
    // création de l'intention entre l'activité principale et l'activité de capture
    // pour le stockage des data de retour
    //            if(cubeReader != null)
    //        cubeReader.setCubeReaderListener(null);
    //            if(imageReader != null)
    //        imageReader.close();

    /******************************************************************************************
     *
     *                            Callbacks évènements asynchrones
     *
     *****************************************************************************************/


    /**
     * Called each time a new image is collected by the cam
     *
     * @param imageReader
     */
    @Override
    public void onImageAvailable(ImageReader imageReader) {
        //Log.i("TEST","Image disponible");
        Image image = imageReader.acquireNextImage();
        Image.Plane[] planes = image.getPlanes();
        ByteBuffer buffer = planes[0].getBuffer();
        byte[] bytes = new byte[buffer.capacity()];
        buffer.get(bytes);
        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, null);
        // Récupération de évaluation des couleurs
        if (bitmap != null) {
            cubeReader.project(cubeReader.getCaptureViewSize().getWidth(), cubeReader.getCaptureViewSize().getHeight(), bitmap, false);
            cubeReader.captureFacetsColors();
        //    Log.i("TEST", "Couleurs : " + colorIndex[0] + "," + colorIndex[1] + "," + colorIndex[2] + "," + colorIndex[3] + "," + colorIndex[4] + "," + colorIndex[5] + "," + colorIndex[6] + "," + colorIndex[7] + "," + colorIndex[8]);
        }
        image.close();

    }

    /**
     * Message from UR
     * @param msg
     */
    @Override
    public void onMessageReceived(String msg) {
        // TODO : error management ...
        if((!parse(msg,"CMD").equals("SHOW"))&&(!parse(msg,"CMD").equals("RELEASE"))) {
            mPhysicalCube.updateOrientation(mCurrentVirtualMove); // reorient physical
            Log.i("MOVES","AfterMove orientation : " + mPhysicalCube.toString());

            mCubePosition.applyMove(mCurrentVirtualMove);       //move virtual
            mSequencerListener.onCmdExecuted(mCubePosition,mCmdQueue.size());
        }
        mAck = true;
    }

    @Override
    public void onClientConnection() {
        if(mSequencerListener != null)
            mSequencerListener.onSocketConnected();
    }


    @Override
    public void onSolverStateChanged(Solver.State s, Bundle b) {
        switch(s){
            case READY_TO_SOLVE:
                mSequencerListener.onSolverStateChanged(s,b);
                mSolver.launchSolver();
                break;
            case SOLVING:
                mSequencerListener.onSolverStateChanged(s,b);
                break;
            case GROUP_DONE:
                totalSolvingCount+=b.getIntegerArrayList("solution").size();
                putSequence(toURCommand(b.getIntegerArrayList("solution")));
                b.putInt("solvingCount",totalSolvingCount);
                mSequencerListener.onSolverStateChanged(s,b);
                break;
            default:
                break;
        }


    }

    /**
     * Convert arraylist of integer given by the solver to UR commands
     * @param list
     * @return
     */
    private String[] toURCommand(ArrayList<Integer> list){
        String str[]=new String[list.size()];
        int k=0;
        for(Integer i:list){
            str[k++] = "V-"+MOVE_COMMAND[i.intValue()];
        }
        return str;
    }
    /******************************************************************************************
    *
    *                            Listener du séquenceur
    *
    *****************************************************************************************/

    public interface SequencerListener {
        void onSocketConnected();
        void onExecutingCmd(String cmd,int countLeft);
        void onCmdExecuted(CubePosition cp,int countLeft);
        void onSolverStateChanged(Solver.State s, Bundle b);
    }

}

