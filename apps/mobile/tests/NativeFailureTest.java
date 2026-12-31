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
        assert NativeFailure.benchmarkResult(-1,null).contains("initialization");
        assert NativeFailure.benchmarkResult(-2,null).contains("setup");
        assert NativeFailure.benchmarkResult(-6,null).contains("Native engine");
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-7,0})
            assert NativeFailure.benchmarkResult(bad,null).contains("No valid timing");
        for(NativeFailure reason:NativeFailure.values())
            assert NativeFailure.benchmarkResult(1,reason.name()).equals(NativeFailure.describe(true,reason.name()));
        assert NativeFailure.benchmarkResult(16.5999,null).contains("<16.60 ms • Pass");
        assert NativeFailure.benchmarkResult(16.6,null).endsWith("Over budget");
        assert NativeFailure.benchmarkResult(17,null).endsWith("Over budget");
        System.out.println("4K reporting passed: JNI codes, missing timing, service failures and strict budget");
        assert NativeFailure.attemptSummary(0,null)==null;
        assert NativeFailure.attemptSummary(0,"Pass").contains("time unknown");
        assert NativeFailure.attemptSummary(1000,null).contains("Recent app exits");
        assert NativeFailure.attemptSummary(1000,"Pass").endsWith("\nPass");
        assert NativeFailure.attemptSummary(1000,"Low memory").endsWith("\nLow memory");
        System.out.println("4K attempt summary passed: empty, legacy, interrupted, completed and skipped");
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
