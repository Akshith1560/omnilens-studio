use super::*;
use wgpu::{util::DeviceExt, *};
pub struct Engine {
    device: Device,
    queue: Queue,
    pipeline: ComputePipeline,
    pub adapter: AdapterInfo,
}
#[derive(Clone, Copy)]
pub struct Edits {
    pub profile: Option<Profile>,
    pub mix: f32,
    pub tone: [f32; 4],
    pub optics: [f32; 4],
    pub film: [f32; 4],
}
impl Default for Edits {
    fn default() -> Self {
        Self {
            profile: None,
            mix: 1.,
            tone: [0., 1., 1., 1.],
            optics: [0.; 4],
            film: [0., 1., 0., 0.],
        }
    }
}
pub struct Job<'a> {
    engine: &'a Engine,
    group: BindGroup,
    out: Buffer,
    w: u32,
    h: u32,
}
impl Engine {
    pub fn new() -> Result<Self, String> {
        let instance = Instance::default();
        let a = pollster::block_on(instance.request_adapter(&RequestAdapterOptions {
            power_preference: PowerPreference::HighPerformance,
            ..Default::default()
        }))
        .ok_or("no GPU adapter")?;
        let (device, queue) =
            pollster::block_on(a.request_device(&DeviceDescriptor::default(), None))
                .map_err(|e| e.to_string())?;
        let module = device.create_shader_module(ShaderModuleDescriptor {
            label: None,
            source: ShaderSource::Wgsl(SHADER.into()),
        });
        let pipeline = device.create_compute_pipeline(&ComputePipelineDescriptor {
            module: &module,
            label: None,
            layout: None,
            entry_point: Some("main"),
            cache: None,
            compilation_options: Default::default(),
        });
        Ok(Self {
            device,
            queue,
            pipeline,
            adapter: a.get_info(),
        })
    }
    pub fn prepare(
        &self,
        frame: &Frame,
        cube: &Cube,
        e: Edits,
        region: [usize; 4],
    ) -> Result<Job<'_>, String> {
        let (w, h) = (frame.width, frame.height);
        if w == 0
            || h == 0
            || w.checked_mul(h) != Some(frame.pixels.len())
            || frame.pixels.len() > 8388608
            || cube.data.len() > 8388608
        {
            return Err("use smaller tiles or grid".into());
        }
        let mut params = vec![
            [w as f32, h as f32, cube.side as f32, e.mix],
            [cube.low[0], cube.low[1], cube.low[2], 0.],
            [cube.high[0], cube.high[1], cube.high[2], 0.],
            e.tone,
            e.optics,
            e.film,
            region.map(|v| v as f32),
        ];
        params.push([if e.profile.is_some() { 1. } else { 0. }, 0., 0., 0.]);
        params.extend(e.profile.unwrap_or_default().pack());
        if !params.iter().flatten().all(|x| x.is_finite())
            || !(0.0..=1.0).contains(&e.mix)
            || e.tone[2] <= 0.
            || e.film[2] < 0.
            || e.optics[2..].iter().any(|x| !(0.0..=32.).contains(x))
        {
            return Err("invalid settings".into());
        }
        let upload = |contents: &[u8], usage| {
            self.device.create_buffer_init(&util::BufferInitDescriptor {
                label: None,
                contents,
                usage,
            })
        };
        let src = upload(bytemuck::cast_slice(&frame.pixels), BufferUsages::STORAGE);
        let lut = upload(bytemuck::cast_slice(&cube.data), BufferUsages::STORAGE);
        let settings = upload(bytemuck::cast_slice(&params), BufferUsages::UNIFORM);
        let out = self.device.create_buffer(&BufferDescriptor {
            label: None,
            size: (w * h * 4) as u64,
            usage: BufferUsages::STORAGE | BufferUsages::COPY_SRC,
            mapped_at_creation: false,
        });
        let entries = [&src, &out, &lut, &settings]
            .into_iter()
            .enumerate()
            .map(|(i, b)| BindGroupEntry {
                binding: i as u32,
                resource: b.as_entire_binding(),
            })
            .collect::<Vec<_>>();
        let group = self.device.create_bind_group(&BindGroupDescriptor {
            label: None,
            layout: &self.pipeline.get_bind_group_layout(0),
            entries: &entries,
        });
        Ok(Job {
            engine: self,
            group,
            out,
            w: w as u32,
            h: h as u32,
        })
    }
    /// Emit packed RGBA rows with overlapping source margins for optical kernels.
    pub fn export(
        &self,
        f: &Frame,
        c: &Cube,
        e: Edits,
        tile: usize,
        mut emit: impl FnMut(usize, usize, &[u8]),
    ) -> Result<(), String> {
        let (w, h) = (f.width, f.height);
        if !(1..=2048).contains(&tile)
            || w == 0
            || h == 0
            || w.checked_mul(h) != Some(f.pixels.len())
        {
            return Err("invalid frame or tile".into());
        }
        let pad = if e.profile.is_some() { 42 } else { 1 }
            + (e.optics[2] + e.optics[3]).clamp(0., 64.).ceil() as usize;
        for y in (0..h).step_by(tile) {
            for x in (0..w).step_by(tile) {
                let (left, top) = (x.saturating_sub(pad), y.saturating_sub(pad));
                let (right, bottom) = ((x + tile + pad).min(w), (y + tile + pad).min(h));
                let part = Frame {
                    width: right - left,
                    height: bottom - top,
                    pixels: (top..bottom)
                        .flat_map(|j| f.pixels[j * w + left..j * w + right].iter().copied())
                        .collect(),
                };
                let job = self.prepare(&part, c, e, [left, top, w, h])?;
                job.run();
                let bytes = job.read();
                for j in y..(y + tile).min(h) {
                    let k = ((j - top) * part.width + x - left) * 4;
                    emit(x, j, &bytes[k..k + tile.min(w - x) * 4])
                }
            }
        }
        Ok(())
    }
}
impl Job<'_> {
    pub fn run(&self) {
        let e = self.engine;
        let mut encoder = e.device.create_command_encoder(&Default::default());
        {
            let mut p = encoder.begin_compute_pass(&Default::default());
            p.set_pipeline(&e.pipeline);
            p.set_bind_group(0, &self.group, &[]);
            p.dispatch_workgroups(self.w.div_ceil(8), self.h.div_ceil(8), 1);
        }
        e.queue.submit([encoder.finish()]);
        e.device.poll(Maintain::Wait);
    }
    pub fn read(&self) -> Vec<u8> {
        let d = &self.engine.device;
        let size = self.out.size();
        let buf = d.create_buffer(&BufferDescriptor {
            label: None,
            size,
            usage: BufferUsages::MAP_READ | BufferUsages::COPY_DST,
            mapped_at_creation: false,
        });
        let mut encoder = d.create_command_encoder(&Default::default());
        encoder.copy_buffer_to_buffer(&self.out, 0, &buf, 0, size);
        self.engine.queue.submit([encoder.finish()]);
        let slice = buf.slice(..);
        slice.map_async(MapMode::Read, |result| result.expect("GPU readback"));
        d.poll(Maintain::Wait);
        let bytes = slice.get_mapped_range().to_vec();
        bytes
    }
}

pub fn measure(engine: &Engine) -> Result<[f64; 7], String> {
    let f = Frame {
        width: 3840,
        height: 2160,
        pixels: (0..3840 * 2160)
            .map(|i| {
                [
                    (i % 3840) as f32 / 3840.,
                    (i / 3840) as f32 / 2160.,
                    ((i * 73) % 251) as f32 / 250.,
                    1.,
                ]
            })
            .collect(),
    };
    let job = engine.prepare(
        &f,
        &Cube::parse(include_str!("cross.cube")).unwrap(),
        Edits {
            tone: [0.25, 1.1, 0.95, 1.2],
            optics: [0.1, 0.1, 2., 1.],
            ..Default::default()
        },
        [0, 0, 3840, 2160],
    )?;
    drop(f);
    job.run();
    let mut ms = [0.; 7];
    for v in &mut ms {
        let start = std::time::Instant::now();
        job.run();
        *v = start.elapsed().as_secs_f64() * 1000.;
    }
    ms.sort_by(f64::total_cmp);
    Ok(ms)
}
