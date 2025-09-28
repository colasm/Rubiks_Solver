package com.example.rubikssolver.resolution;
import android.util.Log;

import com.example.rubikssolver.CubePosition;

import java.util.Arrays;

/**
 * Une classe d'indexation de positions du cube pour l'étape 3 de l'algortihme de Thistlethwaite.
 * Durant cette étape, il s'agit de rejoindre le groupe G3 en plaçant les arêtes U et D
 * dans leur couronne et en plaçant les angles dans leur tétrad sans twist.
 *
 * La table obtenue comprend 29400 éléments et une distance maximale de 13.
 *
 */
public class LRSlicesEdgeAndTetradIndexer extends InTetradIndexer{

    // ***************************************************
    // Attributs pour combinaison
    // ***************************************************
    // table interne utile à la conversion binaire décimale
    private int mCombinationTable[][];
    // symboles
    private int mN;
    // set
    private int mK;




    /***********************************************************************************************
     *
     *                                         CONSTRUCTEUR
     *
     **********************************************************************************************/
    public LRSlicesEdgeAndTetradIndexer(){
        super();        // constructor for tetrad
        buildCombinationTable(4,8);
    }

    private void buildCombinationTable(int k,int n){
        mK = k;
        mN = n;
        // construction de la table d'indexation des combinaisons
        mCombinationTable = new int[mN+1][mK];
        for (int i = 0; i < mN+1; i++) {
            for (int j = 0; j < mK; j++) {
                mCombinationTable[i][j] = nChoosek(i, j+1);
            }
        }
    }



    /***********************************************************************************************
     *
     *                                          INDEXEURS
     *
     **********************************************************************************************/

    /**
     * Génération d'une position du cube associée à l'indice idx
     * @param idx : l'indice pour lequel une position doit être générée
     * @return : une position du cube correspondant à idx
     */
    public CubePosition getPositionOfIndex(int idx){
        int idxComb = idx/420;
        int idxTetrad = idx-idxComb*420;

        mCubePosition=super.getPositionOfIndex(idxTetrad);
        //mCubePosition.setUEdgesPos(idx2Comb(idx));
        return mCubePosition.setLRSlicePos(idx2Comb2(idxComb));
    }


    public int getIndexOfPosition(CubePosition cubePosition){
        int idxComb = comb2Idx2(cubePosition.getLRSlicePos());
        int idxTetrad = super.getIndexOfPosition(cubePosition);
        return idxComb*420+idxTetrad;
    }

    public  int getPristineIndex(){
        mCubePosition.reset();
        return getIndexOfPosition(mCubePosition);
    }







    private int comb2Idx2(int comb[]) {
        Arrays.sort(comb);
        int res = 0;
        for (int i = 0; i < mK; i++) {
            res += mCombinationTable[comb[i]][i];
        }
        return res;
    }


    /**
     * convertit un indice en position cube
     * @param idx
     * @return
     */

    private int[] idx2Comb2(int idx) {
        int comb[]=new int[mK];
        for (int i = mK-1; i >= 0; --i) {
            int j=0;
            while(mCombinationTable[j++][i]<=idx);
            comb[i] = j-2;
            idx -= mCombinationTable[j-2][i];
        }
        return comb;
    }

    /**
     * Calcule le nombre de combinaisons de k parmi n.
     *
     * @param n nombre de symboles
     * @param k nombre d'éléments choisis
     * @return nchoosek
     */
    private int nChoosek(int n, int k) {
        if (n > 33) Log.e("MATH", "le résultat risque d'être faux du fait de son codage");
        if(k>n) return 0;
        return (int) (fact(n) / fact(k) / fact(n - k));
    }

    /**
     * Calcul du factoriel de n
     * @param n
     * @return factoriel de n
     */
    private long fact(int n) {
        long res = 1;
        for (int i = 1; i <= n; i++) {
            res *= i;
        }
        return res;
    }


}