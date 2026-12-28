pub enum MaskOp {
    Add,
    Subtract,
    Intersect,
    Invert,
}
pub fn combine(a: f32, b: f32, op: MaskOp) -> f32 {
    let (a, b) = (a.clamp(0., 1.), b.clamp(0., 1.));
    match op {
        MaskOp::Add => a + b - a * b,
        MaskOp::Subtract => a * (1. - b),
        MaskOp::Intersect => a * b,
        MaskOp::Invert => 1. - a,
    }
}
/// Separate low frequency tone and high frequency detail with a separable Gaussian.
pub fn retouch(
    src: &[f32],
    width: usize,
    mask: &[f32],
    tone: f32,
    texture: f32,
) -> Result<Vec<f32>, String> {
    if width == 0 || src.is_empty() || !src.len().is_multiple_of(width) || src.len() != mask.len() {
        return Err("invalid portrait plane".into());
    }
    let h = src.len() / width;
    let blur = |pixels: &[f32], horizontal: bool| {
        (0..pixels.len())
            .map(|i| {
                let x = i % width;
                let y = i / width;
                [1., 4., 6., 4., 1.]
                    .iter()
                    .enumerate()
                    .map(|(j, k)| {
                        let index = if horizontal {
                            y * width + (x + j).saturating_sub(2).min(width - 1)
                        } else {
                            x + width * (y + j).saturating_sub(2).min(h - 1)
                        };
                        pixels[index] * k / 16.
                    })
                    .sum::<f32>()
            })
            .collect::<Vec<_>>()
    };
    let low = blur(&blur(src, true), false);
    Ok(src
        .iter()
        .enumerate()
        .map(|(i, x)| {
            let high = x - low[i];
            x + mask[i].clamp(0., 1.) * (tone * low[i] + (texture - 1.) * high)
        })
        .collect())
}
