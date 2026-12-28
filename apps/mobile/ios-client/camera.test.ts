import {cameraZoom,orientation,opacity} from "./camera"
test("no device-dependent digital zoom",()=>expect(cameraZoom).toBe(0))
test("orientation",()=>expect(orientation(Math.PI/2,0,-Math.PI/2)).toEqual({pitch:90,roll:0,yaw:270}))
test("overlay bounds",()=>expect([opacity(-1),opacity(0.5),opacity(1)]).toEqual([0,0.5,0.8]))
