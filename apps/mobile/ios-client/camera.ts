// Expo's zoom is normalized against a device-dependent maximum. Use the
// unzoomed sensor until the native driver supplies an absolute zoom factor.
export const cameraZoom=0
export function orientation(x:number,y:number,z:number){
 const deg=180/Math.PI
 const degrees=(value:number)=>Math.round(value*deg)
 return {yaw:(degrees(z)+360)%360,pitch:degrees(x),roll:degrees(y)}
}
export function opacity(value:number){return Number.isFinite(value)?Math.max(0,Math.min(0.8,value)):0}
