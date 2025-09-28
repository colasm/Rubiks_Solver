package com.example.rubikssolver.resolution;

import com.example.rubikssolver.CubePosition;
/**
 * Une classe d'indexation Ternaire de positions du cube
 *
 * Fait correspondre un indice à un descripteur d'orientation des angles du cube
 * représentable par un nombre ternaire
 * Seuls 7 angles sont indépendants
 */
public class CornerOriTernaryIndexer extends NaryIndexer {

    /***********************************************************************************************
     *
     *                                         CONSTRUCTEUR
     *
     **********************************************************************************************/
    public CornerOriTernaryIndexer() {
        super(7,3);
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
        return mCubePosition.reset().setCornersOri(idx2Nary(idx));
    }

    @Override
    public int getIndexOfPosition(CubePosition cubePosition){

        return nary2Idx(cubePosition.getCornersOri());
    }

    public  int getPristineIndex(){
        return getIndexOfPosition(mCubePosition.reset());
    }


}