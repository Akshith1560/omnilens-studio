// Expo's zoom is normalized against a device-dependent maximum. Use the
// unzoomed sensor until the native driver supplies an absolute zoom factor.
export const cameraZoom=0
export function orientation(x:number,y:number,z:number){
 const deg=180/Math.PI
 const degrees=(value:number)=>Math.round(value*deg)
 return {yaw:(degrees(z)+360)%360,pitch:degrees(x),roll:degrees(y)}
}
export function opacity(value:number){return Number.isFinite(value)?Math.max(0,Math.min(0.8,value)):0}

export function splitFraction(x:number,width:number){
 if(!Number.isFinite(x)||!Number.isFinite(width)||width<=0)return .5
 return Math.min(1,Math.max(0,x/width))
}

export function frameGuide(width:number,height:number,ratio:number){
 if(width<=0||height<=0||ratio<=0)return {left:0,top:0}
 return {left:Math.max(0,(width-height*ratio)/2),top:Math.max(0,(height-width/ratio)/2)}
}
