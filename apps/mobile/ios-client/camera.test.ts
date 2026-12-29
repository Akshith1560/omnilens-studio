import {cameraZoom,orientation,opacity,splitFraction,frameGuide} from "./camera"
test("no device-dependent digital zoom",()=>expect(cameraZoom).toBe(0))
test("orientation",()=>expect(orientation(Math.PI/2,0,-Math.PI/2)).toEqual({pitch:90,roll:0,yaw:270}))
test("overlay bounds",()=>expect([opacity(-1),opacity(0.5),opacity(1)]).toEqual([0,0.5,0.8]))
test("divider clamps drag coordinates and handles missing layout",()=>{
 expect([-1,0,100,200,300].map(x=>splitFraction(x,200))).toEqual([0,0,.5,1,1])
 expect(splitFraction(10,0)).toEqual(.5)
 expect(splitFraction(NaN,200)).toEqual(.5)
})
test("five ratio guides preserve the center and cover one dimension",()=>{
 for(const [w,h] of [[375,600],[768,500],[300,300]]){
  expect(frameGuide(w,h,0)).toEqual({left:0,top:0})
  for(const r of [9/16,4/5,3/4,1,16/9]){
   const {left,top}=frameGuide(w,h,r)
   expect(left*top).toBe(0)
   expect((w-left*2)/(h-top*2)).toBeCloseTo(r)
  }
 }
})
