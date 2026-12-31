package studio.omnilens.engine;

public class NativeFailureTest {
    public static void main(String[] args){
        for(NativeFailure reason:NativeFailure.values()){
            assert NativeFailure.describe(false,reason.name()).equals("Portrait • "+reason.message);
            assert !NativeFailure.describe(true,reason.name()).contains("person");
        }
        assert NativeFailure.describe(true,null).equals("4K • Processing failed");
        assert NativeFailure.describe(false,"unknown").equals("Portrait • Processing failed");
        for(double ms:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})
            assert !NativeFailure.validTime(ms);
        long reserve=512L*1024*1024,limit=reserve+431308800L;
        assert NativeFailure.benchmarkFits(false,limit,reserve);
        assert !NativeFailure.benchmarkFits(false,limit-1,reserve);
        assert !NativeFailure.benchmarkFits(true,Long.MAX_VALUE,reserve);
        assert !NativeFailure.benchmarkFits(false,0,reserve);
        assert !NativeFailure.benchmarkFits(false,limit,-1);
        assert !NativeFailure.benchmarkFits(false,Long.MAX_VALUE,Long.MAX_VALUE-1);
        assert NativeFailure.benchmarkFits(false,8L<<30,reserve);
        System.out.println("4K memory preflight passed: 7 boundary and pressure cases");
        assert NativeFailure.validTime(16.6);
        assert NativeFailure.validTensor(new int[]{1,256,256,3},3);
        assert NativeFailure.validTensor(new int[]{1,256,256,1},1);
        for(int[] bad:new int[][]{null,{256,256,1},{2,256,256,1},{1,255,256,1},{1,256,128,1},{1,256,256,3}})
            assert !NativeFailure.validTensor(bad,1);
        for(float invalid:new float[]{Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY})
            assert NativeFailure.maskAlpha(invalid)==-1;
        assert NativeFailure.maskAlpha(-1)==0&&NativeFailure.maskAlpha(.5f)==128&&NativeFailure.maskAlpha(2)==255;
        assert NativeFailure.describe(true,"MODEL").equals("4K • Processing failed");
        System.out.println("Native failures passed: 9 categories, portrait tensors and confidence, unknown codes and timing validation");
    }
}
