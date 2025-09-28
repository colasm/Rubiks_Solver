package com.example.rubikssolver.resolution;

/**
 * Une classe d'indexation N-aire de positions du cube
 *
 * Fait correspondre un indice à un descripteur du cube
 * représentable par un nombre N-aire
 */
public abstract class NaryIndexer extends Indexer {

    // table intenne utile à la conversion binaire décimale
    private int mNaryTable[];
    private int mN;

    /*****************************************
     *
     * @param digit : nombre de digits
     * @param n : base de représentation
     *
     ****************************************/
    public NaryIndexer(int digit,int n) {
        super();
        mN = n;
        mNaryTable = new int[digit];
        mNaryTable[0] = 1;
        for (int i = 1; i < digit; i++) {
            mNaryTable[i] = mN * mNaryTable[i - 1];
        }
    }



    /**************************************************************************
     *
     *                              Méthodes privées
     *
     *************************************************************************/


    /**
     * Convertion d'un tableau binaire en un index
     * @param a : tableau binaire
     * @return index
     */
    protected int nary2Idx(int[] a){
        int res = 0;
        for (int i = 0; i < mNaryTable.length; i++) {
            if(a[i] != 0){
                res += a[i] * mNaryTable[i];
            }
        }
        return res;
    }

    /**
     * Convertion d'index en tableau binaire
     * @param idx
     * @return tableau binaire
     */
    protected int[] idx2Nary(int idx){
        int[] a = new int[mNaryTable.length+1];
        int parity = 0;
        for(int k=a.length-2;k>=0;k--){
            a[k] = idx/mNaryTable[k];
            idx %= mNaryTable[k];
            parity += a[k];
        }
        a[a.length-1] = parity%mN;
        return a;
    }










}