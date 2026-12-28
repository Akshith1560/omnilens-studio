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

#[no_mangle]
unsafe extern "system" fn Java_studio_omnilens_engine_Develop_render(
    env: *mut JNIEnv,
    _: jclass,
    input: jobject,
    out: jobject,
    params: jobject,
    w: i32,
    h: i32,
) -> i32 {
    std::panic::catch_unwind(|| {
        if !(1..=8192).contains(&w) || !(1..=8192).contains(&h) || w * h > 8388608 {
            return -1;
        }
        let api = &**env;
        let ptr = |obj: jobject, size: i32| {
            if obj.is_null() || api.GetDirectBufferCapacity.unwrap()(env, obj) != i64::from(size) {
                return std::ptr::null_mut();
            }
            api.GetDirectBufferAddress.unwrap()(env, obj).cast::<u8>()
        };
        let a = ptr(input, w * h * 16);
        let b = ptr(out, w * h * 4);
        let c = ptr(params, 1101 * 4);
        if a.is_null()
            || b.is_null()
            || c.is_null()
            || !a.cast::<f32>().is_aligned()
            || !c.cast::<f32>().is_aligned()
        {
            return -2;
        }
        let p = std::slice::from_raw_parts(c.cast::<f32>(), 1101);
        let Ok(profile) = Profile::unpack(&p[13..]) else {
            return -3;
        };
        let e = Edits {
            mix: p[0],
            tone: p[1..5].try_into().unwrap(),
            optics: p[5..9].try_into().unwrap(),
            film: p[9..13].try_into().unwrap(),
            profile: Some(profile),
        };
        let frame = Frame {
            width: w as usize,
            height: h as usize,
            pixels: std::slice::from_raw_parts(a.cast::<[f32; 4]>(), (w * h) as usize).to_vec(),
        };
        let Ok(engine) = ENGINE.get_or_init(Engine::new) else {
            return -4;
        };
        let Ok(job) = engine.prepare(
            &frame,
            &Cube::parse(include_str!("cross.cube")).unwrap(),
            e,
            [0, 0, w as usize, h as usize],
        ) else {
            return -5;
        };
        job.run();
        std::ptr::copy_nonoverlapping(job.read().as_ptr(), b, (w * h * 4) as usize);
        0
    })
    .unwrap_or(-6)
}
