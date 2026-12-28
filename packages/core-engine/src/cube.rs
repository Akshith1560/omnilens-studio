pub struct Cube {
    pub(crate) side: usize,
    pub(crate) data: Vec<[f32; 4]>,
    pub(crate) low: [f32; 3],
    pub(crate) high: [f32; 3],
}
impl Cube {
    pub fn parse(text: &str) -> Result<Self, &'static str> {
        let mut side = 0;
        let mut data = vec![];
        let mut low = [0.; 3];
        let mut high = [1.; 3];
        for line in text.lines() {
            let row = line.split('#').next().unwrap().trim();
            if row.is_empty() {
                continue;
            }
            let mut fields = row.split_whitespace();
            let first = fields.next().unwrap();
            let triple = |v: &str| -> Result<[f32; 3], &'static str> {
                let values: Vec<f32> = v
                    .split_whitespace()
                    .take(4)
                    .map(str::parse)
                    .collect::<Result<_, _>>()
                    .map_err(|_| "invalid channel")?;
                if !values.iter().all(|x| x.is_finite()) {
                    return Err("nonfinite channel");
                }
                values.try_into().map_err(|_| "expected RGB triple")
            };
            match first {
                "TITLE" if data.is_empty() => continue,
                "DOMAIN_MIN" if data.is_empty() => low = triple(&row[10..])?,
                "DOMAIN_MAX" if data.is_empty() => high = triple(&row[10..])?,
                "LUT_3D_SIZE" if side == 0 => {
                    side = row[11..]
                        .trim()
                        .parse::<usize>()
                        .map_err(|_| "invalid grid")?;
                    if !(2..=256).contains(&side) {
                        return Err("unsupported size");
                    }
                }
                _ => {
                    if data.len() >= side.pow(3) {
                        return Err("unexpected row");
                    }
                    let [r, g, b] = triple(row)?;
                    data.push([r, g, b, 1.]);
                }
            }
        }
        if side == 0 || data.len() != side.pow(3) || (0..3).any(|i| high[i] <= low[i]) {
            return Err("invalid grid or domain");
        }
        Ok(Self {
            side,
            data,
            low,
            high,
        })
    }
    pub fn sample(&self, rgb: [f32; 3]) -> [f32; 3] {
        let n = self.side;
        let mut base = 0;
        let mut f = [0.; 3];
        let stride = [1, n, n * n];
        for i in 0..3 {
            let p = ((rgb[i] - self.low[i]) / (self.high[i] - self.low[i])).clamp(0., 1.)
                * (n - 1) as f32;
            let k = (p as usize).min(n - 2);
            base += k * stride[i];
            f[i] = p - k as f32;
        }
        let mut order = [0, 1, 2];
        order.sort_by(|a, b| f[*b].total_cmp(&f[*a]));
        let mut c = self.data[base];
        for i in order {
            for (component, v) in c.iter_mut().enumerate() {
                *v += f[i] * (self.data[base + stride[i]][component] - self.data[base][component]);
            }
            base += stride[i];
        }
        [c[0], c[1], c[2]]
    }
}
