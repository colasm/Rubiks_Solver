package com.example.rubikssolver.resolution;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;

import com.example.rubikssolver.CubePosition;

import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.Queue;

/**
 * Une classe représentant un tableau indexé conservant les distances d'un descripteur de position
 * au coset du groupe supérieur
 */
public class IndexedTable {


    private int mTable[];
    // TODO change to private
    public Indexer mIndexer = null;
    private int mPermittedMoves[];
    private Handler mHandler;
    private ProgressListener mProgressListener;
    private String mName;

    public static final int TABLE_START = 0;
    public static final int TABLE_DONE = 1;

    public static String lockingObject="test";

    public interface ProgressListener{
        void onBuildinfo(int action,String legend);
    }

    /**
     * Initialisation des éléments de la table des distances
     * @param tableSize : dimension de la table
     * @param permittedMoves : mouvements de cube permis pour explorer les positions de la table
     * @param indexer : indexeur de table (lien entre position du cube et indice table)
     */
    public IndexedTable(String name, int tableSize, int permittedMoves[], Indexer indexer){
        mName = name;
        mTable = new int[tableSize];
        mPermittedMoves = permittedMoves;
        mIndexer = indexer;

        mHandler = new Handler(Looper.getMainLooper()){
            @Override
            public void handleMessage(@NonNull Message msg) {
                super.handleMessage(msg);
                if(mProgressListener != null) {
                    mProgressListener.onBuildinfo(msg.what, (String) msg.obj);
                }
            }


        };
    }





    /**
     * Construction de la table des distances à la solution et installation du listener d'avancement.
     * Principe :
     *  1 - Marquer chaque emplacement comme non visité
     *  2 - Marquer l'emplacement résolu avec la distance 0
     *  3 - Ajouter l'indice de la position résolue dans la file associé
     *  4 - Tant que la file n'est pas vide :
     *      4 - a : extraire un indice de la file et récupérer sa distance d
     *      4 - b : appliquer chaque mouvement autorisé
     *             - s'il mène à un indice visité ne rien faire
     *             - s'il mène à un indice non visité
     *                 - marquer l'emplacement à la distance d+1
     *                 - insérer cet indice dans la file
     *
     */
    public void buildTable(ProgressListener progressListener){
        mProgressListener = progressListener;

        /**
         * Construction des tables : processus bloquant implémenté dans un Thread.
         */
        new Thread(){
            @Override
            public void run() {
                // synchronisé afin de construire les tables séquentiellement
                synchronized(lockingObject){ buildProcess();}
            }
        }.start();

    }


    /**
     * retourne la distance au coset menant au groupe suivant pour un indice donné
     * @param cp
     * @return
     */
    public  int getDistance(CubePosition cp){
        //Log.i("SOLVER","indice test: " + mIndexer.getIndexOfPosition(cp)+", distance :" + mTable[mIndexer.getIndexOfPosition(cp)]);
        return mTable[mIndexer.getIndexOfPosition(cp)];
    }


    /**
     * Construction d'une table
     */
    private void buildProcess(){
        int count = 1;
        int progress = 0;
        int progressPrec = 0;
        Queue<Integer> stateQueue = new LinkedList<>();
        int distance;
        // marquage non visité
        for (int i = 0; i < mTable.length; i++) mTable[i] = -1;

        Message message = Message.obtain();
        message.what = TABLE_START;
        message.obj = mName;
        mHandler.sendMessage(message);

        int idx = mIndexer.getPristineIndex();

        mTable[idx] = 0;
        int idx2;
        stateQueue.add(idx);
        while(stateQueue.size()>0) {
            idx = stateQueue.remove();
            distance = mTable[idx];

            for(int move:mPermittedMoves){
                idx2 = mIndexer.getIndexOfPosition(mIndexer.getPositionOfIndex(idx).applyMove(move));
                if (mTable[idx2] == -1) {
                    // DEBUG
                    if(distance == 0){
                        Log.i("TEST","Index à distance 1 de la position initiale : "+ idx2);
                    }
                    mTable[idx2] = distance + 1;
                    stateQueue.add(idx2);
                }
            }
        }
        Log.i("TEST","Table "+mName+" built !");
        message = Message.obtain();
        message.what = TABLE_DONE;
        message.obj=mName;
        mHandler.sendMessage(message);
    }





    /**
     * Retourne la distance maximale au coset de résolution.
     * @return
     */
    public int getTable1Diameter() {
        int max = 0;
        for (int i = 0; i < mTable.length; i++) {
            if (mTable[i] > max) max = mTable[i];
        }
        return max;
    }

    public int[] getmPermittedMoves(){
        return mPermittedMoves;
    }


    public String toString() {
        return Arrays.toString(mTable);
    }
}
