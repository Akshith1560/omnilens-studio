struct Settings {light:vec4f,size:vec2u,roughness:f32,pad:f32}
@group(0) @binding(0) var<storage,read> colors:array<u32>;
@group(0) @binding(1) var<storage,read> surface:array<vec4f>;
@group(0) @binding(2) var<storage,read_write> result:array<u32>;
@group(0) @binding(3) var<uniform> u:Settings;
fn safe(v:vec3f)->vec3f{
 if length(v)<0.000001{return vec3f(0,0,1);}
 return normalize(v);
}
@compute @workgroup_size(8,8)
fn main(@builtin(global_invocation_id) id:vec3u){
 if any(id.xy>=u.size){return;}
 let i=id.y*u.size.x+id.x;
 let pixel=unpack4x8unorm(colors[i]);
 let n=safe(surface[i].xyz);
 let ray=u.light.xyz-vec3f((vec2f(id.xy)+0.5)/vec2f(u.size),surface[i].w);
 let l=safe(ray);
 let h=safe(l+vec3f(0,0,1));
 let a=pow(clamp(u.roughness,0.08,1.),2.);
 let k=(a+1.)*(a+1.)/8.;
 let nl=max(0.,dot(n,l));let nv=max(0.,n.z);let nh=max(0.,dot(n,h));
 let d=a*a/(3.14159265*pow(nh*nh*(a*a-1.)+1.,2.));
 let f=0.04+0.96*pow(1.-max(0.,h.z),5.);
 let g=nl/(nl*(1.-k)+k)*nv/(nv*(1.-k)+k);
 let spec=d*f*g/max(0.00001,4.*nl*nv);
 let energy=nl*u.light.w/(0.3+dot(ray,ray));
 let base=pow(pixel.rgb,vec3f(2.2));
 let lit=base*0.32+energy*(base*(1.-f)/3.14159265+spec);
 result[i]=pack4x8unorm(vec4f(pow(lit,vec3f(1./2.2)),pixel.a));
}
