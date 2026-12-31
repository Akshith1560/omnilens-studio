package studio.omnilens.engine;

public class ExitTaskTest {
    public static void main(String[] args){
        for(ExitTask task:ExitTask.values()){
            for(long build:new long[]{50,51,Long.MAX_VALUE}){
                byte[] tagged=task.summary(build);
                assert tagged.length<=128;
                assert ExitTask.describe(tagged).equals(task.label+" (build "+build+")");
            }
            assert ExitTask.describe(task.summary(0)).equals(task.label);
            byte[] token=task.summary();
            assert token.length<=128;
            assert ExitTask.describe(token).equals(task.label);
            token[0]=0;
            assert ExitTask.describe(token).isEmpty();
            assert ExitTask.describe(task.summary()).equals(task.label);
        }
        for(String invalid:new String[]{"0/PHOTO","-1/PHOTO","50/UNKNOWN","50/PHOTO/url","9999999999999999999/PHOTO","50/private.jpg"})
            assert ExitTask.describe(("omnilens-v2/"+invalid).getBytes()).isEmpty();
        assert ExitTask.describe(new byte[129]).isEmpty();
        assert ExitTask.memory(0).isEmpty()&&ExitTask.memory(-1).isEmpty();
        assert ExitTask.memory(512).endsWith("<1 MiB");
        assert ExitTask.memory(2048).endsWith("2 MiB");
        System.out.println("Exit history passed: legacy and versioned tasks, invalid summaries and memory units");
        assert ExitTask.describe(null).isEmpty();
        assert ExitTask.describe("content://gallery/private.jpg".getBytes()).isEmpty();
        String empty=ExitTask.report(0,28,"History unavailable",null);
        assert empty.equals("OmniLens Studio • Android API 28\n\nRecent app exits\nHistory unavailable");
        String report=ExitTask.report(64,35,"Native crash","No result recorded");
        assert report.contains("Android API 35 • Installed build 64");
        assert report.endsWith("Recent app exits\nNative crash\n\nLast 4K attempt\nNo result recorded");
        System.out.println("Diagnostic text passed: missing history, build metadata and interrupted 4K attempt");
        assert ExitTask.editor(1)==ExitTask.PHOTO;
        assert ExitTask.editor(3)==ExitTask.CAMERA;
        assert ExitTask.editor(4)==ExitTask.COLOR;
        for(int i=10;i<=12;i++)assert ExitTask.editor(i)==ExitTask.EXPORT;
        System.out.println("Exit task labels passed: six bounded tokens, unknown data ignored, editor routing");
    }
}
