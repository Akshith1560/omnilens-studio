package studio.omnilens.engine;

public class ExitTaskTest {
    public static void main(String[] args){
        for(ExitTask task:ExitTask.values()){
            byte[] token=task.summary();
            assert token.length<=128;
            assert ExitTask.describe(token).equals(task.label);
            token[0]=0;
            assert ExitTask.describe(token).isEmpty();
            assert ExitTask.describe(task.summary()).equals(task.label);
        }
        assert ExitTask.describe(null).isEmpty();
        assert ExitTask.describe("content://gallery/private.jpg".getBytes()).isEmpty();
        assert ExitTask.editor(1)==ExitTask.PHOTO;
        assert ExitTask.editor(3)==ExitTask.CAMERA;
        assert ExitTask.editor(4)==ExitTask.COLOR;
        for(int i=10;i<=12;i++)assert ExitTask.editor(i)==ExitTask.EXPORT;
        System.out.println("Exit task labels passed: six bounded tokens, unknown data ignored, editor routing");
    }
}
