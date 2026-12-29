package studio.omnilens.engine;

/** Android rotation matrices map device axes into world space. Rear lens faces -Z. */
final class AngleTarget {
    private float[] saved;
    double right,up,roll,error;
    boolean pinned(){return saved!=null;}
    void clear(){saved=null;}
    void pin(float[] matrix){saved=matrix.clone();update(matrix);}
    private double dot(float[] current,int axis,int targetAxis){
        double sum=0;
        for(int i=0;i<9;i+=3)sum+=current[i+axis]*saved[i+targetAxis];
        return sum;
    }
    void update(float[] current){
        if(saved==null)return;
        double x=-dot(current,0,2),y=-dot(current,1,2),z=dot(current,2,2);
        double lateral=Math.hypot(x,y);
        error=Math.toDegrees(Math.atan2(lateral,z));
        if(lateral<1e-6){
            right=z<0?180:0;up=0;
        }else{
            right=error*x/lateral;up=error*y/lateral;
        }
        roll=Math.toDegrees(Math.atan2(dot(current,0,1),dot(current,1,1)));
    }
    boolean aligned(){return pinned()&&error<=2&&Math.abs(roll)<=2;}
}
