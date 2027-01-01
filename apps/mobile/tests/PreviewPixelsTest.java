package studio.omnilens.engine;
public class PreviewPixelsTest {
    public static void main(String[] args) throws Exception{
        Filters.PreviewQueue queue=new Filters.PreviewQueue();
        assert queue.request(100);
        for(int i=99;i>=0;i--)assert !queue.request(i);
        assert !queue.finish(100)&&queue.latest()==0;
        assert queue.request(queue.latest())&&queue.finish(0);
        assert queue.request(45)&&!queue.request(50)&&!queue.request(45)&&queue.finish(45);
        assert queue.request(0)&&!queue.request(45);
        assert !queue.finish(0)&&queue.latest()==45;
        assert queue.request(queue.latest())&&queue.finish(45);
        assert queue.request(80)&&!queue.cancelled();
        queue.close();
        assert queue.cancelled()&&!queue.finish(80)&&!queue.request(90);
        System.out.println("Filter queue passed: 100 rapid changes, return to same strength, comparison restore and dismissal");
        for(boolean constrained:new boolean[]{false,true})for(boolean reference:new boolean[]{false,true}){
            int max=reference?320:(constrained?800:1600);
            java.util.List<Integer> calls=new java.util.ArrayList<>();
            int edgeLimit=PreviewPixels.open(reference,constrained,n->{
                calls.add(n);
                if(n==max)throw new OutOfMemoryError();
                return n;
            });
            assert edgeLimit==max/2&&calls.equals(java.util.Arrays.asList(max,max/2));
            calls.clear();
            try{
                PreviewPixels.open(reference,constrained,n->{calls.add(n);throw new OutOfMemoryError();});
                throw new AssertionError();
            }catch(OutOfMemoryError expected){assert calls.size()==2;}
            calls.clear();
            try{
                PreviewPixels.open(reference,constrained,n->{calls.add(n);throw new java.io.IOException();});
                throw new AssertionError();
            }catch(java.io.IOException expected){assert calls.size()==1;}
        }
        System.out.println("Decode retry passed for photos and references under normal and constrained memory");
        assert PreviewPixels.divider(-10,100,500)==100;
        assert PreviewPixels.divider(320.5f,100,500)==320.5f;
        assert PreviewPixels.divider(800,100,500)==500;
        int[] image=new java.util.Random(42).ints(1600*1600).toArray();
        int[] copy=image.clone();
        PreviewPixels.edit(copy,1600,0,1,0,0);
        assert java.util.Arrays.equals(copy,image);
        PreviewPixels.edit(copy,1600,3,0,0,1);
        for(int i=0;i<copy.length;i++){
            int p=copy[i];
            assert (p>>>24)==(image[i]>>>24);
            assert (p&255)==((p>>8)&255)&&(p&255)==((p>>16)&255);
        }
        int[] colors={0xffff00ff,0xffffff00,0xffffffff,0xff000000};
        PreviewPixels.edit(colors,2,0,1,1,0);
        assert java.util.Arrays.equals(colors,new int[]{0xff9900ff,0xffffcc00,0xffffffff,0xff000000});
        int[] edge=new int[9];
        edge[4]=0xff606060;
        PreviewPixels.edit(edge,3,0,1,0,1);
        assert edge[4]==0xffc0c0c0;
        System.out.println("Preview passed: 1600 square identity, grayscale, alpha, film and detail");
    }
}
