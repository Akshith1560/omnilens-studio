struct Layer {size:vec2u, mode:u32, opacity:f32, row0:vec4f, row1:vec4f}
@group(0) @binding(0) var<storage,read> base:array<u32>;
@group(0) @binding(1) var<storage,read> top:array<u32>;
@group(0) @binding(2) var<storage,read> mask:array<f32>;
@group(0) @binding(3) var<storage,read_write> out:array<u32>;
@group(0) @binding(4) var<uniform> u:Layer;
fn overlay(a:vec3f,b:vec3f)->vec3f{return select(2.*a*b,1.-2.*(1.-a)*(1.-b),a>vec3f(0.5));}
fn blend(a:vec3f,b:vec3f)->vec3f{
 switch u.mode{
 case 1u:{return a*b;}
 case 2u:{return a+b-a*b;}
 case 3u:{return overlay(a,b);}
 case 4u:{return min(a,b);}
 case 5u:{return max(a,b);}
 case 6u:{return abs(a-b);}
 case 7u:{return a+b-2.*a*b;}
 case 8u:{return overlay(b,a);}
 case 9u:{
 let d=select(((16.*a-12.)*a+4.)*a,sqrt(a),a>vec3f(0.25));
 return select(a-(1.-2.*b)*a*(1.-a),a+(2.*b-1.)*(d-a),b>vec3f(0.5));
 }
 case 10u:{return min(a+b,vec3f(1));}
 case 11u:{return max(a+b-1.,vec3f(0));}
 case 12u:{return max(a-b,vec3f(0));}
 case 13u:{return min(a/max(b,vec3f(1e-6)),vec3f(1));}
 case 14u:{return min(a/max(1.-b,vec3f(1e-6)),vec3f(1));}
 case 15u:{return max(1.-(1.-a)/max(b,vec3f(1e-6)),vec3f(0));}
 default:{return b;}
 }
}
@compute @workgroup_size(8,8)
fn main(@builtin(global_invocation_id) id:vec3u){
 if any(id.xy>=u.size){return;}
 let i=id.y*u.size.x+id.x;
 let p=(vec2f(id.xy)+0.5)/vec2f(u.size)-0.5;
 let v=vec4f(p,1.,dot(p,p));
 let q=vec2f(dot(u.row0,v),dot(u.row1,v))+0.5;
 if any(q<vec2f(0))||any(q>=vec2f(1)){out[i]=base[i];return;}
 let coord=vec2u(q*vec2f(u.size));let j=coord.y*u.size.x+coord.x;
 let a=unpack4x8unorm(base[i]);let b=unpack4x8unorm(top[j]);
 let f=b.a*u.opacity*clamp(mask[j],0.,1.);
 let alpha=f+a.a*(1.-f);
 let premult=a.rgb*(1.-f)*a.a+f*mix(b.rgb,blend(a.rgb,b.rgb),a.a);
 out[i]=pack4x8unorm(vec4f(premult/max(alpha,1e-6),alpha));
}
