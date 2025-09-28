package com.example.rubikssolver.resolution;
import com.example.rubikssolver.CubePosition;

/**
 * Une classe d'indexation binaire de positions du cube
 *
 * Fait correspondre un indice à un descripteur d'orientation des arêtes du cube
 * représentable par un nombre binaire
 * Seules les orientations de 11 des 12 arêtes sont indépendantes
 */
public class EdgeOriBinaryIndexer extends NaryIndexer {

    // table intenne utile à la conversion binaire décimale
   // private int mBinaryTable[];


    /****************************************************
     *
     * Constructeur
     *
     ***************************************************/
    public EdgeOriBinaryIndexer() {
        super(11,2);
/*        mBinaryTable = new int[digit];
        mBinaryTable[0] = 1;
        for (int i = 1; i < digit; i++) {
            mBinaryTable[i] = 2 * mBinaryTable[i - 1];
        }*/
    }



    /****************************************************
     *
     * Indexeurs
     *
     ***************************************************/

    /**
     * Génération d'une position du cube associée à l'indice idx
     * @param idx : l'indice pour lequel une position doit être générée
     * @return : une position du cube correspondant à idx
     */
    @Override
    public CubePosition getPositionOfIndex(int idx){
        return mCubePosition.reset().setEdgesOri(idx2Nary(idx));
    }

    @Override
    public int getIndexOfPosition(CubePosition cubePosition){

        return nary2Idx(cubePosition.getEdgesOri());
    }

    @Override
    public  int getPristineIndex(){
        return getIndexOfPosition(mCubePosition.reset());
    }

}