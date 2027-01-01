interface Core {
  gpu_cube(cube: string): Float32Array<ArrayBuffer>;
  shader(): string;
  layer_shader(): string;
  default_profile(): Float32Array;
}
interface Frame {
  width: number;
  height: number;
  pixels: Float32Array<ArrayBuffer>;
  cube: string;
  mix?: number;
  tone?: number[];
  optics?: number[];
  film?: number[];
  profile?: Float32Array | number[];
}
interface Layer {
  rgba: Uint8ClampedArray<ArrayBuffer>;
  coverage: Float32Array<ArrayBuffer>;
  opacity?: number;
  mode?: number;
  inverse?: number[];
}
// Generated from gpu/render.mts. Run npm run build in gpu to refresh.
// Pass initialized wasm-bindgen exports, a GPUDevice and a linear ACEScg frame.
export async function render(
  core: Core,
  device: GPUDevice,
  {
    width,
    height,
    pixels,
    cube,
    mix = 1,
    tone = [0, 1, 1, 1],
    optics = [0, 0, 0, 0],
    film = [0, 1, 0, 0],
    profile,
  }: Frame,
) {
  if (
    !(pixels instanceof Float32Array) ||
    ![width, height].every((v) => Number.isSafeInteger(v) && v > 0) ||
    pixels.length !== width * height * 4 ||
    pixels.byteLength > device.limits.maxStorageBufferBindingSize
  )
    throw RangeError("Invalid frame or tile required");
  const lut = core.gpu_cube(cube);
  const data = new Float32Array([
    width,
    height,
    lut[0],
    mix,
    ...lut.slice(1, 4),
    0,
    ...lut.slice(4, 7),
    0,
    ...tone,
    ...optics,
    ...film,
    0,
    0,
    width,
    height,
    profile ? 1 : 0,
    0,
    0,
    0,
    ...(profile ?? core.default_profile()),
  ]);
  if (
    data.length !== 1120 ||
    !data.every(Number.isFinite) ||
    mix < 0 ||
    mix > 1 ||
    tone[2] <= 0
  )
    throw RangeError("Invalid controls");
  const pipeline = await device.createComputePipelineAsync({
    layout: "auto",
    compute: {
      module: device.createShaderModule({ code: core.shader() }),
      entryPoint: "main",
    },
  });
  const buffers: GPUBuffer[] = [];
  const alloc = (
    size: number,
    usage: number,
    values?: Float32Array<ArrayBuffer>,
  ) => {
    const b = device.createBuffer({ size, usage });
    buffers.push(b);
    if (values) device.queue.writeBuffer(b, 0, values);
    return b;
  };
  const n = width * height * 4,
    U = GPUBufferUsage;
  try {
    const input = alloc(pixels.byteLength, U.STORAGE | U.COPY_DST, pixels);
    const output = alloc(n, U.STORAGE | U.COPY_SRC);
    const table = alloc(
      lut.byteLength - 28,
      U.STORAGE | U.COPY_DST,
      lut.subarray(7),
    );
    const uniform = alloc(data.byteLength, U.UNIFORM | U.COPY_DST, data);
    const read = alloc(n, U.MAP_READ | U.COPY_DST);
    const entries = [input, output, table, uniform].map((buffer, binding) => ({
      binding,
      resource: { buffer },
    }));
    const encoder = device.createCommandEncoder(),
      pass = encoder.beginComputePass();
    pass.setPipeline(pipeline);
    pass.setBindGroup(
      0,
      device.createBindGroup({
        layout: pipeline.getBindGroupLayout(0),
        entries,
      }),
    );
    pass.dispatchWorkgroups(Math.ceil(width / 8), Math.ceil(height / 8));
    pass.end();
    encoder.copyBufferToBuffer(output, 0, read, 0, n);
    device.queue.submit([encoder.finish()]);
    await read.mapAsync(GPUMapMode.READ);
    return new Uint8ClampedArray(read.getMappedRange().slice(0));
  } finally {
    for (const buffer of buffers) buffer.destroy();
  }
}

export const modes = [
  "Normal",
  "Multiply",
  "Screen",
  "Overlay",
  "Darken",
  "Lighten",
  "Difference",
  "Exclusion",
  "Hard light",
  "Soft light",
  "Add",
  "Linear burn",
  "Subtract",
  "Divide",
  "Color dodge",
  "Color burn",
];
export async function composite(
  core: Core,
  device: GPUDevice,
  width: number,
  height: number,
  base: Uint8ClampedArray<ArrayBuffer>,
  layers: Layer[],
) {
  const size = width * height * 4,
    U = GPUBufferUsage;
  if (
    !size ||
    size !== base.byteLength ||
    size > device.limits.maxStorageBufferBindingSize
  )
    throw RangeError("Invalid canvas");
  const pipeline = await device.createComputePipelineAsync({
    layout: "auto",
    compute: {
      module: device.createShaderModule({ code: core.layer_shader() }),
      entryPoint: "main",
    },
  });
  const buffers: GPUBuffer[] = [];
  const create = (usage: number, bytes = size) => {
    const b = device.createBuffer({ size: bytes, usage });
    buffers.push(b);
    return b;
  };
  try {
    let src = create(U.STORAGE | U.COPY_DST | U.COPY_SRC),
      dst = create(U.STORAGE | U.COPY_SRC);
    const top = create(U.STORAGE | U.COPY_DST),
      mask = create(U.STORAGE | U.COPY_DST),
      settings = create(U.UNIFORM | U.COPY_DST, 48);
    const read = create(U.COPY_DST | U.MAP_READ);
    const queue = device.queue;
    queue.writeBuffer(src, 0, base);
    for (const layer of layers) {
      const {
        rgba,
        coverage,
        opacity = 1,
        mode = 0,
        inverse = [1, 0, 0, 0, 0, 1, 0, 0],
      } = layer;
      if (
        rgba.byteLength !== size ||
        !(coverage instanceof Float32Array) ||
        coverage.byteLength !== size ||
        inverse.length !== 8 ||
        !modes[mode] ||
        !(opacity >= 0 && opacity <= 1)
      )
        throw RangeError("Invalid layer");
      const bytes = new ArrayBuffer(48);
      new Uint32Array(bytes).set([width, height, mode]);
      new Float32Array(bytes).set([opacity, ...inverse], 3);
      queue.writeBuffer(settings, 0, bytes);
      queue.writeBuffer(top, 0, rgba);
      queue.writeBuffer(mask, 0, coverage);
      const entries = [src, top, mask, dst, settings].map(
        (buffer, binding) => ({ binding, resource: { buffer } }),
      );
      const encoder = device.createCommandEncoder(),
        pass = encoder.beginComputePass();
      pass.setPipeline(pipeline);
      pass.setBindGroup(
        0,
        device.createBindGroup({
          layout: pipeline.getBindGroupLayout(0),
          entries,
        }),
      );
      pass.dispatchWorkgroups(Math.ceil(width / 8), Math.ceil(height / 8));
      pass.end();
      queue.submit([encoder.finish()]);
      [src, dst] = [dst, src];
    }
    const encoder = device.createCommandEncoder();
    encoder.copyBufferToBuffer(src, 0, read, 0, size);
    queue.submit([encoder.finish()]);
    await read.mapAsync(GPUMapMode.READ);
    return new Uint8ClampedArray(read.getMappedRange().slice(0));
  } finally {
    buffers.forEach((b) => b.destroy());
  }
}
