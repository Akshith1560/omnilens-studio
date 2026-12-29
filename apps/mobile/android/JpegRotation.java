package studio.omnilens.engine;

/** OrientationEventListener angles, independent of the portrait-locked UI. */
final class JpegRotation {
    private int quadrant=-1;

    void reset(){quadrant=-1;}

    void update(int degrees){
        if(degrees<0||degrees>=360)return; // Flat phone or invalid reading.
        if(quadrant>=0){
            int distance=Math.abs(degrees-quadrant);
            // Five degrees of hysteresis on each side of a diagonal.
            if(Math.min(distance,360-distance)<50)return;
        }
        quadrant=((degrees+45)/90*90)%360;
    }

    int rear(int sensor){
        return (sensor+Math.max(0,quadrant))%360;
    }
}
