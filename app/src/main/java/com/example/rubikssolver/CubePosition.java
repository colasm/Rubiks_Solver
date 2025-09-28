package com.example.rubikssolver;

import androidx.annotation.NonNull;

import com.google.android.material.tabs.TabLayout;

import java.util.Arrays;
import java.util.Random;
import java.util.ResourceBundle;

/**
 * Stockage de la position du cube et gestion des mouvements
 *
 * Utilise la notation de Singmaster
 * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
 */
public class CubePosition implements  Cloneable{

    public static final int U1 = 0;
    public static final int D1 = 1;
    public static final int F1 = 2;
    public static final int B1 = 3;
    public static final int L1 = 4;
    public static final int R1 = 5;
    public static final int Um = 6;
    public static final int Dm = 7;
    public static final int Fm = 8;
    public static final int Bm = 9;
    public static final int Lm = 10;
    public static final int Rm = 11;
    public static final int U2 = 12;
    public static final int D2 = 13;
    public static final int F2 = 14;
    public static final int B2 = 15;
    public static final int L2 = 16;
    public static final int R2 = 17;

    /** Nombre de mouvements aléatoires de mélange */
    private static final int NRANDOM = 50;

    /** description des mouvements */
    private static final int edgePosCycle[][] = {
            {1, 0, 3, 2},  //U : 1 passe en 0, 0 passe en 3, 3 en 2 et 2 en 1
            {7, 4, 5, 6},  //D
            {9, 0, 8, 4},  //F
            {10, 2, 11, 6},//B
            {11, 3, 9, 7}, //L
            {8, 1, 10, 5}}; //R

    private static final int cornerPosCycle[][] = {
            {13, 12, 15, 14},  //U
            {17, 16, 19, 18},  //D : 17 passe en 16, 18 en 17, 19 en 18 et 16 en 19
            {15, 12, 16, 17},  //F
            {19, 13, 14, 18},  //B
            {18, 14, 15, 17},  //L
            {16, 12, 13, 19}}; //R


    private static final int edgeOriChange[][] = {
            {0, 0, 0, 0},  //U
            {0, 0, 0, 0},  //D
            {1, 1, 1, 1},  //F
            {1, 1, 1, 1},  //B
            {0, 0, 0, 0},  //L
            {0, 0, 0, 0}};  //R


    private static final int cornerOriChange[][] = {
            {0, 0, 0, 0},  //U
            {0, 0, 0, 0},  //D
            {1, 2, 1, 2},  //F
            {2, 1, 2, 1},  //B
            {2, 1, 2, 1},  //L
            {2, 1, 2, 1}}; //R

    // seulement 4 lignes car val2 est supérieur donc R et L impossibles sur val1
    private static final int[][] COLOR_TO_EDGE= {
            //  F B L R
            {4,6,7,5},      //D
            {0,2,3,1},      //U
            {-1,-1,9,8},    //F
            {-1,-1,11,10}   //B
    };

    private static final int[][][] COLOR_TO_VERTICE = {{{17,16},{18,19}},    //FR BR BL FL /// FR FL BL BR
            {{15,12},{14,13}}};


    // indice d'un angle en repérage tétrade vers le repèrage singmaster
    private int [] tetradConv = new int[]{0,2,5,7,6,4,1,3};

    // indice d'un angle singmaster vers celui d'un angle en position tétrades
    private int [] tetradConvInv = new int[]{0,6,1,7,5,2,4,3};


    /** Table de stockage des positions des cubies au format singmaster */
    private Cubie[] mSing;

    /**
     * Constructeur : réservation de la table de Singmaster
     */
    public CubePosition() {
        mSing = new Cubie[20];
        for (int i = 0; i < 20; i++) {
            mSing[i] = new Cubie(i,0);
        }

    }


    public CubePosition clear(){
        if(mSing != null){
            for (int i = 0; i < 20; i++) {
                mSing[i].mCubePos = 0;
                mSing[i].mCubeOri = 0;
            }
        }
        return this;
    }

    public CubePosition clear2(){
        if(mSing != null){
            for (int i = 0; i < 20; i++) {
                mSing[i].mCubePos = -1;
                mSing[i].mCubeOri = -1;
            }
        }
        return this;
    }

    /**
     * Exprime le cube représenté sous la forme de Singmaster
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     */
    // UFR : 123 (0) Tétrad
    // URB : 132 (1)
    // UBL : 123 (0)
    // ULF : 132 (1)
    // DRF : 132 (1)
    // DFL : 123 (0)
    // DLB : 132 (1)
    // DBR : 123 (0)



    public CubePosition(int[] pos,int[] ori){
        this();
        for(int k=0;k<20;k++){
            mSing[k].setPos(pos[k]);
            mSing[k].setOri(ori[k]);
        }
    }

    // Construct a CubePosition given the 54 cube facets (sorted in Singmaster order)
    //public CubePosition(int [] stickers) {
    //    this();
    //    setStickers(stickers);
    //        }


    public boolean setStickers(int [] stickers) {
        // count validity
        int[] hist = new int[7];
        Arrays.fill(hist, 0);
        for (int k = 0; k < stickers.length; k++) hist[stickers[k]]++;
        for (int k = 0; k < 6; k++) {
            if (hist[k] != 9) return false;
        }

        // first identify edges
        for (int k = 0; k < 12; k++) {
            int val1 = stickers[2 * k] < stickers[2 * k + 1] ? stickers[2 * k] : stickers[2 * k + 1];
            int val2 = stickers[2 * k] > stickers[2 * k + 1] ? stickers[2 * k] : stickers[2 * k + 1];
            mSing[k].mCubeOri = (val1 == stickers[2 * k + 1]) ? 1 : 0;

            // edge validity
            if (val2 < 0 || val1 > 3) return false;
            if (COLOR_TO_EDGE[val1][val2 - 2] == -1) return false;

            mSing[k].mCubePos = COLOR_TO_EDGE[val1][val2 - 2];
        }
        // TODO : test vertices validity
        // then identify vertices
        for (int k = 12; k < 20; k++) {
            Cubie cubie = findCorner(Arrays.copyOfRange(stickers, 24 + (k - 12) * 3, 24 + (k - 12) * 3 + 3));
            if(cubie.getPos()==-1) return false;
            mSing[k] = cubie;
        }
        return true;
    }

    /**
     * Find the corner cubie (position/orientation) associated with 3 given facets
     * @param corner : 3 faces read in the Singmaster order given by the position of theses facets.
     * @return : the cubie
     */
    private Cubie findCorner(int [] corner){
        int off = 0;
        // Orientation = nombre de décalages à droite avant d'observer D ou U en position 0
        while(corner[0]/2!=0) { // first value not U or D
            off++;
            rotateRight(corner);
        }
        // order second and third
        if(corner[1]>corner[2]) swap(corner,1,2);
        // find place
        int place;
        if((corner[0]>1)||(corner[1]<0)||(corner[1]>3)||(corner[2]<0))
            return new Cubie(-1,0);
        place = COLOR_TO_VERTICE[corner[0]][corner[1]-2][corner[2]-4];
        return new Cubie(place,off);
    }

    private void swap(int [] tab,int idx1,int idx2){
        int dummy = tab[idx2];
        tab[idx2]=tab[idx1];
        tab[idx1] = dummy;
    }

    /**
     * @brief performs a right rotation on facets triplet
     *
     * Warning : the int array is modified after call : no copy done.
     * @param facets
     * @return rotated
     */
    private int[] rotateRight(int[] facets){
        int dummy = facets[2];
        facets[2] = facets[1];
        facets[1] = facets[0];
        facets[0] = dummy;
        return facets;
    }



    /**
     * Cette classe implémente un cubie
     * Le cube est constitué de 20 cubies.
     * Les cubies centraux sont immuables
     * Les cubies d'arête possèdent deux orientations
     * Les cubies d'angle possèdent trois orientations
     */
    public static class Cubie implements Cloneable {
        private int mCubePos;
        private int mCubeOri;

        /**
         * Constructeur
         *
         * @param cubePos : position initiale du cubie
         * @param cubePos : orientation du cubie
         */
        public Cubie(int cubePos, int orient) {
            mCubePos = cubePos;
            mCubeOri = orient;
        }


        /**
         * Efface l'orientation
         */
        public void clearOri() {
            mCubeOri = 0;
        }

        /**
         * affectation de la position
         *
         * @param i : position affectée au cubie
         */
        public void setPos(int i) {
            mCubePos = i;
        }

        public void setOri(int i) {
            mCubeOri = i;
        }


        /**
         * Modification de l'orientation(applicable sur arête)
         *
         * @param amount : 1 : change l'orientation, 0 : laisse l'orientation inchangée
         * @return référence sur le cubie (pour chainage)
         */
        public Cubie flip(int amount) {
            mCubeOri ^= amount;
            return this;
        }


        /**
         * @param amount : amplitude de rotation horaire en multiple de 2pi/3
         * @return reférence sur le cubie (pour chainage)
         */
        public Cubie rotate(int amount) {
            mCubeOri = (mCubeOri + amount) % 3;
            return this;
        }

        public int getPos(){
            return mCubePos;
        }

        public int getOri(){
            return mCubeOri;
        }


    }

    /**
     * Récupération du cubie en position i
     * @param i
     * @return : cubie
     */
    public Cubie getCubie(int i){
        return mSing[i];
    }




    public CubePosition setEdgesPos(int[] pos){
        for (int i = 0; i < 12; i++) {
            mSing[i].mCubePos = pos[i];
        }
        return this;
    }

    public CubePosition setEdgesOri(int[] ori){
        for (int i = 0; i < 12; i++) {
            mSing[i].mCubeOri = ori[i];
        }
        return this;
    }

    public CubePosition setCornersPos(int[] pos){
        for (int i = 0; i < 8; i++) {
            mSing[i+12].mCubePos = pos[i];
        }
        return this;
    }

    public CubePosition setCornersOri(int[] ori){
        for (int i = 0; i < 8; i++) {
            mSing[i+12].mCubeOri = ori[i];
        }
        return this;
    }


    public int[] getEdgesPos(){
        int [] pos = new int[12];
        for (int i = 0; i < 12; i++) {
            pos[i] = mSing[i].mCubePos;
        }
        return pos;
    }

    public int[] getEdgesOri(){
        int [] ori = new int[12];
        for (int i = 0; i < 12; i++) {
            ori[i] = mSing[i].mCubeOri;
        }
        return ori;
    }

    /**
     * Retourne les positions des angles
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     *
     * @return position des 8 angles dans l'ordre de Singmaster
     */
    public int[] getCornersPos(){
        int [] pos = new int[8];
        for (int i = 0; i < 8; i++) {
            pos[i] = mSing[i+12].mCubePos;
        }
        return pos;
    }


    /**
     * Retourne les orientations des angles
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     *
     * @return orientation des 8 angles dans l'ordre de Singmaster
     */

    public int[] getCornersOri(){
        int [] ori = new int[8];
        for (int i = 0; i < 8; i++) {
            ori[i] = mSing[i+12].mCubeOri;
        }
        return ori;
    }

    /**
     * Retourne les positions des arêtes de la tranche UD i.e. FR FL BR BL
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     * @return 4 indices figurant dans la tranche UD
     */

    public int[] getUDEdgesPos(){
        int[] tab = new int[4];
        int k = 0;
        for (int i = 0; i <12; i++) {
            if((mSing[i].getPos() >7)&& (mSing[i].getPos()<12)){
                tab[k++] = i;
            }
        }
        return tab;
    }


    /**
     * place les arêtes de la tranche UD i.e. FR FL BR BL dans cet ordre aux positions indiquées
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     *
     */
    public CubePosition setUDEdgesPos(int [] pos){
        for (int i = 0; i <4 ; i++) {
            mSing[pos[i]].setPos(i+8);
        }
        return this;
    }




    /**
     * retourne les cubies situés dans la tranche UD (i.e aux positions FR FL BR BL)
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     * @return les cubies situés dans la tranche UD
     */
    public int[] getUDEdges(){
        int[] tab = new int[4];
        for (int i = 0; i < 4; i++) {
            tab[i] = mSing[i + 8].mCubePos;
        }
        return tab;
    }


    /**
     * place les cubies fournis dans la tranche UD (i.e aux positions FR FL BR BL)
     * @param tab
     * @return position du cube après placement
     */
    public CubePosition setUDEdges(int [] tab){
        for (int i = 0; i <4 ; i++) {
            mSing[i + 8].mCubePos = tab[i];
        }
        return this;
    }



    /**
     * retourne les arêtes situées sur la tranche U (i.e. UF UR UB UL)
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     * @return table des indices des arêtes situées dans U aux emplacement UF UR UB UL
     */
    public int[] getUEdgesPos(){
        int[] tab = new int[4];
        int k = 0;
        for (int i = 0; i < 12; i++) {
            if((mSing[i].getPos() <4)&&(mSing[i].getPos() >=0))
                tab[k++] = i;
        }
        return tab;
    }

    /**
     * place les arêtes de la face U
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     * @param pos : indice des arêtes à placer dans U
     * @return : position du cube après placement
     */
    public CubePosition setUEdgesPos(int[] pos){
        for(int i = 0;i<4; i++){
            mSing[pos[i]].setPos(i);
        }
        return this;
    }


    /**
     * retourne les arêtes situées sur la face D
     * @return : table des indices d'arêtes
     */
    public int[] getDEdges(){
        int[] tab = new int[4];
        int k = 0;
        for (int i = 0; i <4; i++) {
            tab[i] = mSing[i+4].mCubePos;
        }
        return tab;
    }

    /**
     * place les arêtes de la face D
     * @param pos : indice des arêtes à placer dans D
     * @return : position du cube après placement
     */
/*    public CubePosition setDEdges(int[] pos){
        for(int i = 0;i<4; i++){
            mSing[i+4].mCubePos = pos[i];
        }
        return this;
    }
*/

    /**
     * place les arêtes fournies de la tranche LR
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     *
     * @param pos : indice des arêtes à placer dans LR
     * @return : position du cube après placement
     */
    public CubePosition setLREdges(int[] pos){
        for(int i = 0;i<4; i++){
            mSing[2*i].mCubePos = pos[i];
        }
        return this;
    }


    /**
     * retourne les cubes situés dans la tranche LR
     * @return les cubes situés dans la tranche LR
     */
    public int[] getLREdges(){
        int[] tab = new int[4];
        for (int i = 0; i < 4; i++) {
            tab[i] = mSing[2*i].mCubePos;
        }
        return tab;
    }




    /**
     * place les arêtes de la tranche FB
     * @param pos : indice des arêtes à placer dans FB
     * @return : position du cube après placement
     */
    public CubePosition setFBEdges(int[] pos){
        for(int i = 0;i<4; i++){
            mSing[2*i+1].mCubePos = pos[i];
        }
        return this;
    }

    /**
     * retourne les cubes situés dans la tranche FB
     * @return les cubes situés dans la tranche FB
     */
    public int[] getFBEdges(){
        int[] tab = new int[4];
        for (int i = 0; i < 4; i++) {
            tab[i] = mSing[2*i+1].mCubePos;
        }
        return tab;
    }





    /**
     * Retourne les positions des arêtes de la tranche LR parmi les emplacements des arêtes de LR et FB
     *
     *  UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     *
     * Cette méthode suppose que les éléments de la tranche LR sont soit dans LR soit dans FB
     * @return les 4 indices des arêtes de LR dans le repère LR/FB
     */


    public int[] getLRSlicePos(){
        int[] tab = new int[4];
        int k = 0;
        for (int i = 0; i < 8; i++) {
            if(mSing[i].getPos() %2 == 0){
                tab[k++] = i;
            }
        }
        return tab;
    }




    /**
     * place les indices fournis dans la tranche LR et ceux restant dans FB
     *
     * UF UR UB UL DF DR DB DL FR FL BR BL UFR URB UBL ULF DRF DFL DLB DBR
     */
    public CubePosition setLRSlicePos(int [] pos){
        //  for (int i = 0; i <8 ; i++) {
        //      mSing[i].setPos(-1); // fill with fake odd
        //  }
        for (int i = 0; i < 4 ; i++) {
            mSing[pos[i]].setPos(2*i);
        }
        return this;
    }








    /**
     * Retourne une table contenant les tétrades dans l'ordre UFR,UBL,DFL,DBR,DLB,DRF,URB,ULF
     * @return
     */
    public int [] getTetrads(){
        int[] tetrads = new int[8];
        for (int i = 0; i < 8 ; i++) {
            tetrads[i] = tetradConvInv[mSing[tetradConv[i]+12].mCubePos-12];
            //tetrads[i] = mSing[tetradConv[i]+12].mCubePos-12;
        }
        return tetrads;
    }

    public CubePosition setTetrads(int [] tetrads){
        for (int i = 0; i < 8 ; i++) {
            mSing[tetradConv[i]+12].mCubePos =  tetradConv[tetrads[i]] + 12;
            // mSing[tetradConv[i]+12].mCubePos = tetrads[i]+12;
        }
        return this;
    }



    /**
     * Place le cube dans la position résolue
     */
    public CubePosition reset() {
        for (int i = 0; i < 20; i++) {
            mSing[i].mCubePos = i;
            mSing[i].mCubeOri = 0;
        }
        return this;
    }

    /**
     * Place le cube dans une position aléatoire, résultat de l'enchainement de NRAMDOM mouvements
     * élémentaires aléatoires
     */
    public CubePosition randomize(){
        Random random = new Random();
        for (int i = 0; i <NRANDOM ; i++) {
            applyMove(random.nextInt(6));
        }
        return this;
    }

    /**
     * Indique la validité de la position actuelle
     * Dans les cubes 3x3x3, seules 1/12 des positions sont valides
     * @return vrai si la position est valide
     */
    boolean isValidPos(){
        // test sur les orientations des angles
        int sum = 0;
        Cubie cubieTemp;
        Cubie[] singTemp = new Cubie[20];
        for (int i = 0; i < 20; i++) singTemp[i] = mSing[i];

        for (int i = 0; i < 8; i++) {
            sum +=singTemp[i+12].mCubeOri;
        }
        if(sum%3 !=0) return false;
        // test parité des orientations d'arêtes
        sum = 0;
        for (int i = 0; i < 12; i++) {
            sum +=singTemp[i].mCubeOri;
        }
        if(sum%2 !=0) return false;

        // test parité des permutations (indépendamment des orientations)
        // application d'un tri à bulles
        int swapCount = 0;
        for (int h = 19; h > 0; h--) {
            for (int i = 0; i < h; i++) {
                if (singTemp[i].mCubePos < singTemp[i + 1].mCubePos) {
                    swapCount++;
                    cubieTemp = singTemp[i];
                    singTemp[i] = singTemp[i + 1];
                    singTemp[i + 1] = cubieTemp;
                }
            }
        }
        if(swapCount%2 !=0) return false;
        return true;
    }


    /**
     * Application d'un mouvement parmi UDFBLR,UmDmFmBmLmRm,U2D2F2B2L2R2
     * @param move : mouvement appliqué
     */
    public CubePosition applyMove(int move) {
        if (move > Rm) {
            applySimpleMove(move - U2);
            applySimpleMove(move - U2);
            return this;
        }
        applySimpleMove(move);
        return this;
    }

    /**
     * Application d'un mouvement simple, i.e. quart de tour
     * @param move : mouvement appliqué
     */
    private void applySimpleMove(int move) {
        Cubie tempEdge;
        Cubie tempCorner;

        // rotation horaire
        if (move < Um) {
            // exemple : F : 15 passe en 12, 12 passe en 16, 16 passe en 17, 17 passe en 15
            // chacun est flippé puis rotation
            tempEdge = mSing[edgePosCycle[move][3]].flip(edgeOriChange[move][3]);
            tempCorner = mSing[cornerPosCycle[move][3]].rotate(cornerOriChange[move][3]);

            for (int i = 3; i > 0; i--) {
                mSing[edgePosCycle[move][i]] = mSing[edgePosCycle[move][i - 1]].flip(edgeOriChange[move][i - 1]);
                mSing[cornerPosCycle[move][i]] = mSing[cornerPosCycle[move][i - 1]].rotate(cornerOriChange[move][i - 1]);
            }
            mSing[edgePosCycle[move][0]] = tempEdge;
            mSing[cornerPosCycle[move][0]] = tempCorner;

            //rotation antihoraire
        } else {
            tempEdge = mSing[edgePosCycle[move-6][0]].flip(edgeOriChange[move-6][0]);
            tempCorner = mSing[cornerPosCycle[move-6][0]].rotate(cornerOriChange[move-6][0]);
            for (int i = 1; i <= 3; i++) {
                // exemple : Fm
                mSing[edgePosCycle[move-6][i - 1]] = mSing[edgePosCycle[move-6][i]].flip(edgeOriChange[move-6][i]);
                mSing[cornerPosCycle[move-6][i - 1]] = mSing[cornerPosCycle[move-6][i]].rotate(cornerOriChange[move-6][i]);

            }
            mSing[edgePosCycle[move-6][3]] = tempEdge;
            mSing[cornerPosCycle[move-6][3]] = tempCorner;
        }
    }

    /**
     * Application d'un mouvement sans modification de l'instance
     * @param move
     * @return
     */
    public CubePosition testMove(int move){
        CubePosition cp = this.clone();
        return cp.applyMove(move);
    }



    public CubePosition clone(){
        CubePosition cp = null;
        try{
            cp = (CubePosition) super.clone();
            cp.mSing = new Cubie[20];
            for (int i = 0; i < 20; i++) {
                cp.mSing[i] = new Cubie(getCubie(i).mCubePos,getCubie(i).mCubeOri);
            }

        } catch(CloneNotSupportedException cns){
        }

        return cp;
    }






    /***************************************************************************************
     *
     *                                     Méthodes de debugage
     *
     *************************************************************************************/


    @NonNull
    @Override
    public String toString() {

        String s = "Pos| 0| 1| 2| 3| 4| 5| 6| 7| 8| 9|10|11|12|13|14|15|16|17|18|19|\n";
        s+= "Idx|";
        for (int i = 0; i < 20 ; i++) {
            s += String.format("%1$2s|",mSing[i].mCubePos);
        }
        s = s + "\nOri|";
        for (int i = 0; i < 20 ; i++) {
            s += String.format("%1$2s|",mSing[i].mCubeOri);
        }
        s += "\n";
        return s;
    }


}