// Linear ACEScg input. LUT rows are red-fastest, interpolated in display space.
struct Settings {
 frame: vec4f, // tile width, height, grid size, LUT mix
 lo: vec4f, hi: vec4f,
 tone: vec4f, // EV, contrast, curve exponent, saturation
 optics: vec4f, // detail, halation, anamorphic stretch, Petzval
 film: vec4f, // hue radians, luminance gain, density, Display P3 flag
 tile: vec4f, // global origin and image dimensions
}
@group(0) @binding(0) var<storage,read> src:array<vec4f>;
@group(0) @binding(1) var<storage,read_write> dst:array<u32>;
@group(0) @binding(2) var<storage,read> cube:array<vec4f>;
@group(0) @binding(3) var<uniform> u:Settings;

fn lookup(c:vec3f)->vec3f{
 let n=u32(u.frame.z);
 let q=clamp((c-u.lo.xyz)/(u.hi.xyz-u.lo.xyz),vec3f(0),vec3f(1))*f32(n-1);
 let p=min(vec3u(q),vec3u(n-2));
 var f=q-vec3f(p);
 var s=vec3u(1,n,n*n);
 let a=dot(p,s);
 if f.x<f.y {f=f.yxz;s=s.yxz;}
 if f.y<f.z {f=f.xzy;s=s.xzy;}
 if f.x<f.y {f=f.yxz;s=s.yxz;}
 let b=a+s.x;let d=b+s.y;
 return cube[a].rgb*(1-f.x)+cube[b].rgb*(f.x-f.y)+cube[d].rgb*(f.y-f.z)+cube[d+s.z].rgb*f.z;
}
fn at(p:vec2i)->vec3f{
 let xy=vec2u(clamp(p,vec2i(0),vec2i(u.frame.xy)-1));
 return src[xy.y*u32(u.frame.x)+xy.x].rgb;
}
fn lens(p:vec2i,c:vec3f)->vec3f{
 let avg=(at(p+vec2i(1,0))+at(p-vec2i(1,0))+at(p+vec2i(0,1))+at(p-vec2i(0,1)))*0.25;
 var v=c+(c-avg)*u.optics.x;
 v+=vec3f(1,0.16,0.03)*max(avg.r-0.75,0.0)*u.optics.y;
 if u.optics.z+u.optics.w>0 {
 let r=(vec2f(p)+u.tile.xy+0.5)/u.tile.zw*2-1;
 let t=vec2f(-r.y,r.x)*u.optics.w;
 var sum=v;
 for(var k=0;k<12;k++){
 let a=f32(k)*0.52359878;
 let delta=vec2f(cos(a)*u.optics.z,sin(a)*u.optics.z*0.5)+t*cos(a);
 sum+=at(p+vec2i(round(delta)));
 }
 v=sum/13;
 }
 return v;
}
@compute @workgroup_size(8,8)
fn main(@builtin(global_invocation_id) pos:vec3u){
 if any(pos.xy>=vec2u(u.frame.xy)){return;}
 let i=pos.y*u32(u.frame.x)+pos.x;
 let pixel=src[i];
 var x=pixel.rgb;
 if any(u.optics!=vec4f(0)){x=lens(vec2i(pos.xy),x);}
 x=(x*exp2(u.tone.x)-0.18)*u.tone.y+0.18;
 x=pow(max(x,vec3f(0)),vec3f(u.tone.z));
 let axis=vec3f(0.57735027);
 let a=u.film.x;
 x=x*cos(a)+cross(axis,x)*sin(a)+axis*dot(axis,x)*(1-cos(a));
 let l=(max(x.r,max(x.g,x.b))+min(x.r,min(x.g,x.b)))*0.5;
 x=mix(vec3f(l),x,u.tone.w)*u.film.y;
 x=x/(1+max(x,vec3f(0))*u.film.z);
 let rgb=vec3f(dot(x,vec3f(1.70505,-0.62179,-0.08326)),dot(x,vec3f(-0.13026,1.1408,-0.01054)),dot(x,vec3f(-0.024,-0.12897,1.15297)));
 var y=rgb;
 if u.film.w>0 {
 y=vec3f(dot(rgb,vec3f(0.82246,0.17754,0)),dot(rgb,vec3f(0.03319,0.96681,0)),dot(rgb,vec3f(0.01708,0.0724,0.91052)));
 }
 y=select(12.92*y,1.055*pow(max(y,vec3f(0)),vec3f(1.0/2.4))-0.055,y>vec3f(0.0031308));
 if u.frame.w>0 {y=mix(y,lookup(y),u.frame.w);}
 dst[i]=pack4x8unorm(vec4f(y,pixel.a));
}
