// Pass initialized wasm-bindgen exports, a GPUDevice and a linear ACEScg frame.
export async function render(core,device,{width,height,pixels,cube,mix=1,tone=[0,1,1,1],optics=[0,0,0,0],film=[0,1,0,0],profile}){
 if(!(pixels instanceof Float32Array)||![width,height].every(v=>Number.isSafeInteger(v)&&v>0)||pixels.length!==width*height*4||pixels.byteLength>device.limits.maxStorageBufferBindingSize) throw RangeError('Invalid frame or tile required')
 const lut=core.gpu_cube(cube)
 const data=new Float32Array([width,height,lut[0],mix,...lut.slice(1,4),0,...lut.slice(4,7),0,...tone,...optics,...film,0,0,width,height,profile?1:0,0,0,0,...(profile??core.default_profile())])
 if(data.length!==1120||!data.every(Number.isFinite)||mix<0||mix>1||tone[2]<=0)throw RangeError('Invalid controls')
 const pipeline=await device.createComputePipelineAsync({layout:'auto',compute:{module:device.createShaderModule({code:core.shader()}),entryPoint:'main'}})
 const buffers=[]
 const alloc=(size,usage,values)=>{
   const b=device.createBuffer({size,usage});buffers.push(b)
   if(values)device.queue.writeBuffer(b,0,values)
   return b
 }
 const n=width*height*4,U=GPUBufferUsage
 try{
   const input=alloc(pixels.byteLength,U.STORAGE|U.COPY_DST,pixels)
   const output=alloc(n,U.STORAGE|U.COPY_SRC)
   const table=alloc(lut.byteLength-28,U.STORAGE|U.COPY_DST,lut.subarray(7))
   const uniform=alloc(data.byteLength,U.UNIFORM|U.COPY_DST,data)
   const read=alloc(n,U.MAP_READ|U.COPY_DST)
   const entries=[input,output,table,uniform].map((buffer,binding)=>({binding,resource:{buffer}}))
   const encoder=device.createCommandEncoder(),pass=encoder.beginComputePass()
   pass.setPipeline(pipeline)
   pass.setBindGroup(0,device.createBindGroup({layout:pipeline.getBindGroupLayout(0),entries}))
   pass.dispatchWorkgroups(Math.ceil(width/8),Math.ceil(height/8))
   pass.end()
   encoder.copyBufferToBuffer(output,0,read,0,n)
   device.queue.submit([encoder.finish()])
   await read.mapAsync(GPUMapMode.READ)
   return new Uint8ClampedArray(read.getMappedRange().slice(0))
 }finally{for(const buffer of buffers)buffer.destroy()}
}
