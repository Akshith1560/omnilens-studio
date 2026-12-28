// Linear ACEScg input. LUT rows are red-fastest, interpolated in display space.
struct Settings {
 frame: vec4f, // tile width, height, grid size, LUT mix
 lo: vec4f, hi: vec4f,
 tone: vec4f, // EV, contrast, curve exponent, saturation
 optics: vec4f, // detail, halation, anamorphic stretch, Petzval
 film: vec4f, // hue radians, luminance gain, density, Display P3 flag
 tile: vec4f, // global origin and image dimensions
 flags:vec4f, curves:array<vec4f,257>, hsl:array<vec4f,8>,
 ranges:vec4f,balance:vec4f,glass:vec4f,grade:array<vec4f,3>,presence:vec4f,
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
 // Opposite aperture samples share a rounded offset. Keep the full 12-tap kernel.
 let dx=vec2f(u.optics.z,0)+t;
 let dy=vec2f(0,u.optics.z*0.5);
 let a=vec2i(round(dx));
 let b=vec2i(round(dx*0.8660254+dy*0.5));
 let d=vec2i(round(dx*0.5+dy*0.8660254));
 let e=vec2i(round(dy));
 let f=vec2i(round(dx*(-0.5)+dy*0.8660254));
 let g=vec2i(round(dx*(-0.8660254)+dy*0.5));
 v=(v+at(p+a)+at(p-a)+at(p+b)+at(p-b)+at(p+d)+at(p-d)
       +at(p+e)+at(p-e)+at(p+f)+at(p-f)+at(p+g)+at(p-g))/13;
 }
 return v;
}
fn sampleCurve(x:f32,ch:u32)->f32{
 let v=clamp(x,0.,1.)*256.;
 let n=min(u32(v),255u);
 return mix(u.curves[n][ch],u.curves[n+1][ch],v-f32(n))+max(x-1.,0.);
}
fn mixer(rgb:vec3f)->vec3f{
 let c=clamp(rgb,vec3f(0),vec3f(1));
 let hi=max(max(c.r,c.g),c.b);
 let lo=min(min(c.r,c.g),c.b);
 let delta=hi-lo;
 if delta<0.000001{return rgb;}
 var hue=(c.g-c.b)/delta;
 if hi==c.g{hue=2.+(c.b-c.r)/delta;}
 else if hi==c.b{hue=4.+(c.r-c.g)/delta;}
 hue=fract(hue/6.);
 let light=(hi+lo)*0.5;
 let sat=delta/max(0.000001,1.-abs(2.*light-1.));
 // Red, orange, yellow, green, aqua, blue, purple, magenta.
 var stops=array<f32,9>(0.,30.,60.,120.,180.,240.,270.,300.,360.);
 var j=0u;
 for(var k=1u;k<8u;k++){if hue*360.>=stops[k]{j=k;}}
 let adjust=mix(u.hsl[j],u.hsl[(j+1)%8],smoothstep(stops[j],stops[j+1],hue*360.));
 let h=hue+adjust.x;
 let s=clamp(sat*(1.+adjust.y+u.balance.z*(1.-sat)),0.,1.);
 let l=clamp(light+adjust.z,0.,1.);
 let hueRGB=clamp(abs(fract(vec3f(h)+vec3f(0.,2./3.,1./3.))*6.-3.)-1.,vec3f(0),vec3f(1));
 return rgb-c+vec3f(l)+(hueRGB-0.5)*s*(1.-abs(2.*l-1.));
}
fn develop(c:vec3f,point:vec2i)->vec3f{
 let p=(vec2f(point)+u.tile.xy+0.5)/u.tile.zw*2.-1.;
 let weights=vec3f(0.272229,0.674082,0.053689);
 let y=dot(c,weights);
 let s=1.-smoothstep(0.,0.55,y);
 let h=smoothstep(0.45,1.,y);
 let zone=dot(u.ranges,vec4f(s,h,s*s*s,h*h*h));
 var v=c*exp2(vec3f(u.balance.x,u.balance.y,-u.balance.x))+zone;
 v=v+u.grade[0].rgb*s+u.grade[1].rgb*(1.-s-h)+u.grade[2].rgb*h;
 v=vec3f(sampleCurve(v.r,0u),sampleCurve(v.g,1u),sampleCurve(v.b,2u));
 let lum=dot(v,weights);
 v+=sampleCurve(lum,3u)-lum;
 v=mixer(v);
 let mean=(at(point+vec2i(2,0))+at(point-vec2i(2,0))+at(point+vec2i(0,2))+at(point-vec2i(0,2)))*0.25;
 let noise=fract(sin(dot(vec2f(point)+u.tile.xy,vec2f(12.9898,78.233)))*43758.54)-0.5;
 v+=(c-mean)*(u.presence.x-u.presence.y)+max(mean-0.7,vec3f(0))*u.presence.z+noise*u.presence.w;
 v=(v-0.18)*exp2(u.balance.w)+0.18;
 return v*max(0.,1.-u.glass.x*dot(p,p));
}
@compute @workgroup_size(8,8)
fn main(@builtin(global_invocation_id) pos:vec3u){
 if any(pos.xy>=vec2u(u.frame.xy)){return;}
 let i=pos.y*u32(u.frame.x)+pos.x;
 let pixel=src[i];
 var x=pixel.rgb;
 if u.flags.x>0. && any(u.glass.yzw!=vec3f(0)){
 let q=(vec2f(pos.xy)+u.tile.xy+0.5)/u.tile.zw-0.5;
 let radial=q*dot(q,q);
 let offset=vec2i(round(radial*u.glass.y*32.));
 let ca=vec2i(round(q*u.glass.z*4.));
 let center=vec2i(pos.xy)+offset;
 x=vec3f(at(center+ca).r,at(center).g,at(center-ca).b);
 let neutral=dot(x,vec3f(0.272229,0.674082,0.053689));
 x=mix(x,vec3f(neutral),clamp(u.glass.w*max(min(x.r,x.b)-x.g,0.),0.,1.));
 }
 if any(u.optics!=vec4f(0)){x=lens(vec2i(pos.xy),x);}
 x=(x*exp2(u.tone.x)-0.18)*u.tone.y+0.18;
 x=pow(max(x,vec3f(0)),vec3f(u.tone.z));
 if u.flags.x>0.{x=develop(x,vec2i(pos.xy));}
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
