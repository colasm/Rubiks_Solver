package com.example.rubikssolver.resolution;
import com.example.rubikssolver.CubePosition;

/**
 * Une classe d'indexation de positions du cube attribuant un même indice aux cubes présentant les mêmes
 * arêtes dans la tranche centrale horizontale.
 *
 *
 * Principe :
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
public class UDSliceEdgeCombIndexer extends CombIndexer {


    /***********************************************************************************************
     *
     *                                         CONSTRUCTEUR
     *
     **********************************************************************************************/
    public UDSliceEdgeCombIndexer(){
        super(12,4);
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
    @Override
    public CubePosition getPositionOfIndex(int idx){
        return mCubePosition.clear().setUDEdgesPos(idx2Comb(idx));
    }

    @Override
    public int getIndexOfPosition(CubePosition cubePosition){

        return comb2Idx(cubePosition.getUDEdgesPos());
    }

    @Override
    public  int getPristineIndex(){
        mCubePosition.clear();
        mCubePosition.setUDEdgesPos(new int[]{8,9,10,11});
        return getIndexOfPosition(mCubePosition);
    }



}