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
        assert NativeFailure.validTime(16.6);
        System.out.println("Native failures passed: 8 categories, unknown codes and timing validation");
    }
}
