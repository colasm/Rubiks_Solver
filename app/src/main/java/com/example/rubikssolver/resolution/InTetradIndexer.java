package com.example.rubikssolver.resolution;
import com.example.rubikssolver.CubePosition;
/**
 * Une classe d'indexation des positions des angles relativement à leur tétrade incluant
 * la discrimination du twist (positions relatives des tétrades).
 *
 * L'indexation fournie par cette classe permet d'extraire un élément (correspondant à 96 positions)
 * tel que la solution du cube est ensuite trouvable par des mouvements U2D2L2R2F2B2
 *
 */
public class InTetradIndexer extends CombIndexer {

    // indices des éléments des tétrades
    Boolean[] isT2;

    /***********************************************************************************************
     *
     *                                         CONSTRUCTEUR
     *
     **********************************************************************************************/
    public InTetradIndexer() {
        super(8,4);
        isT2 = new Boolean[]{true,false,true,false,false,true,false,true};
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

        int [] T2 = new int[4];
        int [] T2pos;
        int [] tetrads = new int[8];
        int [] T2tri = new int[4];
        int swap;

        int tw = idx % 3 ;  // extraction du twist
        idx /= 3;

        int parity = (idx % 2);  // extraction de la parité
        idx /=2;


        //T2[0] = 4; T2[1] = tw + 5; T2[2] = (tw+1)%3+5; T2[3] = (tw+2)%3+5;
        T2[0] = 0; T2[1] = tw + 1; T2[2] = (tw+1)%3+1; T2[3] = (tw+2)%3+1;

        if((parity == 0)^(T2[2]<T2[3])){
            swap = T2[2];
            T2[2] = T2[3];
            T2[3] = swap;
        }


        // reconstruction de l'ordre des tétrades
//        for(int k=0;k<4;k++) T2tri[T2[k]]=4+k;
        for(int k=0;k<4;k++) T2tri[T2[k]]=4+k;

        // Mix des tétrads selon idx
        T2pos = idx2Comb(idx);



        int k = 0;
        int l = 0;
        for (int i = 0; i <8 ; i++) {
            tetrads[i] = ((k<4)&&(T2pos[k]== i))? T2tri[k++] : l++; // si T2 pas tous repositionnés et index pas dans T2, alors positionner l'élément suivant de T1 sinon positionner cet élément de T2
            }
       // return mCubePosition.reset().setTetrads(tetrads);
        return mCubePosition.clear2().setTetrads(tetrads);
    }


    /**
     * Génération de l'index associé à une position
     * @param cubePosition
     * @return
     */
    @Override
    public int getIndexOfPosition(CubePosition cubePosition){
        int[] tetrads =  cubePosition.getTetrads();
        int[] t2Pos = new int[4];
        int[] t1Pos = new int[4];
        int[] t2 = new int[4];
        int[] t1 = new int[4];

        /**
         * Codage de la map inside-oustide tetrad
         * --------------------------------------
         * Les positions des éléments de T2 sont mémorisées puis la combinaison encodée dans
         * idx1 entre 0 et 69.
         * Simultanément, on sépare les tétrades pour oublier l'information d'appartenance à la
         * bonne tétrade : on obtient ainsi 4!^2 = 576 positions
         * Les 2 opérations sont réversibles : la séparation associée à la connaissance
         * de l'indice idx1 permet de restituer la situation effective des éléments.
         * Seules les étapes suivantes définissent des orbites selon les classes d'équivalence
         * par 2 réductions d'espace successifs
         *
         *  1 - Tous les éléments fournissant le même ordre de T2 relativement à T1 sont équivalents :
         *      on a ainsi 24 classes équivalentes de 24 éléments chacun.
         *  2 - Ces 24 classes peuvent être groupées en 6 groupes de 4 pour étiqueter les twists.
         *
         *  On obtient 6 classes de 96 éléments équivalents dont une seule est admissible.
         *
         * 1 - détermination d'une position équivalente ordonnée
         * -------------------------------------------------
         * On reclasse les éléments de T2 selon l'ordre de T1.
         *
         * codage de la position relative des tétrades
         * -------------------------------------------
         * Pour un ordre donné des 2 tétrades, 24 positions de la seconde tétrade sont possibles.
         * Elles se répartissent en 6 classes de 4 appelées twist et dont seule mène à la solution
         * (soit 4 positions seulement).
         *
         */
        int k = 0;
        int l = 0;
        int tw;
        int t2s[]= new int[4];
        int t2PosRel[]= new int[4];

        for (int i = 0; i < 8 ; i++) {
            if (tetrads[i]>3){
                t2PosRel[tetrads[i]-4]=k; // stockage position relative T2 élément -> position
                t2Pos[k++] = i;
            }
            else {
                t1[l++] = tetrads[i];    // stockage valeur T1
            }
        }

        // tri des tétrades

        for (int i = 0; i < 4; i++) t2s[i] = t2PosRel[t1[i]];
        // retour au quandrant 0 X Y Z
        for (int i = 3; i >= 0; i--) t2s[i] ^= t2s[0];

        // encodage du twist (6 possilités dont 1 seule admissible)
        // TODO : manque la prise en compte de la parité de t2s[1]
        return 6 * comb2Idx(t2Pos) + 3 * (t2s[2]>t2s[3]?1:0) + t2s[1]-1;
    }

    /**
     * Retourne l'indice de la position résolue
     * @return
     */
    public  int getPristineIndex(){
        return getIndexOfPosition(mCubePosition.reset());
    }


}
