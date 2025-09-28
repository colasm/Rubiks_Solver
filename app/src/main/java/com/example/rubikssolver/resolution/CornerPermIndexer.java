package com.example.rubikssolver.resolution;
import com.example.rubikssolver.CubePosition;
import android.util.Log;

/**
 * Une classe d'indexation des positions des 8 angles chacun dans leur tetrade.
 *  Le nombre de positions indexées vaut (4!^2)/6=96 car ces positions sont des permutations paires.
 *  et sans twist
 *
 */
public class CornerPermIndexer extends Indexer {

    // ordres de T2 admissibles (sans twist ni impair) pour T1=0,1,2,3
    private final static int[][] Tetrads = new int[][]{
            {0,1,2,3},
            {1,0,3,2},
            {2,3,0,1},
            {3,2,1,0}};

    //public CornerPermIndexer(){
    //    super();
    //}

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
    @Override
    public CubePosition getPositionOfIndex(int idx){
        int idx2 = idx;

        int T[] = new int[8];
        int T2[] = new int[4];
        int idxT1,idxT2;

        idxT2 = idx/24;
        idxT1 = idx%24;

   /*     if(idx == 31){
            Log.i("toto","un");
        }
*/

        int T1[] = idx2Perm4(idxT1);

        for (int i = 0; i <4 ; i++) {
                        T[i] = T1[i];
                        T[i+4] = Tetrads[idxT2][i];
        }

        // réordonnancement
        // si 0 1 2 3| 3 1 0 2
        // et T1 = 2 1 3 0
        // T2 = 0 1 2 3
        for (int i = 0; i < 4; i++) T2[i] = T[T1[i] + 4];
        for (int i = 0; i < 4; i++) T[i+4] = T2[i] + 4;

        /*Log.i("G4","position for : "+ idx2+" : "+
                T[0]+" "+T[1]+" "+T[2]+" "+T[3]+" "+
                T[4]+" "+T[5]+" "+T[6]+" "+T[7]);
*/


        return mCubePosition.reset().setTetrads(T);
    }


    /**
     * Génération de l'index associé à une position
     * @param cubePosition
     * @return
     */
    @Override
    public int getIndexOfPosition(CubePosition cubePosition){

        int idx;
        int[] T =  cubePosition.getTetrads();
        int[] Tm =  cubePosition.getTetrads();

        int[] T1 = new int[4];
        int[] T2 = new int[4];
        for (int i = 0; i < 4 ; i++) {
            T[i+4] -= 4;
            T1[i] = T[i];
        }


        /**
         * Codage de la permutation intra-tétrade
         * --------------------------------------
         * Pour chaque tétrade, la permutation est encodée sous la forme :
         * 2 bits pour encoder la valeur d'indice 0
         * une valeur entre 0 et 2 pour encoder le twist relatif à 0 1 2 3
         * 1 bit pour encoder la parité de la permutation
         *
         * Pour la tétrade2 le twist et la parité ne sont pas encodées.
         * Le nombre d'indice généré vaut :
         * Tranche 1 : 24
         * Tranche 2 : 4
         * soit au total 96 positions
         */

        // encodage t2trade 1
        T[1] ^= T[0];
        T[2] ^= T[0];
        T[3] ^= T[0];
        idx = T[0]*6+(T[1]-1)*2+(T[2]>T[3]?1:0);

        // tri de T2 selon T1 (uniquement le premier élément)
        //t2s[t1[i]] = t2[i]-4;
        for (int i = 0; i < 4; i++){
            if(T1[i] == 0) {
                idx += 24 * T[i + 4];
            }
        }

    /*    Log.i("G4","Index for"+
                Tm[0]+" "+Tm[1]+" "+Tm[2]+" "+Tm[3]+" "+
                Tm[4]+" "+Tm[5]+" "+Tm[6]+" "+Tm[7]+
                " : "+ idx);*/
        return idx;
    }

    /**
     * Retourne l'indice de la position résolue
     * @return
     */
    public  int getPristineIndex(){
        return getIndexOfPosition(mCubePosition.reset());
    }


    private int[] idx2Perm4(int idx) {
        int[] tab = new int[4];
        tab[0] = idx / 6;
        idx %= 6;

        tab[1] = (idx/2 + 1) ^ tab[0];

        int k = 2;
        int swap;
        for (int i = 0; i < 4; i++) {
            if ((tab[0] != i) && (tab[1] != i))
                tab[k++] = i;
        }
        if (idx % 2 == 1) {
            swap = tab[2];
            tab[2] = tab[3];
            tab[3] = swap;
        }

        // Xor on lasts
        tab[2] ^= tab[0];
        tab[3] ^=tab[0];

        return tab;
    }
}
