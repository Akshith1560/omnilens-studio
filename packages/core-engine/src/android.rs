use crate::{gpu::*, *};
use jni_sys::{jclass, jobject, JNIEnv};
use std::sync::OnceLock;

static ENGINE: OnceLock<Result<Engine, String>> = OnceLock::new();
#[no_mangle]
unsafe extern "system" fn Java_studio_omnilens_engine_Lab_process(
    env: *mut JNIEnv,
    _: jclass,
    buffer: jobject,
    w: i32,
    h: i32,
    ev: f32,
    sat: f32,
    grade: f32,
    detail: f32,
) -> f64 {
    std::panic::catch_unwind(|| {
        let Ok(engine) = ENGINE.get_or_init(Engine::new) else {
            return -1.;
        };
        if buffer.is_null() {
            return measure(engine).map(|v| v[3]).unwrap_or(-2.);
        }
        let (w, h) = (w as usize, h as usize);
        if w == 0 || h == 0 || w > 2048 || h > 2048 {
            return -3.;
        }
        let api = &**env;
        let ptr = api.GetDirectBufferAddress.unwrap()(env, buffer);
        if ptr.is_null() || api.GetDirectBufferCapacity.unwrap()(env, buffer) != (w * h * 4) as i64
        {
            return -4.;
        }
        let bytes = std::slice::from_raw_parts_mut(ptr.cast::<u8>(), w * h * 4);
        let table: [f32; 256] = std::array::from_fn(|i| {
            let x = i as f32 / 255.;
            if x <= 0.04045 {
                x / 12.92
            } else {
                ((x + 0.055) / 1.055).powf(2.4)
            }
        });
        let pixels = bytes
            .as_chunks::<4>()
            .0
            .iter()
            .map(|p| {
                let [r, g, b, _] = p.map(|x| table[x as usize]);
                [
                    0.6131 * r + 0.3395 * g + 0.0474 * b,
                    0.0702 * r + 0.9164 * g + 0.0134 * b,
                    0.0206 * r + 0.1096 * g + 0.8698 * b,
                    1.,
                ]
            })
            .collect();
        let frame = Frame {
            width: w,
            height: h,
            pixels,
        };
        let edits = Edits {
            mix: grade,
            tone: [ev, 1., 1., sat],
            optics: [detail, 0., 0., 0.],
            ..Default::default()
        };
        let cube = Cube::parse(include_str!("cross.cube")).unwrap();
        let Ok(job) = engine.prepare(&frame, &cube, edits, [0, 0, w, h]) else {
            return -5.;
        };
        job.run();
        bytes.copy_from_slice(&job.read());
        0.
    })
    .unwrap_or(-6.)
}
