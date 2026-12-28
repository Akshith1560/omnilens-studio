use core_engine::{gpu::*, *};
const LUT: &str = "TITLE \"Cross\"
LUT_3D_SIZE 2
0 0 0
1 0 0
0 1 0
1 0.8 0
0 0 1
0.6 0 1
0 1 1
1 1 1";
fn fixture(w: usize, h: usize) -> Frame {
    Frame {
        width: w,
        height: h,
        pixels: (0..w * h)
            .map(|i| {
                [
                    (i % w) as f32 / w as f32,
                    (i / w) as f32 / h as f32,
                    ((i * 73) % 251) as f32 / 250.,
                    1.,
                ]
            })
            .collect(),
    }
}
#[test]
fn grids() {
    let c = Cube::parse(LUT).unwrap();
    assert_eq!(c.sample([1., 0., 1.]), [0.6, 0., 1.]);
    assert_eq!(c.sample([-1., 2., 0.]), [0., 1., 0.]);
    for bad in [
        "",
        "LUT_3D_SIZE 3",
        &LUT.replace("0.8", "NaN"),
        &format!("{LUT}\n1 2 3"),
        &format!("DOMAIN_MIN 1 1 1\n{LUT}"),
    ] {
        assert!(Cube::parse(bad).is_err())
    }
    for n in [17, 33, 65] {
        let t = format!("LUT_3D_SIZE {n}\n{}", "1 0 0\n".repeat(n * n * n));
        assert_eq!(
            Cube::parse(&t).unwrap().sample([0.1, 0.9, 0.5]),
            [1., 0., 0.]
        );
    }
}
#[test]
fn golden() {
    let engine = Engine::new().unwrap();
    let c = Cube::parse(LUT).unwrap();
    let f = fixture(67, 41);
    let e = Edits::default();
    let job = engine.prepare(&f, &c, e, [0, 0, 67, 41]).unwrap();
    job.run();
    let got = job.read();
    let mut error = 0.;
    for (p, out) in f.pixels.iter().zip(got.as_chunks::<4>().0.iter()) {
        let [r, g, b, _] = *p;
        let rgb = [
            1.70505 * r - 0.62179 * g - 0.08326 * b,
            -0.13026 * r + 1.1408 * g - 0.01054 * b,
            -0.024 * r - 0.12897 * g + 1.15297 * b,
        ]
        .map(|x| {
            if x <= 0.0031308 {
                12.92 * x
            } else {
                1.055 * x.powf(1. / 2.4) - 0.055
            }
        });
        for (a, b) in c.sample(rgb).iter().zip(out) {
            error += (a * 255. - *b as f32).powi(2)
        }
        assert_eq!(out[3], 255);
    }
    let psnr = 10. * (255. * 255. * (f.pixels.len() * 3) as f32 / error).log10();
    println!("PSNR {psnr} dB");
    assert!(psnr > 45.);
    let e = Edits {
        optics: [0.2, 0.3, 3., 2.],
        ..e
    };
    let full = engine.prepare(&f, &c, e, [0, 0, 67, 41]).unwrap();
    full.run();
    let mut tiled = vec![0; got.len()];
    engine
        .export(&f, &c, e, 24, |x, y, row| {
            let j = (y * 67 + x) * 4;
            tiled[j..j + row.len()].copy_from_slice(row)
        })
        .unwrap();
    assert_ne!(got, tiled);
    assert!(full
        .read()
        .iter()
        .zip(tiled)
        .all(|(a, b)| a.abs_diff(b) <= 1));
}
#[test]
#[ignore = "dedicated 4K performance gate"]
fn benchmark() {
    let engine = Engine::new().unwrap();
    println!("{:?}", engine.adapter);
    let ms = measure(&engine).unwrap();
    println!("4K milliseconds {ms:?}");
    assert!(ms[3] < 16.6);
}
#[test]
fn bayer_dng() {
    let frame = decode(include_bytes!("neutral.dng")).unwrap();
    assert_eq!((frame.width, frame.height), (64, 64));
    for [r, g, b, a] in frame.pixels {
        assert!((r - 1.079795 / 3.).abs() < 0.0001);
        assert!((g - 0.968425 / 3.).abs() < 0.0001);
        assert!((b - 0.991833 / 3.).abs() < 0.0001);
        assert_eq!(a, 1.);
    }
}

#[test]
fn ffi_roundtrip() {
    let mut rgba = [1., 0., 1., 0.25];
    let run = |bytes: &[u8], pixels: &mut [f32]| {
        // Both slices stay live and disjoint for the duration of the call.
        unsafe {
            omni_cube(
                bytes.as_ptr(),
                bytes.len(),
                pixels.as_mut_ptr(),
                pixels.len(),
            )
        }
    };
    assert!(!run(&[255], &mut rgba));
    assert!(!run(LUT.as_bytes(), &mut rgba[..3]));
    assert_eq!(rgba, [1., 0., 1., 0.25]);
    assert!(run(LUT.as_bytes(), &mut rgba));
    assert_eq!(rgba, [0.6, 0., 1., 0.25]);
}
