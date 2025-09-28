/*
TODO :
Définir un GroupSolver et des solvers dérivés G1Solver...
Chacun possède un init pour déclarer la ou les tables et un solve spécifique à chaque niveau

 */



package com.example.rubikssolver.resolution;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;

import androidx.annotation.NonNull;

import java.lang.ref.WeakReference;
import java.util.LinkedList;
import com.example.rubikssolver.CubePosition;

/**
 * Une classe qui permet le passage de Gi à Gi+1
 */
public class GroupSolver {


    final static public int FOUND = 0;
    final static public int NOT_FOUND = 1;
    final static public int PROGRESS = 2;
    //
    final static private String[] MOVETEXT = {"U", "D", "F", "B", "L", "R", "Um", "Dm", "Fm", "Bm", "Lm", "Rm", "U2", "D2", "F2", "B2", "L2", "R2"};

    // tables de recherche
    private IndexedTable mIndexedTable1 = null;
    private IndexedTable mIndexedTable2 = null;

    // solution
    LinkedList<Integer> solution = null;


    ProgressListener mSolverListener;

    // Handler d'évènements issus du WorkerThread
    SolverHandler mHandler = null;

    // compteur de noeuds dans la recherche d'une solution
    public int mCounter = 0;


    /**********************************************************************************************
     *
     *                                      CONSTRUCTEURS
     *
     *********************************************************************************************/

    /**
     * Recherche d'un chemin vers un coset du groupe supérieur avec table unique et sans heuristique
     * @param indexedTable1 : table des distances à la solution
     */
    public GroupSolver(IndexedTable indexedTable1){
        mIndexedTable1 = indexedTable1;
        mHandler = new SolverHandler(this);
        solution = new LinkedList<>();
    }


    /**
     * Recherche d'un chemain vers un coset du groupe supérieur avec tables multiples et heuristique
     * @param indexedTable1
     * @param indexedTable2
     */
    public GroupSolver(IndexedTable indexedTable1,IndexedTable indexedTable2){
        mIndexedTable1 = indexedTable1;
        mIndexedTable2 = indexedTable2;
        // interception des messages du workerthread
        mHandler = new SolverHandler(this);
        solution = new LinkedList<>();
    }


    /***********************************************************************************************
     *
     *                                 LISTENER DU WORKERTHREAD DE RESOLUTION
     *
     **********************************************************************************************/

    /**
     * Interface listener
     */
    public interface ProgressListener {
        void onSolverMessage(GroupSolver gs, int event, int data);
    }

    /**
     * Assesseurs
     * @param solverListener
     */
    public void setSolverListener(ProgressListener solverListener){
        mSolverListener = solverListener;
    }

    /**
     * Assesseurs
     * @return
     */
    public ProgressListener getSolverListener(){
        return mSolverListener;
    }


    /***********************************************************************************************
     *
     *                           HANDLER MESSAGERIE WORKERTHREAD
     *
     **********************************************************************************************/

    private static class SolverHandler extends Handler{
        private final WeakReference<GroupSolver> mGs;



        public SolverHandler(GroupSolver groupSolver){
            super(Looper.getMainLooper());
            mGs = new WeakReference<>(groupSolver);
        }

        @Override
        public void handleMessage(@NonNull Message msg) {
            int action = msg.what;
            int data = msg.arg1;
            if(mGs.get().getSolverListener() != null) {
                mGs.get().getSolverListener().onSolverMessage(mGs.get(),action,data);
            }
        }
    }


    /***********************************************************************************************
     *
     *                                ALGORITHMES DE RESOLUTION
     *
     **********************************************************************************************/

    /**
     * Wrapper de résolution
     * @param cubePosition : position actuelle du cube
     */
    public void solve(CubePosition cubePosition){


        if(mIndexedTable2 == null){
            solveWith1Table(cubePosition);
        }else{
            solveWith2Tables(cubePosition);
        }

    }


    /**
     * Recherche du coset Gi en utilisant une unique table
     * Principe :
     *    1 - récupérer l'indice de la position courante ainsi que la distance associée
     *    2 - tant que la distance à la solution n'est pas nulle
     *           - pour chaque mouvement permis :!
     *                      - rechercher l'indice de la position résultante
     *                      - si la distance associée est plus courte
     *                          - mémoriser le mouvement
     *                          - conserver la distance,
     *                          - mémoriser la position
     *                          - passer à l'itération suivante
     *
     * @return série de mouvements permis à effectuer
     */
    private void solveWith1Table(final CubePosition cubePosition) {

        new Thread() {
            @Override
            public void run() {

                CubePosition testedCubePosition;
                CubePosition cp = cubePosition.clone();
                solution.clear();
                int testDist;
                int dist = mIndexedTable1.getDistance(cp);

                while (dist != 0) {
                    int idx = mIndexedTable1.mIndexer.getIndexOfPosition(cp);
                   // Log.i("TEST","Idx position courante : "+ idx + " à distance : "+dist);
                    for (int move : mIndexedTable1.getmPermittedMoves()) {
                        testedCubePosition = cp.testMove(move);

                         int idx2 = mIndexedTable1.mIndexer.getIndexOfPosition(testedCubePosition);
                         testDist = mIndexedTable1.getDistance(testedCubePosition);

                       //  Log.i("TEST","Idx position testée : "+ idx2+ "Distance : "+ testDist);

                        if (testDist < dist) {
                            solution.add(move);
                            cp = testedCubePosition;
                            dist = testDist;
                            break;
                        }
                    }
                }
                mHandler.sendEmptyMessage(FOUND);
            }
        }.start();


    }


    /**
     * Recherche du coset Gi en utilisant deux tables et une heuristique
     * Principe :
     *    1 - récupérer les indices de la position courante ainsi que les distances associées
     *    2 - profondeur = 0
     *    3 - Tant que la solution n'est pas trouvée
     *          - incrémenter la profondeur
     *          - lancer la procédure IDA à profondeur
     *
     * @return série de mouvements permis à effectuer
     */
    private void solveWith2Tables(final CubePosition cubePosition) {

        new Thread() {
            @Override
            public void run() {
                solution.clear();
                int maxDepth = 0;
                boolean found = false;
                while (!found) {
                    found = IDA(cubePosition, 0, maxDepth++, solution);
                    Log.i("TEST","Profondeur de recherche : "+maxDepth);
                }
                //indique que la recherche est terminée
                mHandler.sendEmptyMessage(FOUND);
            }

        }.start();
    }






    /**
     * Recherche de la solution par application de l'algorithme Iterative Depth A*
     * @param cubePosition : position de départ
     * @param depth : profondeur maximale de recherche
     * @param moves : stockage des mouvements de la solution.
     * @return : solution trouvée si vrai.
     */
    private boolean IDA(CubePosition cubePosition, int depth, int maxDepth, LinkedList<Integer> moves) {
        int disto = mIndexedTable1.getDistance(cubePosition);
        int distp = mIndexedTable2.getDistance(cubePosition);
        mCounter += 1;
        if(mCounter %50000 == 0){
            Message.obtain(mHandler,PROGRESS,mCounter,0).sendToTarget();
        }
        // condition d'arrêt : solution trouvée
        if (disto == 0 && distp == 0) {
            Message.obtain(mHandler,PROGRESS,mCounter,0).sendToTarget();
            return true;
        }

        // condition d'arrêt : profondeur trop importante : abandonner
        if (Math.max(disto, distp) + depth > maxDepth) return false;

        // pour tous les mouvements permis
        for (int pos : mIndexedTable1.getmPermittedMoves()) {
            // si remontée après avoir trouvé la solution
            if (IDA(cubePosition.testMove(pos), depth + 1, maxDepth,moves)) {
                moves.addFirst(pos);
                return true;
            }
        }
        return false;
    }


    /**
     * Retourne la séqudence de résolution sous forme d'une chaine de caractère
     * @return : chaine de caractère représentation la séquence de résolution
     */
    public String getSolvingMoves() {
        String resolution = "";
        for (int move : solution) {
            resolution += MOVETEXT[move];
        }
        return resolution;
    }

    public void solvingMoveIsDone(){
        solution.removeFirst();
    }

    public int getNextSolvingMove() {
        if(solution.size() > 0){
            return solution.getFirst();
        }
        return -1;
    }

    public String solvingMoveToString(int move){
        return MOVETEXT[move];
    }

    public LinkedList<Integer> getSolution(){
        return solution;
   }

}

