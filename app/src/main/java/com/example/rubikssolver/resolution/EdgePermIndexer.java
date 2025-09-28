package com.example.rubikssolver.resolution;
import com.example.rubikssolver.CubePosition;
/**
 * Une classe d'indexation des positions des 12 arêtes chacunes dans leur tranche.
 *  Le nombre de positions indexées vaut (4!^3)/2=6912 car ces positions sont des permutations paires.
 *
 *
 */
public class EdgePermIndexer extends Indexer {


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


        int idxLR,idxFB,idxUD;

        idxUD = idx/576;
        idx %= 576;
        idxFB = idx/24;
        idxLR = idx%24;
        idxUD = idxUD*2+(idxFB&1)^(idxLR&1);

        int LR[] = idx2Perm4(idxLR);
        int FB[] = idx2Perm4(idxFB);
        int UD[] = idx2Perm4(idxUD);

        for (int i = 0; i < 4 ; i++) {
            LR[i] *=2;
            FB[i] = FB[i]*2+1;
            UD[i] += 8;
        }
       /* Log.i("G4","position for : "+ idx+" : "+
                LR[0]+" "+LR[1]+" "+LR[2]+" "+LR[3]+","+
                FB[0]+" "+FB[1]+" "+FB[2]+" "+FB[3]+","+
                UD[0]+" "+UD[1]+" "+UD[2]+" "+UD[3]);*/

        return mCubePosition.reset().setUDEdges(UD).setLREdges(LR).setFBEdges(FB);
    }


    /**
     * Génération de l'index associé à une position
     * @param cubePosition
     * @return
     */
    @Override
    public int getIndexOfPosition(CubePosition cubePosition){

        int[] LR =  cubePosition.getLREdges();
        int[] FB =  cubePosition.getFBEdges();
        int[] UD = cubePosition.getUDEdges();

        for (int i = 0; i < 4 ; i++) {
            LR[i] /= 2;
            FB[i] = (FB[i] - 1) /2;
            UD[i] -= 8;
        }

        /**
         * Codage de la permutation de chaque tranche
         * --------------------------------------
         * Pour chaque tranche, la permutation est encodée sous la forme :
         * 2 bits pour encoder la valeur d'indice 0
         * une valeur entre 0 et 2 pour encoder le twist relatif à 0 1 2 3
         * 1 bit pour encoder la parité de la permutation
         *
         * Pour la dernière tranche, on n'encode pas la parité puisque l'ensemble étant pair,
         * les 2 premières fournissent la dernière. Le nombre d'indice généré vaut :
         * Tranche 1 : 24
         * Tranche 2 : 24
         * Tranche 3 : 12
         * soit au total 6912 positions
         */

        int[] LR2 = new int[4];
        int[] FB2 = new int[4];
        int[] UD2 = new int[4];

        for (int i = 0; i <4 ; i++) {
            LR2[i]= LR[i];UD2[i]= UD[i];FB2[i]= FB[i];
        }


        int idx;
        LR[1] ^= LR[0];
        LR[2] ^= LR[0];
        LR[3] ^= LR[0];
        idx = LR[0]*6+(LR[1]-1)*2+(LR[2]>LR[3]?1:0);

        FB[1] ^= FB[0];
        FB[2] ^= FB[0];
        FB[3] ^= FB[0];
        idx += (FB[0]*6+(FB[1]-1)*2+(FB[2]>FB[3]?1:0))*24;

        UD[1] ^= UD[0];
        idx += (UD[0]*3+(UD[1]-1))*576;
   /*     Log.i("G4","Index for"+
                LR2[0]+" "+LR2[1]+" "+LR2[2]+" "+LR2[3]+","+
                FB2[0]+" "+FB2[1]+" "+FB2[2]+" "+FB2[3]+","+
                UD2[0]+" "+UD2[1]+" "+UD2[2]+" "+UD2[3]+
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


    /**
     *
     * @param idx
     * @return
     */
    private int[] idx2Perm4(int idx) {
        int[] tab = new int[4];
        int swap;

       // récupération du premier digit
        tab[0] = idx / 6;
        idx %= 6;

        // restitution du second
        tab[1] = (idx/2+1) ^ tab[0];

        // recherche des 2 suivants
        int k = 2;
        for (int i = 0; i < 4; i++) {
            if ((tab[0] != i) && (tab[1] != i))
                tab[k++] = i;
        }

        // si impaire, permutation des 2 derniers
        if (idx % 2 == 1) {
            swap = tab[2];
            tab[2] = tab[3];
            tab[3] = swap;

        }

    //    Log.i("PERM","indice : "+idx+" Perm : "+tab[0]+" "+tab[1]+" "+tab[2]+" "+tab[3]);
        return tab;
    }
}
