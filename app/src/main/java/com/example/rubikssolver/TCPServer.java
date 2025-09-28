package com.example.rubikssolver;

import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class TCPServer implements Runnable{
    static private final String TAG = "TCP server";
    private ServerSocket serverSocket;
    private int mServerPort;
    private Socket clientSocket;
    BufferedReader inputBuffer;
    PrintWriter outputBuffer;
    private Executor mWriteExecutor;
    private TCPServerListener mTCPListener;
    private Thread receiverThread;

    private boolean run = true;


    public TCPServer(int serverPort){
       mServerPort = serverPort;
       receiverThread = new Thread(new Runnable() {
           @Override
           public void run() {
               String msg;
          while(run){
              if(inputBuffer != null){
                  try {
                      msg = inputBuffer.readLine();
                      mTCPListener.onMessageReceived(msg);
                  } catch (IOException e) {
                      e.printStackTrace();
                  }
              }
          }
           }
       });

    }

    public void setTCPServerListener(TCPServerListener serverListener){
        mTCPListener = serverListener;
    }


    /**
     * Thread de création du serveur et lancement du Thread d'écoute
     */
    @Override
    public void run() {

        try {
            serverSocket = new ServerSocket(mServerPort);
            Log.i(TAG,"TCP server launched");

        } catch (IOException e) {
            Log.d(TAG, "run: [exception occurred in creating the socket]" + e.getLocalizedMessage());
        }

        try {
            clientSocket = serverSocket.accept();
            Log.i(TAG,"Socket opened");

            clientSocket.setKeepAlive(true);        // Utile ?
            inputBuffer = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            outputBuffer = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream()));

            // launch receiver Thread
            receiverThread.start();



            mTCPListener.onClientConnection();
        } catch (IOException e) {
            Log.d(TAG, "run: [exception occured accepting connection]" + e.getLocalizedMessage());
        }

    }






    /**
     * Lance le Thread de création serveur, attente client et échanges
     */
    public void launch(){
        run = true;
        new Thread(this).start();
    }

    /**
     * Arret du serveur
     */
    public void stop(){
        run = false;
        write("CLOSING CONNECTION");
        try {
            clientSocket.close();
        } catch (IOException e) {
            clientSocket = null;
        }
    }

    /**
     * Ecriture d'une chaine
     * @param msg
     */
    public void write(String msg) {
        mWriteExecutor = Executors.newSingleThreadExecutor();
        mWriteExecutor.execute(new Runnable() {
            @Override
            public void run() {
                if (outputBuffer != null) {
                    outputBuffer.println(msg);
                    outputBuffer.flush();
                    Log.i(TAG, "Data written : " + msg);
                }
            }
        });
    }




    /**
     * Interface évènement TCP
     */
    public interface TCPServerListener{
        void onClientConnection();
        void onMessageReceived(String msg);
    }

}
