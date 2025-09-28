package com.example.rubikssolver;

import androidx.annotation.NonNull;



/**
 * Classe d'interfaçage au cube physique
 *
 * Fournit l'orientation du cube et les méthodes permettant de la trouver
 */
public class PhysicalCube {

    private static int D = 0;
    private static int U = 1;
    private static int F = 2;
    private static int B = 3;
    private static int L = 4;
    private static int R = 5;

    private static final String[] OR_TO_STRING={"D","U","F","B","L","R"};


    private int face0, face1;
    private int [] currentVirtualOrientation = {0,1,2,3,4,5};            // orientation du cube virtuel dans le référentiel physique

    // ligne = cubie en front, colonne = cubie en up
    // lecture : si UL en FU, alors appliquer 3*90
    private static final int[][] ORIENTATION_TO_ROTATION = {
            // DUFBLR
            {0, 2, 3, 1},       // D : FBLR
            {2, 0, 3, 1},       // U : FBLR
            {2, 0, 3, 1},       // F : DULR
            {2, 0, 1, 3},       // B : DULR
            {2, 0, 1, 3},       // L : DUFB
            {2, 0, 3, 1}        // R : DUFB
    };

    // DUFBLR
    // Indique l'indice de la face supérieure une fois connus les indices de deux faces latérales consécutives (séparées par une
    // rotation anti-horaire de la face supérieure. Par exemple si on lit la face0 (F) puis face1 (D), la face supérieure est R.
    private static final int[][] GET_UPPER_FACE = {
            {R, L, F, B},       // D FBLR
            {L, R, B, F},       // U FBLR
            {L, R, U, D},       // F DULR
            {R, L, D, U},       // B DULR
            {B, F, D, U},       // L DUFB
            {F, B, U, D}        // R DUFB
    };




    // Table d'orientation associée à la présentation de la face indiquée (en supposant l'orientation précédente en DUFBLR)
    private static final int [][] AFTER_MOVE_ORIENTATION={
            {D,U,F,B,L,R},      // orientation présentation face 1                            FU
            {D,U,B,F,R,L},      // orientation présentation face 2          (U2)              BU
            {D,U,R,L,F,B},      // orientation présentation face 3          (U)               LU
            {D,U,B,F,R,L},      // orientation présentation face 4          (U2)              RU
            {F,B,D,U,R,L},      // orientation présentation face 5          (U2+TWIST+U)        DL
            {D,U,B,F,R,L},      // orientation présentation face 6          (U2)              UL
            {L,R,B,F,D,U},      // Lay
            {B,F,R,L,D,U},      // Twist
            {D,U,R,L,F,B},      // Down
            {D,U,L,R,B,F},      // Downm
            {D,U,B,F,R,L}       // Down2
    };
    private static int LAY = 6;
    private static int TWIST = 7;
    private static int DOWN = 8;



    public void storeRef1(int [] facetColors){
        face0 = facetColors[8];
    }

    public void storeRef2andSetOrientation(int [] facetColors){
        face1 = facetColors[8];
        int up = getUpFace(face0, face1);
        // orientation première face présentée
        currentVirtualOrientation = new int[6];
        currentVirtualOrientation[1] = up;          //U
        currentVirtualOrientation[2] = face0;       //F
        currentVirtualOrientation[4] = face1;       //L
        currentVirtualOrientation[0] = getOppositeFace(currentVirtualOrientation[1]); //D
        currentVirtualOrientation[3] = getOppositeFace(currentVirtualOrientation[2]); //B
        currentVirtualOrientation[5] = getOppositeFace(currentVirtualOrientation[4]); //R

    }

    /**
     * Modifie l'orientation du cube
     * @param move
     * @return
     */
    public PhysicalCube rotateCube(int move){
        int[] beforeMoveVirtualOrientation = currentVirtualOrientation.clone();
        for(int k=0;k<6;k++)
            // en position k est placé l'élément affiché en colonne k (celui qui se trouvait en AFTER_MOVE_ORIENTATION[move-1][k] précédemment)
            currentVirtualOrientation[k]=beforeMoveVirtualOrientation[AFTER_MOVE_ORIENTATION[move][k]];
        return this;
    }



    /**
     * Retourne l'indice de la face supérieure à partir de 2 faces latérales consécutives lues dans le sens horaire
     *
     * @param face1
     * @param face2
     * @return
     */
    private int getUpFace(int face1, int face2) {
        return GET_UPPER_FACE[face1][face2 - (face2 > face1 ? 2 : 0)];
    }

    /**
     * Détermine la face opposée à idx
     * @param idx
     * @return
     */
    private int getOppositeFace(int idx){
        int offset = 2*(idx/2);
        return offset+((idx-offset==0)?1:0);
    }

    /**
     * For test only
     * @param vOrientation
     */
    public void setVirtualCurrentOrientation(int[] vOrientation){
        currentVirtualOrientation = vOrientation;
    }

    /**
     * transforme l'information d'orientation d'une face en une rotation à appliquer avant
     * d'insérer la face dans le PlanarCube
     *
     * @return multiple de 90° à appliquer
     */
    public int orientationToRotation(int[] f) {
        int offset = f[1] > f[2] ? 2 : 0;       // si U > F
        return ORIENTATION_TO_ROTATION[f[2]][f[1] - offset];
    }


    /**
     * Orientation du cube virtuel dans le référenciel du cube physique
     * @return l'orientation du cube virtuel
     */
    public int[] getCurrentVirtualOrientation() {
        return currentVirtualOrientation;
    }


    /**
     * Orientation du cube physique dans le référentiel virtuel
     * @return l'orientation du cube physique
     */
    private int [] getCurrentPhysicalOrientation(){
        int[] physical = new int[6];
        for(int k=0;k<6;k++)
            physical[currentVirtualOrientation[k]] = k;
        return physical;
    }

    /**
     * Apply same moves as UR to keep orientation valid
     * @param currentVirtualMove
     */
    public void updateOrientation(int currentVirtualMove) {
        int physicalMoveAxis = toPhysicalMove(currentVirtualMove)%6;
        int physicalMoveMagnitude = toPhysicalMove(currentVirtualMove)/6;

        switch(physicalMoveAxis){
            case 0:             //U
                break;
            case 1:             //D
                rotateCube(DOWN+physicalMoveMagnitude);
                break;
            case 2:             //F
                rotateCube(TWIST);
                break;
            case 3:             //B
                rotateCube(TWIST).rotateCube(DOWN+physicalMoveMagnitude);
                break;
            case 4:             //L
                //
                rotateCube(LAY).rotateCube(DOWN+physicalMoveMagnitude);
                break;
            case 5:             //R
                rotateCube(LAY);
                break;
            default:
                break;

        }

    }

    /**
     *
     * @param v Mouvement à appliquer sur le cube virtuel (i.e. orienté)
     * @return Mouvement à appliquer sur le cube réel
     */
    public int toPhysicalMove(int v){
        int majeurV = v%6;
        // correction ordonnancement mouvements selon Cubeposition.
        if(majeurV == 0)
            majeurV = 1;
        else if(majeurV == 1)
            majeurV = 0;
        int mineurV = v/6;
        int majeurP;
        // search majeurV pos in virtual orientation
        for(majeurP=0;majeurP<6;majeurP++){
            if(currentVirtualOrientation[majeurP]==majeurV) break;
        }

        if(majeurP == 0)
            majeurP = 1;
        else if(majeurP == 1)
            majeurP = 0;
     //   if(majeurP == 0) majeurP=1; else if(majeurP==1) majeurP=0; //DIRTY WORKARROUND
        return majeurP+mineurV*6;
    }


    /**
     *
     * @param p Mouvement à appliquer sur le cube physique (i.e. non orienté)
     * @return Mouvement à appliquer sur le cube virtuel
     */
    public int toVirtualMove(int p) {
        int majeurP = p%6;
        // correction ordonnancement mouvements selon Cubeposition.
        if(majeurP == 0)
            majeurP = 1;
        else if(majeurP == 1)
            majeurP = 0;
        int mineurP = p/6;
        int [] currentPhysicalOrientation = getCurrentPhysicalOrientation();
        int majeurV = currentPhysicalOrientation[majeurP];
        return majeurV+mineurP*6;
    }


    @NonNull
    @Override
    public String toString() {
        return "Orientation :"+OR_TO_STRING[currentVirtualOrientation[2]]+","+OR_TO_STRING[currentVirtualOrientation[1]];
    }
}