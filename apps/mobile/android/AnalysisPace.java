package studio.omnilens.engine;

/** Camera2 preview sampling cadence, independent of frame capture rate. */
final class AnalysisPace {
    static boolean pause(int thermal){return thermal>=3;}
    static int delay(int thermal,boolean reference){
        if(pause(thermal))return 1000;
        if(thermal==2)return 250;
        if(!reference||thermal<0)return 200;
        return thermal==1?100:66;
    }
}
