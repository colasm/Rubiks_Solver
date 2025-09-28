package com.example.rubikssolver.resolution;

import android.util.Log;

import java.util.Arrays;

/**
 *  Une classe d'indexation de positions du cube attribuant un même indice aux cubes présentant les mêmes
 *  arêtes dans la tranche centrale horizontale.
 *
 *
 *  Principe :
 *  Soient (ck-1,...,c1,c0) une combinaison de k éléments parmi n. On peut ordonner ces combinaisons par ordre lexicographique
 *  décroissant. On peut alors comparer 2 combinaisons données X et Y : X est inférieur à Y si il existe un indice j
 *  tel que les ci de X et Y sont égaux pour i>j et cj[X]<cj[y].
 *  Pour trouver le rang de Y, il faut trouver le nombre de X satisfaisant cette condition.
 *
 *  Pour simplifier l'expression du problème on peut représenter la combinaison comme un nombre
 *  binaire de n bits dont k sont à 1.
 *
 *  En partant des poids forts : si le bit est à 1, on l'éteint en le reportant parmi les
 *  poids faibles : il y a alors C^k_n-1 possibilités.
 *  puis on recommence en conservant les poids forts et en allant vers les poids faibles.
 *  Le nombre de combinaisons plus faibles que Y
 *  est alors :
 *  Idx = \sum_i=0^{k-1} C^(i+1)_{c_i}
 *
 *  Exemple : la combinaison (4,12) 1 4 6 11 a pour indice Idx =C^1_1+C^2_4+C^3_6+C^4_11= 357
 *
 */
public abstract class CombIndexer extends Indexer {

    // table interne utile à la conversion binaire décimale
    private int mCombinationTable[][];
    // symboles
    private int mN;
    // set
    private int mK;


    /****************************************************
     *
     * Constructeur
     *
     ***************************************************/
    public CombIndexer(int n,int k) {
        super();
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





    /**************************************************************************
     *
     *                              Méthodes privées
     *
     *************************************************************************/



    /**
     * convertit une combinaison ordonnée lexicographiquement en un index
     *
     * @param comb table des combinaisons (dans l'ordre croissant)
     * @return indice
     */
    protected int comb2Idx(int comb[]) {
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
    protected int[] idx2Comb(int idx) {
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