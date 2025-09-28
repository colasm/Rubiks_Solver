package com.example.rubikssolver.resolution;

import static com.example.rubikssolver.CubePosition.*;
import static com.example.rubikssolver.resolution.IndexedTable.TABLE_DONE;

import android.os.Bundle;
import android.util.Log;

import com.example.rubikssolver.CubePosition;

import java.util.ArrayList;
import java.util.LinkedList;


public class Solver implements IndexedTable.ProgressListener, GroupSolver.ProgressListener {

    private CubePosition mInitialCubePosition;
    private CubePosition mCurrentCubePosition;
    private int builtTableNb = 0;
    private int solverLevel = 0;

    private GroupSolver mGroupSolver;

    public enum State {UNINITIALIZED,TABLES_OK,READY_TO_SOLVE,SOLVING,GROUP_DONE};
    private State mSolverState = State.UNINITIALIZED;


    // Tables de résolution
    // 2048 entrées (2^11)
    private IndexedTable ixtG1;

    //2187 entrées (3^7)
    private IndexedTable ixtG2_1;
    //495 entrées (C(12,4))
    private IndexedTable ixtG2_2;

    //420 entrées (C(8,4)*6)
    //private IndexedTable ixtG3_1;
    //70 entrées (C(8,4))
    //private IndexedTable ixtG3_2;

    // 29400 entrées
    private IndexedTable ixtG3;

    // 96 entrées (4!^2/6)
    private IndexedTable ixtG4_1;
    // 6912 entrées (4!^3/2)
    private IndexedTable ixtG4_2;

    private SolverListener mSolverListener;

    public void setSolverListener(SolverListener solverListener){
        mSolverListener = solverListener;
    }

    public Solver(){
    }

    public void setInitialCubePosition(CubePosition initialCubePosition) {
        mInitialCubePosition = initialCubePosition;
        // Tables built and initial position set
        if(mSolverState.ordinal()>State.UNINITIALIZED.ordinal()) {
            setSolverState(State.READY_TO_SOLVE,null);

        }


    }

    /**
     * Clear Solver but not Tables
     */
    public void reset(){
        mSolverState = State.TABLES_OK;
        solverLevel = 0;
    }

    public State getState(){
        return mSolverState;
    }


    private void setSolverState(State ss,Bundle infos){
        mSolverState = ss;
        if(mSolverListener!=null)
            mSolverListener.onSolverStateChanged(mSolverState,infos);

    }

    public void launchTableBuilding(){
        Log.i("TEST","Launching tables build");
        // Declare G1 table
        ixtG1 = new IndexedTable("G1 Table (edge orientation)",
                2048,
                new int[]{U1, D1, F1, B1, R1, L1, Um, Dm, Fm, Bm, Lm, Rm},
                new EdgeOriBinaryIndexer());

        // Declare G2 tables
        ixtG2_1 = new IndexedTable("G2 Table (UD Slice)",
                495,
                new int[]{U1, D1, F2, B2, R1, L1, Um, Dm, Rm, Lm},
                new UDSliceEdgeCombIndexer());

        ixtG2_2 = new IndexedTable("G2 Table (Corner orientation)",
                2187,
                new int[]{U1, D1, F2, B2, R1, L1, Um, Dm, Rm, Lm},
                new CornerOriTernaryIndexer());

        ixtG3 = new IndexedTable("G3 Table (All in One)",
                29400,
                new int[]{U1, D1, F2, B2, R2, L2, Um, Dm},
                new LRSlicesEdgeAndTetradIndexer());

        // Déclare G3 table
/*        ixtG3_1 = new IndexedTable("G3 Table (Up and Low slices)",
                70,
                new int[]{U1, D1, F2, B2, R2, L2, Um, Dm},
                new UDLayersEdgeCombIndexer());

        ixtG3_2 = new IndexedTable("G3 Table (Tetrads in their orbits)",
                420,
                new int[]{U1, D1, F2, B2, R2, L2, Um, Dm},
                new InTetradIndexer());

 */

        // Declare G2 tables
        ixtG4_1 = new IndexedTable("G4 Table (Slices)",
                6912,
                new int[]{U2, D2, F2, B2, R2, L2},
                new EdgePermIndexer());

        ixtG4_2 = new IndexedTable("G4 Table (Tetrads)",
                96,
                new int[]{U2, D2, F2, B2, R2, L2},
                new CornerPermIndexer());

        // Launch tables building threads
        ixtG1.buildTable(this);
        ixtG2_1.buildTable(this);
        ixtG2_2.buildTable(this);
        //ixtG3_1.buildTable(this);
        //ixtG3_2.buildTable(this);
        ixtG3.buildTable(this);
        ixtG4_1.buildTable(this);
        ixtG4_2.buildTable(this);
    }


    public void launchSolver(){
        mCurrentCubePosition = mInitialCubePosition.clone();
        if(mSolverState.ordinal()>=State.READY_TO_SOLVE.ordinal()){
            solverLevel++;
            setSolverState(State.SOLVING,null);
            mGroupSolver = new GroupSolver(ixtG1);
            mGroupSolver.setSolverListener(this);
            mGroupSolver.solve(mCurrentCubePosition);

        }
    }

    @Override
    public void onBuildinfo(int action, String tableName) {
        if(action==TABLE_DONE) builtTableNb++;

        if(builtTableNb==6){
            Log.i("TEST","All tables dones !");
            //String str = ixtG3_1.toString();
            //Log.i("TEST","LEvel2-1 : "+str);
            //str = ixtG3_2.toString();
            //Log.i("TEST","LEvel2-2 : "+str);

            if(mInitialCubePosition !=null)
                setSolverState(State.READY_TO_SOLVE,null);
            else
                setSolverState(State.TABLES_OK,null);
        }
    }


    @Override
    public void onSolverMessage(GroupSolver gs, int event, int data) {
        LinkedList<Integer> solution;
        Bundle b = new Bundle();
        switch (event){
            case GroupSolver.FOUND:
                solution = mGroupSolver.getSolution();
                Log.i("TEST","Résolution du niveau : "+ solverLevel +" ,OK !");
                // send solution to listener
                b.putIntegerArrayList("solution",new ArrayList<Integer>(solution));
                b.putInt("stage",solverLevel);
                // apply solution to cube
                while(!solution.isEmpty()) {
                    mCurrentCubePosition.applyMove(solution.remove().intValue());
                    Log.i("TEST",mCurrentCubePosition.toString());
                }

                switch(solverLevel){
                    case 1:
                        mSolverListener.onSolverStateChanged(State.GROUP_DONE,b);
                        mGroupSolver = new GroupSolver(ixtG2_1,ixtG2_2);
                        break;
                    case 2 :
                        mSolverListener.onSolverStateChanged(State.GROUP_DONE,b);
                        mGroupSolver = new GroupSolver(ixtG3);
                        //mGroupSolver = new GroupSolver(ixtG3_1,ixtG3_2);
                        break;
                    case 3 :
                        mSolverListener.onSolverStateChanged(State.GROUP_DONE,b);
                        mGroupSolver = new GroupSolver(ixtG4_1,ixtG4_2);
                        break;
                    case 4 :
                        mSolverListener.onSolverStateChanged(State.GROUP_DONE,b);
                        break;
                    default:
                        return;
                }
                mGroupSolver.setSolverListener(this);
                mGroupSolver.solve(mCurrentCubePosition);
                solverLevel++;
                // TEST
                break;
            case GroupSolver.PROGRESS:
                b.putInt("stage",solverLevel);
                b.putInt("searchCount",data);
                setSolverState(State.SOLVING,b);
                break;
            default:
                break;
        }
    }

    public interface SolverListener{
    public void  onSolverStateChanged(State s, Bundle b);
    }
}
