mod profile;
pub use profile::*;
mod cube;
pub use cube::Cube;
#[cfg(not(target_arch = "wasm32"))]
pub mod gpu;
pub const SHADER: &str = include_str!("develop.wgsl");

#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn shader() -> String {
    SHADER.into()
}

#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn apply_cube(text: &str, pixels: &mut [f32]) -> Result<(), String> {
    let lut = Cube::parse(text)?;
    if !pixels.len().is_multiple_of(4) || !pixels.iter().all(|x| x.is_finite()) {
        return Err("expected finite RGBA".into());
    }
    for p in pixels.as_chunks_mut::<4>().0 {
        let out = lut.sample([p[0], p[1], p[2]]);
        p[..3].copy_from_slice(&out)
    }
    Ok(())
}

/// # Safety
/// Provide disjoint readable UTF-8 bytes and uniquely writable RGBA floats
/// for the declared lengths. Neither buffer may be released during this call.
#[no_mangle]
pub unsafe extern "C" fn omni_cube(
    text: *const u8,
    len: usize,
    rgba: *mut f32,
    count: usize,
) -> bool {
    if text.is_null() || rgba.is_null() {
        return false;
    }
    let Ok(s) = std::str::from_utf8(std::slice::from_raw_parts(text, len)) else {
        return false;
    };
    apply_cube(s, std::slice::from_raw_parts_mut(rgba, count)).is_ok()
}

pub struct Frame {
    pub width: usize,
    pub height: usize,
    pub pixels: Vec<[f32; 4]>,
}
/// Bilinear reconstruction of three-colour Bayer mosaics using camera metadata.
pub fn decode(bytes: &[u8]) -> Result<Frame, String> {
    let raw = rawloader::decode(&mut std::io::Cursor::new(bytes)).map_err(|e| e.to_string())?;
    let (w, h) = (raw.width, raw.height);
    if raw.cpp != 1 || raw.cfa.width != 2 || raw.cfa.height != 2 || w < 2 || h < 2 {
        return Err("requires RGB Bayer RAW".into());
    }
    let matrix = raw.cam_to_xyz();
    let rawloader::RawImageData::Integer(ref samples) = raw.data else {
        return Err("requires integer Bayer samples".into());
    };
    let mut pixels = Vec::with_capacity(w * h);
    for y in 0..h {
        for x in 0..w {
            let mut rgb = [0.; 3];
            let mut weight = [0.; 3];
            for j in y.saturating_sub(1)..=(y + 1).min(h - 1) {
                for i in x.saturating_sub(1)..=(x + 1).min(w - 1) {
                    let c = raw.cfa.color_at(j, i);
                    if c >= 3 {
                        return Err("unsupported CFA".into());
                    }
                    let k = if i == x && j == y {
                        4.
                    } else if i == x || j == y {
                        2.
                    } else {
                        1.
                    };
                    if raw.cfa.color_at(y, x) == c && k < 4. {
                        continue;
                    }
                    let black = raw.blacklevels[c] as f32;
                    let range = raw.whitelevels[c] as f32 - black;
                    if range <= 0. {
                        return Err("invalid sensor range".into());
                    }
                    rgb[c] += k * (samples[j * w + i] as f32 - black).max(0.) / range;
                    weight[c] += k;
                }
            }
            for i in 0..3 {
                let gain = raw.wb_coeffs[i] / raw.wb_coeffs[1];
                rgb[i] = rgb[i] / weight[i]
                    * if gain.is_finite() && gain > 0. {
                        gain
                    } else {
                        1.
                    };
            }
            let [a, b, c] = matrix.map(|r| r[0] * rgb[0] + r[1] * rgb[1] + r[2] * rgb[2]);
            let p = [
                1.641023 * a - 0.324803 * b - 0.236425 * c,
                -0.663663 * a + 1.615332 * b + 0.016756 * c,
                0.011722 * a - 0.008284 * b + 0.988395 * c,
                1.,
            ];
            if !p.iter().all(|v| v.is_finite()) {
                return Err("invalid camera matrix".into());
            }
            pixels.push(p)
        }
    }
    Ok(Frame {
        width: w,
        height: h,
        pixels,
    })
}
#[cfg(target_os = "android")]
mod android;

#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn raw_frame(bytes: &[u8]) -> Result<Vec<f32>, String> {
    let image = decode(bytes)?;
    let mut output = Vec::with_capacity(2 + image.pixels.len() * 4);
    output.extend([image.width as f32, image.height as f32]);
    output.extend(image.pixels.into_iter().flatten());
    Ok(output)
}

#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn gpu_cube(text: &str) -> Result<Vec<f32>, String> {
    let cube = Cube::parse(text)?;
    let mut out = vec![cube.side as f32];
    out.extend(cube.low);
    out.extend(cube.high);
    out.extend(cube.data.into_iter().flatten());
    Ok(out)
}
#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn default_profile() -> Vec<f32> {
    Profile::default().pack().into_iter().flatten().collect()
}
pub mod portrait;

#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn layer_shader() -> String {
    include_str!("layers.wgsl").into()
}
#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn frequency_plane(
    src: &[f32],
    width: usize,
    mask: &[f32],
    tone: f32,
    texture: f32,
) -> Result<Vec<f32>, String> {
    portrait::retouch(src, width, mask, tone, texture)
}
