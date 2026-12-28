// Spline tables are computed once per edit, never per pixel.
#[derive(Clone, Copy)]
pub struct Profile {
    pub curves: [[f32; 4]; 257],
    pub hsl: [[f32; 4]; 8],
    pub ranges: [f32; 4],
    pub balance: [f32; 4],
    pub glass: [f32; 4],
    pub grade: [[f32; 4]; 3],
    pub presence: [f32; 4],
}
impl Default for Profile {
    fn default() -> Self {
        Self {
            curves: std::array::from_fn(|i| [i as f32 / 256.; 4]),
            hsl: [[0.; 4]; 8],
            ranges: [0.; 4],
            balance: [0.; 4],
            glass: [0.; 4],
            grade: [[0.; 4]; 3],
            presence: [0.; 4],
        }
    }
}
impl Profile {
    /// Natural cubic spline. Channels 0..2 are RGB, 3 is master luma.
    pub fn curve(&mut self, channel: usize, points: &[[f32; 2]]) -> Result<(), String> {
        if channel > 3
            || points.len() < 2
            || points.len() > 257
            || points.first().unwrap()[0] != 0.
            || points.last().unwrap()[0] != 1.
            || points.windows(2).any(|w| w[1][0] - w[0][0] < 0.00001)
            || points.iter().flatten().any(|v| !(0.0..=1.).contains(v))
        {
            return Err("invalid spline".into());
        }
        let n = points.len();
        let mut m = vec![0.; n];
        let mut q = vec![0.; n];
        for i in 1..n - 1 {
            let [[a, b], [x, y], [c, d]] = [points[i - 1], points[i], points[i + 1]];
            let l = x - a;
            let r = c - x;
            let den = 2. * (l + r) - l * q[i - 1];
            q[i] = r / den;
            m[i] = (6. * ((d - y) / r - (y - b) / l) - l * m[i - 1]) / den;
        }
        for i in (1..n - 1).rev() {
            m[i] -= q[i] * m[i + 1]
        }
        let mut i = 0;
        for (j, row) in self.curves.iter_mut().enumerate() {
            let x = j as f32 / 256.;
            while points[i + 1][0] < x {
                i += 1
            }
            let [a, b] = points[i];
            let [c, d] = points[i + 1];
            let h = c - a;
            let t = (x - a) / h;
            let u = 1. - t;
            row[channel] = (u * b
                + t * d
                + ((u * u * u - u) * m[i] + (t * t * t - t) * m[i + 1]) * h * h / 6.)
                .clamp(0., 1.);
        }
        Ok(())
    }
    pub fn pack(&self) -> Vec<[f32; 4]> {
        let mut v = Vec::from(self.curves);
        v.extend(self.hsl);
        v.extend([self.ranges, self.balance, self.glass]);
        v.extend(self.grade);
        v.push(self.presence);
        v
    }
    pub fn unpack(data: &[f32]) -> Result<Self, String> {
        if data.len() != 272 * 4 || data.iter().any(|x| !x.is_finite() || x.abs() > 4.) {
            return Err("invalid profile".into());
        }
        let a = data.as_chunks::<4>().0;
        Ok(Self {
            curves: a[..257].try_into().unwrap(),
            hsl: a[257..265].try_into().unwrap(),
            ranges: a[265],
            balance: a[266],
            glass: a[267],
            grade: a[268..271].try_into().unwrap(),
            presence: a[271],
        })
    }
}
#[cfg_attr(target_arch = "wasm32", wasm_bindgen::prelude::wasm_bindgen)]
pub fn spline(points: &[f32]) -> Result<Vec<f32>, String> {
    if !points.len().is_multiple_of(2) {
        return Err("incomplete pair".into());
    }
    let mut p = Profile::default();
    p.curve(0, points.as_chunks::<2>().0)?;
    Ok(p.curves.iter().map(|c| c[0]).collect())
}
