package studio.omnilens.engine;

import java.util.ArrayList;
import java.util.Arrays;

public class WhiteBalanceTest {
    public static void main(String[] args){
        assert WhiteBalance.options(null,true).equals(Arrays.asList(0));
        assert WhiteBalance.options(new int[]{-1,0,1,9,100},false).equals(Arrays.asList(0));
        assert WhiteBalance.options(new int[]{0,5,5,8},true).equals(Arrays.asList(0,5,8));
        assert WhiteBalance.mode(WhiteBalance.LOCK)==1;
        assert WhiteBalance.label(5).equals("Daylight");
        for(int mask=0;mask<256;mask++)for(int lock=0;lock<2;lock++){
            int[] modes=new int[8];
            for(int i=0;i<8;i++)if((mask&(1<<i))!=0)modes[i]=i+1;
            ArrayList<Integer> choices=WhiteBalance.options(modes,lock==1);
            assert choices.get(0)==0;
            assert choices.contains(-1)==(lock==1&&(mask&1)!=0);
            assert !choices.contains(1);
            for(int i=2;i<=8;i++){
                assert choices.contains(i)==((mask&(1<<(i-1)))!=0);
                assert WhiteBalance.mode(i)==i&&!WhiteBalance.label(i).isEmpty();
            }
        }
        System.out.println("White balance passed: 512 capability combinations, lock mapping, missing and duplicate modes");
    }
}
