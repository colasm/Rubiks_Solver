package com.example.rubikssolver.capture;

import static java.lang.Math.round;

import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.PointF;

/**
 * Several methods to perform color detection and homography transformations
 * For more informations, @see <a href="https://www.researchgate.net/publication/2873392_Projective_Mappings_for_Image_Warping">ProjectiveMappings for ImageWarping by P. Heckbert</a>
 */
public class ColorDetection {

    /** Calculates the color of single panel of a face
     * @param bitmap Bitmap representing one face of the cube (must be square)
     * @param r row of the panel
     * @param c column of the panel
     * @return mean color index of the given zone
     */
    public static int meanOfArea(Bitmap bitmap,int r,int c){
        int w = bitmap.getWidth(); // or getHeight() as bitmap is a square

        float moyenneR = 0;
        float moyenneG = 0;
        float moyenneB = 0;
        int pixel;

        int panelSize = w/3;
        int origineX = round((c)*panelSize);
        int origineY = round((r)*panelSize);

        // find dominant color in RGB format
        for(int i = 0 ; i < round(panelSize) ; i++){
            for(int j = 0 ; j < round(panelSize) ; j++) {
                pixel = bitmap.getPixel(origineX + i,origineY + j);
                moyenneR += (pixel&0x00FF0000)>>16;
                moyenneG += (pixel&0x0000FF00)>>8;
                moyenneB += (pixel&0x000000FF);
            }
        }

        moyenneR = (float) (moyenneR / 2 / Math.pow(w,2))/255;
        moyenneG = (float) (moyenneG / 2 / Math.pow(w,2))/255;
        moyenneB = (float) (moyenneB / 2 / Math.pow(w,2))/255;

        // convert to HSL
        float value = Math.max(Math.max(moyenneR,moyenneG),moyenneB);
        float minValue = Math.min(Math.min(moyenneR, moyenneG), moyenneB);
        float delta = value - minValue;
        float hue = 0;
        if(delta == 0) hue = 0.0f;
        if(value == moyenneR) hue = 60*(((moyenneG - moyenneB)/delta) % 6);
        if(value == moyenneG) hue = 60*((moyenneB - moyenneR)/delta + 2);
        if(value == moyenneB) hue = 60*((moyenneR - moyenneG)/delta + 4);

        float saturation = 0.0f;
        if(value !=0) saturation = 1-minValue/value;

        // return color among the 6 possibilities (cf. FACESCOLOR in GridSurfaceView)
        if((saturation)<0.2) return 1; // "white"
        if((hue>10)&&(hue<=45)) return 3; //"orange" 10->15
        if((hue>45)&&(hue<=75)) return 0; //"yellow"
        if((hue>75)&&(hue<=180)) return 4; //"green"
        if((hue>180)&&(hue<=300)) return 5; //"blue"
        return 2; //"red"
    }

    /**
     * Calculates the 3*3 homography matrix given 4 target points
     * @param P points used to calculate the matrix
     * @return the 8 first coefficients of the matrix (assuming the last is equal to 1)
     */
    public static float[] getHomographyMatrix(Point... P) {
        float[] system = new float[8];
        float sx = (P[0].x-P[1].x)+(P[2].x-P[3].x);
        float sy = (P[0].y-P[1].y)+(P[2].y-P[3].y);
        float dx1 = P[1].x-P[2].x;
        float dx2 = P[3].x-P[2].x;
        float dy1 = P[1].y-P[2].y;
        float dy2 = P[3].y-P[2].y;

        float z = (dx1*dy2)-(dy1*dx2);
        float g = ((sx*dy2)-(sy*dx2))/z;
        float h = ((sy*dx1)-(sx*dy1))/z;

        system[0]=P[1].x-P[0].x+g*P[1].x;
        system[1]=P[3].x-P[0].x+h*P[3].x;
        system[2]=P[0].x;
        system[3]=P[1].y-P[0].y+g*P[1].y;
        system[4]=P[3].y-P[0].y+h*P[3].y;
        system[5]=P[0].y;
        system[6]=g;
        system[7]=h;

        return system;
    }

    /**
     * Calculates the image of a point (u,v) through the homography characterized by the matrix
     * @param matrix homography matrix obtained with getHomographyMatrix
     * @return coordinates of the transformed point
     */
    public static PointF getTransformedCoordinates(PointF uv, float[] matrix) {
        return new PointF((matrix[0] * uv.x + matrix[1] * uv.y + matrix[2]) / (matrix[6] * uv.x + matrix[7] * uv.y + 1),
                (matrix[3] * uv.x + matrix[4] * uv.y + matrix[5]) / (matrix[6] * uv.x + matrix[7] * uv.y + 1));
    }
}
