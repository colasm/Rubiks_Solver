package com.example.rubikssolver.resolution;


import com.example.rubikssolver.CubePosition;

public abstract class Indexer {

    protected CubePosition mCubePosition;

    public Indexer(){
        mCubePosition = new CubePosition();
        mCubePosition.reset();
    }


    public abstract CubePosition getPositionOfIndex(int idx);
    public abstract int getIndexOfPosition(CubePosition cubePosition);
    public  abstract int getPristineIndex();

}
