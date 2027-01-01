package studio.omnilens.engine

import java.util.Arrays

object WhiteBalanceTest {
    @JvmStatic fun main(args: Array<String>){
        check(WhiteBalance.options(null,true).equals(Arrays.asList(0)))
        check(WhiteBalance.options(intArrayOf(-1,0,1,9,100),false).equals(Arrays.asList(0)))
        check(WhiteBalance.options(intArrayOf(0,5,5,8),true).equals(Arrays.asList(0,5,8)))
        check(WhiteBalance.mode(WhiteBalance.LOCK)==1)
        check(WhiteBalance.label(5).equals("Daylight"))
        for (mask in 0 until 256)for (lock in 0 until 2){
            val modes=IntArray(8)
            for (i in 0 until 8)if((mask and (1 shl i))!=0)modes[i]=i+1
            val choices=WhiteBalance.options(modes,lock==1)
            check(choices.get(0)==0)
            check(choices.contains(-1)==(lock==1&&(mask and 1)!=0))
            check(!choices.contains(1))
            for (i in 2..8){
                check(choices.contains(i)==((mask and (1 shl (i-1)))!=0))
                check(WhiteBalance.mode(i)==i&&!WhiteBalance.label(i).isEmpty())
            }
        }
        println("White balance passed: 512 capability combinations, lock mapping, missing and duplicate modes")
    }
}
